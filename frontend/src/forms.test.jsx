import { afterEach, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { Credentials } from './Auth'
import { TripForm } from './Trips'
import { BudgetForm } from './Plan'
import { ExpenseForm } from './Expenses'
import { categories } from './common'

afterEach(cleanup)
const trip = {
  title: 'Goa',
  origin: 'Pune',
  destination: 'Goa',
  startDate: '2027-01-10',
  endDate: '2027-01-10',
  budget: 100,
}
const members = [
  { id: 1, name: 'Ganesh' },
  { id: 2, name: 'A' },
  { id: 3, name: 'B' },
]
const set = (name, value) => fireEvent.change(screen.getByLabelText(name), { target: { value } })
const click = (name) => fireEvent.click(screen.getByRole('button', { name }))

it('rejects whitespace names at registration', async () => {
  render(<Credentials register />)
  set('Full name', '  ')
  set('Email address', 'test@example.test')
  set('Password', 'sample password')
  set('Confirm password', 'sample password')
  click('Create account')
  expect((await screen.findByRole('alert')).textContent).toMatch(/name/)
})

it('allows a one-day trip and prevents reversed dates and fractional paise', async () => {
  const save = vi.fn()
  render(<TripForm trip={trip} save={save} />)
  set('End date', '2027-01-09')
  expect(screen.getByLabelText('End date').checkValidity()).toBe(false)
  set('End date', trip.endDate)
  set('Total budget (₹)', '12.345')
  expect(screen.getByLabelText('Total budget (₹)').checkValidity()).toBe(false)
  set('Total budget (₹)', '100')
  click('Create trip')
  await waitFor(() => expect(save).toHaveBeenCalledOnce())
})

it('stops category plans above the total', async () => {
  const write = vi.fn()
  render(
    <BudgetForm
      trip={trip}
      budget={{ categories: categories.map((category) => ({ category, planned: 20 })) }}
      write={write}
    />,
  )
  set('Food (₹)', '20.01')
  click('Save budget')
  expect((await screen.findByRole('alert')).textContent).toMatch(/exceeds/)
  expect(write).not.toHaveBeenCalled()
})

it('defaults to all members, lets the payer sit out and sends the selected ids', async () => {
  const write = vi.fn()
  render(<ExpenseForm members={members} trip={trip} write={write} />)
  expect(screen.getAllByRole('checkbox').every((c) => c.checked)).toBe(true)
  set('Expense title', 'Lunch')
  set('Amount (₹)', '50')
  fireEvent.click(screen.getByLabelText('Ganesh'))
  click('Add expense')
  await waitFor(() =>
    expect(write).toHaveBeenCalledWith(
      'post',
      '/expenses',
      expect.objectContaining({ payerId: 1, participantIds: [2, 3] }),
      'Expense added',
    ),
  )
})

it('retains original participants when editing and blocks an empty split', async () => {
  const write = vi.fn()
  render(
    <ExpenseForm
      members={members}
      trip={trip}
      write={write}
      bill={{ id: 8, title: 'Lunch', amount: 80, shares: { 2: 80 }, payerId: 1, date: trip.startDate }}
    />,
  )
  expect(screen.getByLabelText('B').checked).toBe(false)
  fireEvent.click(screen.getByLabelText('A'))
  click('Save expense')
  expect((await screen.findByRole('alert')).textContent).toMatch(/Select at least one/)
  expect(write).not.toHaveBeenCalled()
})
