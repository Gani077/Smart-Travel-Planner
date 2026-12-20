import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, CalendarDays, Wallet, Luggage, MapPinned, Navigation } from 'lucide-react'
import { api } from './api'
import { Modal, Tools, Field, Form, Loading, useForm, money, dates, amount, blank } from './common'

export function TripForm({ trip = {}, save, cancel }) {
  const {
    title = '',
    origin = '',
    destination = '',
    startDate = '',
    endDate = '',
    budget = '',
    notes = '',
  } = trip
  const [form, bind] = useForm({ title, origin, destination, startDate, endDate, budget, notes })
  async function submit() {
    if ([form.title, form.origin, form.destination].some(blank))
      throw new Error('Enter a title, origin and destination.')
    if (form.endDate < form.startDate)
      throw new Error('The end date must be on or after the start date.')
    await save(form)
  }
  return (
    <Form submit={submit} label={trip.id ? 'Save changes' : 'Create trip'} cancel={cancel}>
      <Field label="Trip title" placeholder="Goa getaway" maxLength={100} {...bind('title')} />
      <div className="pair">
        <Field label="Origin" maxLength={100} {...bind('origin')} />
        <Field label="Destination" maxLength={100} {...bind('destination')} />
        <Field label="Start date" type="date" {...bind('startDate')} />
        <Field label="End date" type="date" min={form.startDate} {...bind('endDate')} />
      </div>
      <Field label="Total budget (₹)" {...amount} {...bind('budget')} />
      <Field label="Notes (optional)" textarea required={false} maxLength={500} {...bind('notes')} />
    </Form>
  )
}

export default function Trips({ notify }) {
  const [trips, setTrips] = useState(null)
  const [upcoming, setUpcoming] = useState(0)
  const [error, fail] = useState('')
  const [dialog, open] = useState(null)
  function load() {
    fail('')
    api
      .get('/dashboard')
      .then((data) => {
        setTrips(data.trips)
        setUpcoming(data.upcoming)
      })
      .catch((e) => fail(e.message))
  }
  useEffect(load, [])
  const close = () => open(null)
  async function save(form) {
    const id = dialog.trip?.id
    if (dialog.remove) await api.delete('/trips/' + id)
    else if (id) await api.put('/trips/' + id, form)
    else await api.post('/trips', form)
    close()
    load()
    notify(dialog.remove ? 'Trip deleted' : id ? 'Trip updated' : 'Trip created')
  }
  return (
    <>
      <div className="row page-title">
        <div>
          <h1>My trips {trips && <small>{trips.length}</small>}</h1>
          {trips && (
            <p>
              {upcoming} upcoming {upcoming === 1 ? 'trip' : 'trips'}
            </p>
          )}
        </div>
        <button className="primary" onClick={() => open({})}>
          <Plus size={19} />
          New trip
        </button>
      </div>
      {!trips || error ? (
        <Loading error={error} retry={load} />
      ) : trips.length === 0 ? (
        <div className="card empty">
          <Luggage size={42} />
          <h2>Where are you headed?</h2>
          <p>Create a trip to start planning your days and budget.</p>
        </div>
      ) : (
        <div className="trip-grid">
          {trips.map((t) => (
            <article className="card trip" key={t.id}>
              <div className="row">
                <span className={'badge ' + t.status}>{t.status}</span>
                <Tools
                  name={t.title}
                  edit={() => open({ trip: t })}
                  remove={() => open({ trip: t, remove: true })}
                />
              </div>
              <h2>{t.title}</h2>
              <p>
                <Navigation size={17} />
                {t.origin} → {t.destination}
              </p>
              <p>
                <CalendarDays size={17} />
                {dates(t)}
              </p>
              <p>
                <Wallet size={17} />
                {money(t.budget)} budget
              </p>
              <Link className="row link" to={'/trips/' + t.id}>
                <span className="flex items-center gap-2">
                  <MapPinned size={18} />
                  View trip
                </span>
              </Link>
            </article>
          ))}
        </div>
      )}
      {dialog && (
        <Modal
          title={dialog.remove ? 'Delete trip?' : dialog.trip ? 'Edit trip' : 'New trip'}
          close={close}
        >
          {dialog.remove ? (
            <Form label="Delete trip" submit={save} cancel={close}>
              <p>
                This permanently deletes {dialog.trip.title}, including the itinerary, bills and
                repayment history.
              </p>
            </Form>
          ) : (
            <TripForm trip={dialog.trip} save={save} cancel={close} />
          )}
        </Modal>
      )}
    </>
  )
}
