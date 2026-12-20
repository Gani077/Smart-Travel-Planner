import { useEffect, useState } from 'react'
import { Link, NavLink, useParams } from 'react-router-dom'
import { CalendarDays, Map, Wallet, AlertTriangle } from 'lucide-react'
import { api } from './api'
import { dates, money, Loading, Modal, Form } from './common'
import Plan from './Plan'
import Expenses from './Expenses'

export default function Detail({ notify }) {
  const { id, '*': tab } = useParams()
  const path = '/trips/' + id
  const [data, setData] = useState(null)
  const [dialog, open] = useState(null)
  const [error, fail] = useState('')
  const [revision, refresh] = useState(0)
  const reload = () => refresh((n) => n + 1)
  const close = () => open(null)
  useEffect(() => {
    let current = true
    fail('')
    api
      .get(path + '/snapshot')
      .then((snapshot) => {
        if (current) setData(snapshot)
      })
      .catch((e) => {
        if (current) fail(e.message)
      })
    return () => {
      current = false
    }
  }, [path, tab, revision])

  async function write(method, url, body, message = 'Changes saved') {
    await api[method](path + url, body)
    close()
    reload()
    notify(message)
  }
  function remove(url, name) {
    open({
      title: 'Delete ' + name + '?',
      body: (
        <Form label="Delete" cancel={close} submit={() => write('delete', url, undefined, 'Deleted')}>
          <p>This action cannot be undone.</p>
        </Form>
      ),
    })
  }
  const props = { ...data, write, open, close, remove }
  const ready = data?.trip.id === Number(id) && (tab !== 'expenses' || data.bills)
  const { trip, budget } = data || {}
  return (
    <>
      <Link className="link mb-4 text-sm" to="/">
        My trips
      </Link>
      {!ready || error ? (
        <Loading error={error} retry={reload} />
      ) : (
        <>
          <div className="row">
            <h1>{trip.title}</h1>
            <span className={'badge ' + trip.status}>{trip.status}</span>
          </div>
          <div className="meta">
            <span>
              {trip.origin} → {trip.destination}
            </span>
            <span>
              <CalendarDays size={16} />
              {dates(trip)}
            </span>
          </div>
          {trip.notes && <p className="mb-4 whitespace-pre-wrap">{trip.notes}</p>}
          <section className="metrics card">
            {[
              ['Total budget', money(trip.budget)],
              ['Spent', money(budget.spent)],
              ['Remaining', money(budget.remaining)],
              ['Budget used', budget.usage + '%'],
            ].map(([key, value]) => (
              <div key={key}>
                {key}
                <strong>{value}</strong>
              </div>
            ))}
          </section>
          {budget.overBudget && (
            <div className="error flex items-center gap-2">
              <AlertTriangle size={18} />
              Over budget by {money(-budget.remaining)}
            </div>
          )}
          <nav>
            <NavLink end to={path}>
              <Map size={18} />
              Trip plan
            </NavLink>
            <NavLink to={path + '/expenses'}>
              <Wallet size={18} />
              Expenses & balances
            </NavLink>
          </nav>
          {tab === 'expenses' ? <Expenses {...props} /> : <Plan {...props} />}
        </>
      )}
      {dialog && (
        <Modal title={dialog.title} close={close}>
          {dialog.body}
        </Modal>
      )}
    </>
  )
}
