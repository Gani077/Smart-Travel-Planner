import { useState } from 'react'
import { Plus, CircleCheck } from 'lucide-react'
import { Field, Form, Tools, amount, day, money, useForm, blank, categories } from './common'

export function ExpenseForm({ trip, members, bill, write, close }) {
  const [submissionId] = useState(() => crypto.randomUUID())
  const [form, bind] = useForm({
    title: bill?.title || '',
    category: bill?.category || 'Food',
    amount: bill?.amount || '',
    date: bill?.date || trip.startDate,
    payerId: bill?.payerId || members[0].id,
    note: bill?.note || '',
  })
  const [ids, setIds] = useState(bill ? Object.keys(bill.shares).map(Number) : members.map((m) => m.id))
  function toggle(id) {
    setIds(ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id])
  }
  function save() {
    if (blank(form.title)) throw new Error('Enter an expense title.')
    if (!ids.length) throw new Error('Select at least one traveller.')
    const body = { ...form, payerId: Number(form.payerId), participantIds: ids }
    if (bill) return write('put', '/expenses/' + bill.id, body, 'Expense updated')
    return write('post', '/expenses', { ...body, submissionId }, 'Expense added')
  }
  return (
    <Form label={bill ? 'Save expense' : 'Add expense'} submit={save} cancel={close}>
      <Field label="Expense title" maxLength={100} {...bind('title')} />
      <div className="pair">
        <Field label="Amount (₹)" {...amount} {...bind('amount')} />
        <Field label="Category" {...bind('category')}>
          {categories.map((c) => (
            <option key={c}>{c}</option>
          ))}
        </Field>
        <Field label="Date" type="date" min={trip.startDate} max={trip.endDate} {...bind('date')} />
        <Field label="Paid by" {...bind('payerId')}>
          {members.map((m) => (
            <option key={m.id} value={m.id}>
              {m.name}
            </option>
          ))}
        </Field>
      </div>
      <fieldset>
        <legend className="field mb-2">Split equally between</legend>
        <div className="flex flex-wrap gap-4">
          {members.map((m) => (
            <label key={m.id} className="participant">
              <input type="checkbox" checked={ids.includes(m.id)} onChange={() => toggle(m.id)} />
              {m.name}
            </label>
          ))}
        </div>
      </fieldset>
      <Field label="Note (optional)" maxLength={500} required={false} {...bind('note')} />
    </Form>
  )
}

function Repayment({ transfer, names, write, close }) {
  // Retrying the open confirmation must send the same key, even if the first response was lost.
  const [confirmationId] = useState(() => crypto.randomUUID())
  return (
    <Form
      label="Record payment"
      cancel={close}
      submit={() => write('post', '/settlements', { ...transfer, confirmationId }, 'Payment recorded')}
    >
      <p>
        Confirm that <strong>{names[transfer.senderId]}</strong> already paid{' '}
        <strong>{money(transfer.amount)}</strong> to <strong>{names[transfer.receiverId]}</strong>{' '}
        outside the app.
      </p>
      <p>This only records a payment. No money moves through the app.</p>
    </Form>
  )
}

function Balances({ balances, history, names, open, write, close }) {
  function record(t) {
    open({
      title: 'Record a payment?',
      body: <Repayment transfer={t} names={names} write={write} close={close} />,
    })
  }
  return (
    <aside>
      <section className="card">
        <h2>Balances</h2>
        <p className="text-sm mt-2 mb-2">Positive receives, negative owes.</p>
        <div className="scroll">
          <table>
            <thead>
              <tr>
                <th>Traveller</th>
                <th>Paid</th>
                <th>Share</th>
                <th>Net</th>
              </tr>
            </thead>
            <tbody>
              {balances.members.map((row) => (
                <tr key={row.memberId}>
                  <td>{names[row.memberId]}</td>
                  <td>{money(row.paid)}</td>
                  <td>{money(row.share)}</td>
                  <td className={row.net < 0 ? 'negative' : row.net > 0 ? 'positive' : ''}>
                    {row.net > 0 ? '+' : ''}
                    {money(row.net)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <h3 className="mt-6 mb-2">Suggested repayments</h3>
        {balances.suggestions.length ? (
          balances.suggestions.map((t) => (
            <div className="row entry" key={t.senderId + '-' + t.receiverId}>
              <div>
                {names[t.senderId]} → {names[t.receiverId]}
                <br />
                <strong>{money(t.amount)}</strong>
              </div>
              <button className="secondary" onClick={() => record(t)}>
                Record payment
              </button>
            </div>
          ))
        ) : (
          <div className="positive flex gap-2 items-center mt-3">
            <CircleCheck size={17} />
            All settled
          </div>
        )}
      </section>
      <section className="card">
        <h2>Repayment history</h2>
        {!history.length && <p className="hint">No payments recorded.</p>}
        {history.map((r) => (
          <div key={r.id} className="row entry">
            <div>
              {names[r.senderId]} → {names[r.receiverId]}
              <p>{new Date(r.confirmedAt).toLocaleString('en-IN')}</p>
            </div>
            <strong>{money(r.amount)}</strong>
          </div>
        ))}
      </section>
    </aside>
  )
}

export default function Expenses(props) {
  const { members, bills, open, remove } = props
  const [category, filter] = useState('')
  const visible = bills.filter((b) => !category || b.category === category)
  const names = Object.fromEntries(members.map((m) => [m.id, m.name]))
  function edit(bill) {
    open({ title: bill ? 'Edit expense' : 'Add expense', body: <ExpenseForm {...props} bill={bill} /> })
  }
  return (
    <div className="columns">
      <section className="card">
        <div className="row mb-4">
          <h2>Expenses</h2>
          <button className="primary" onClick={() => edit()}>
            <Plus size={17} />
            Add expense
          </button>
        </div>
        <select
          aria-label="Filter by category"
          value={category}
          onChange={(e) => filter(e.target.value)}
        >
          <option value="">All categories</option>
          {categories.map((c) => (
            <option key={c}>{c}</option>
          ))}
        </select>
        {!visible.length && (
          <p className="hint">
            {category
              ? 'No expenses in this category.'
              : 'Add your first bill to start tracking spending.'}
          </p>
        )}
        {visible.map((b) => (
          <div className="bill" key={b.id}>
            <div className="row">
              <strong>{b.title}</strong>
              <strong>{money(b.amount)}</strong>
            </div>
            <p>
              {day(b.date)} · {b.category} · Paid by {names[b.payerId]}
            </p>
            {b.note && <p>{b.note}</p>}
            <div className="row">
              <details>
                <summary>Split details ({Object.keys(b.shares).length})</summary>
                {Object.entries(b.shares).map(([id, amt]) => (
                  <p key={id}>
                    {names[id]} · {money(amt)}
                  </p>
                ))}
              </details>
              <Tools
                name={b.title}
                edit={() => edit(b)}
                remove={() => remove('/expenses/' + b.id, b.title)}
              />
            </div>
          </div>
        ))}
      </section>
      <Balances {...props} names={names} />
    </div>
  )
}
