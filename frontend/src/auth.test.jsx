import { afterEach, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { Credentials } from './Auth'
import { api } from './api'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

it('requires matching passwords and sends only the original password', async () => {
  const post = vi.spyOn(api, 'post').mockResolvedValue({})
  const login = vi.fn()
  render(<Credentials register onLogin={login} />)
  const set = (name, value) => fireEvent.change(screen.getByLabelText(name), { target: { value } })
  const create = screen.getByRole('button', { name: 'Create account' })
  set('Full name', 'Test')
  set('Email address', 'test@example.test')
  set('Password', 'sample password')
  expect(screen.getByLabelText('Confirm password').checkValidity()).toBe(false)
  set('Confirm password', 'Sample password')
  fireEvent.click(create)
  expect((await screen.findByRole('alert')).textContent).toMatch(/do not match/)
  expect(post).not.toHaveBeenCalled()
  await waitFor(() => expect(create.disabled).toBe(false))
  set('Confirm password', 'sample password')
  expect(screen.queryByRole('alert')).toBeNull()
  fireEvent.click(create)
  await waitFor(() => expect(login).toHaveBeenCalledOnce())
  expect(post).toHaveBeenCalledWith('/auth/register', {
    name: 'Test', email: 'test@example.test', password: 'sample password',
  })
})

it('keeps sign-in to a single password', () => {
  render(<Credentials register={false} />)
  expect(screen.queryByLabelText('Confirm password')).toBeNull()
})
