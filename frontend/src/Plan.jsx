import { lazy, Suspense, useState } from 'react'
import { Plus, Pencil, MapPin } from 'lucide-react'
import { Field, Form, Tools, amount, day, money, useForm, blank } from './common'

const BudgetChart = lazy(() => import('./BudgetChart'))

function MemberForm({ member, write, close }) {
  const [name, set] = useState(member?.name || '')
  async function save() {
    if (blank(name)) throw new Error('Enter a name.')
    if (member) await write('put', '/members/' + member.id, { name })
    else await write('post', '/members', { name }, 'Traveller added')
  }
  return (
    <Form label={member ? 'Save name' : 'Add traveller'} cancel={close} submit={save}>
      <Field label="Name" maxLength={80} value={name} set={set} />
    </Form>
  )
}

function ActivityForm({ item, trip, write, close }) {
  const { id, ...values } = item || {
    title: '',
    date: trip.startDate,
    time: '09:00',
    place: '',
    estimate: '',
    done: false,
  }
  const [form, bind] = useForm(values)
  async function save() {
    if (blank(form.title) || blank(form.place)) throw new Error('Enter the activity and place.')
    const body = { ...form, estimate: form.estimate === '' ? null : form.estimate }
    if (id) await write('put', '/itinerary/' + id, body)
    else await write('post', '/itinerary', body, 'Activity added')
  }
  return (
    <Form submit={save} label={id ? 'Save activity' : 'Add activity'} cancel={close}>
      <Field label="Activity title" maxLength={100} {...bind('title')} />
      <div className="pair">
        <Field label="Date" type="date" min={trip.startDate} max={trip.endDate} {...bind('date')} />
        <Field label="Time" type="time" step={60} {...bind('time')} />
      </div>
      <Field label="Place" maxLength={120} {...bind('place')} />
      <Field label="Estimate (₹, optional)" {...amount} min={0} required={false} {...bind('estimate')} />
    </Form>
  )
}

export function BudgetForm({ budget, trip, write, close }) {
  const [form, bind] = useForm(
    Object.fromEntries(budget.categories.map((row) => [row.category, row.planned])),
  )
  const left =
    Math.round(trip.budget * 100) -
    Object.values(form).reduce((n, value) => n + Math.round(Number(value) * 100), 0)
  function save() {
    if (left < 0) throw new Error('The plan exceeds the trip budget.')
    return write('put', '/budgets', { allocations: form }, 'Budget updated')
  }
  return (
    <Form label="Save budget" submit={save} cancel={close}>
      <p>Total budget {money(trip.budget)}</p>
      <div className="pair">
        {Object.keys(form).map((key) => (
          <Field key={key} label={key + ' (₹)'} {...amount} min={0} {...bind(key)} />
        ))}
      </div>
      <strong>Unallocated {money(left / 100)}</strong>
    </Form>
  )
}

function Budget({ budget, open, ...rest }) {
  return (
    <section className="card">
      <div className="row">
        <h2>Category budgets</h2>
        <button
          className="icon"
          aria-label="Edit budget"
          onClick={() => open({ title: 'Edit budget', body: <BudgetForm budget={budget} {...rest} /> })}
        >
          <Pencil size={18} />
        </button>
      </div>
      <p className="text-sm mb-5">{money(budget.unallocated)} unallocated</p>
      <div aria-hidden="true">
        <Suspense fallback={<p>Loading chart…</p>}>
          <BudgetChart budget={budget} />
        </Suspense>
      </div>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              <th>Category</th>
              <th className="planned">Planned</th>
              <th className="actual">Actual</th>
            </tr>
          </thead>
          <tbody>
            {budget.categories.map((r) => (
              <tr key={r.category}>
                <td>{r.category}</td>
                <td>{money(r.planned)}</td>
                <td className={r.actual > r.planned ? 'negative' : ''}>{money(r.actual)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}

export default function Plan(props) {
  const { activities, members, open, remove, write } = props
  const [error, fail] = useState('')
  const [saving, setSaving] = useState(null)
  function member(m) {
    open({ title: m ? 'Edit traveller' : 'Add traveller', body: <MemberForm {...props} member={m} /> })
  }
  function activity(a) {
    open({ title: a ? 'Edit activity' : 'Add activity', body: <ActivityForm {...props} item={a} /> })
  }
  async function toggle({ id, ...item }) {
    fail('')
    setSaving(id)
    try {
      await write('put', '/itinerary/' + id, { ...item, done: !item.done })
    } catch (e) {
      fail(e.message)
    } finally {
      setSaving(null)
    }
  }
  return (
    <div className="columns">
      <section className="card">
        <div className="row">
          <h2>Itinerary</h2>
          <button className="primary" onClick={() => activity()}>
            <Plus size={17} />
            Add activity
          </button>
        </div>
        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}
        {!activities.length && (
          <p className="hint">
            Add a stop, a train or a hotel to plan your day. Estimates stay separate from expenses.
          </p>
        )}
        {activities.map((a, i) => (
          <div key={a.id}>
            {activities[i - 1]?.date !== a.date && <h3 className="day">{day(a.date)}</h3>}
            <div className="entry">
              <input
                type="checkbox"
                aria-label={'Done: ' + a.title}
                disabled={saving != null}
                checked={saving === a.id ? !a.done : a.done}
                onChange={() => toggle(a)}
              />
              <div className="grow min-w-0">
                <span className="time">{a.time.slice(0, 5)}</span>
                <strong className={a.done ? 'line-through' : ''}>{a.title}</strong>
                <p>
                  <MapPin size={14} />
                  {a.place}
                  {a.estimate != null && ' · Est. ' + money(a.estimate)}
                </p>
              </div>
              <Tools
                name={a.title}
                edit={() => activity(a)}
                remove={() => remove('/itinerary/' + a.id, a.title)}
              />
            </div>
          </div>
        ))}
      </section>
      <aside>
        <section className="card">
          <div className="row mb-3">
            <h2>Travellers ({members.length})</h2>
            <button className="link" onClick={() => member()}>
              <Plus size={17} />
              Add
            </button>
          </div>
          {members.map((m) => (
            <div key={m.id} className="entry">
              <span className="avatar">{m.name[0]}</span>
              <div className="grow min-w-0">
                {m.name}
                {m.organiser && <p>Organiser</p>}
              </div>
              <Tools
                name={m.name}
                edit={() => member(m)}
                remove={!m.organiser && (() => remove('/members/' + m.id, m.name))}
              />
            </div>
          ))}
        </section>
        <Budget {...props} />
      </aside>
    </div>
  )
}
