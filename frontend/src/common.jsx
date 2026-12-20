import { useEffect, useRef, useState } from 'react'
import { X, Pencil, Trash2 } from 'lucide-react'

export const amount = { type: 'number', min: '0.01', step: '0.01', max: '9999999999.99' }
export const money = (n) =>
  Number(n).toLocaleString('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  })
export const day = (d) =>
  new Date(d + 'T00:00:00').toLocaleDateString('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
export const dates = (t) => day(t.startDate) + (t.startDate === t.endDate ? '' : ' – ' + day(t.endDate))
export const blank = (value) => !value?.trim()
export const categories = ['Transport', 'Stay', 'Food', 'Activities', 'Other']

export function Brand() {
  return (
    <span className="brand">
      <img alt="" src="/mark.svg" />
      Smart Travel
    </span>
  )
}

export function Field({ label, icon: Icon, value, set, children, textarea, required = true, ...props }) {
  const Tag = children ? 'select' : textarea ? 'textarea' : 'input'
  return (
    <label className="field">
      {label}
      <span className="control">
        {Icon && <Icon size={19} />}
        <Tag
          {...props}
          aria-label={label}
          required={required}
          value={value ?? ''}
          onChange={(e) => set(e.target.value)}
        >
          {children}
        </Tag>
      </span>
    </label>
  )
}

export function useForm(initial) {
  const [form, setForm] = useState(initial)
  function bind(key) {
    return { value: form[key], set: (value) => setForm((old) => ({ ...old, [key]: value })) }
  }
  return [form, bind]
}

export function Form({ submit, children, label, cancel, icon: Icon }) {
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  async function send(e) {
    e.preventDefault()
    if (pending) return
    setPending(true)
    setError('')
    try {
      await submit()
    } catch (err) {
      setError(err.message)
    } finally {
      setPending(false)
    }
  }
  return (
    <form onSubmit={send}>
      <fieldset disabled={pending}>{children}</fieldset>
      {error && (
        <p role="alert" className="error">
          {error}
        </p>
      )}
      <div className="actions">
        {cancel && (
          <button type="button" className="secondary" disabled={pending} onClick={cancel}>
            Cancel
          </button>
        )}
        <button className="primary" disabled={pending}>
          {pending ? 'Saving…' : label}
          {Icon && <Icon size={19} />}
        </button>
      </div>
    </form>
  )
}

export function Modal({ title, close, children }) {
  const ref = useRef()
  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [])
  return (
    <dialog aria-labelledby="modal-title" ref={ref} onCancel={close}>
      <div className="row mb-5">
        <h2 id="modal-title">{title}</h2>
        <button className="icon" aria-label="Close" onClick={close}>
          <X />
        </button>
      </div>
      {children}
    </dialog>
  )
}

export function Tools({ name, edit, remove }) {
  return (
    <div className="flex gap-1">
      <button className="icon" aria-label={'Edit ' + name} onClick={edit}>
        <Pencil size={17} />
      </button>
      {remove && (
        <button className="icon danger" aria-label={'Delete ' + name} onClick={remove}>
          <Trash2 size={17} />
        </button>
      )}
    </div>
  )
}

export function Loading({ error, retry }) {
  return error ? (
    <div role="alert" className="card">
      <p className="error">{error}</p>
      <button className="secondary" onClick={retry}>
        Try again
      </button>
    </div>
  ) : (
    <p role="status">Loading…</p>
  )
}
