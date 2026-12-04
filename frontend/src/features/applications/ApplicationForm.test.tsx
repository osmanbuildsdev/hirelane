import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { setLanguage } from '@/i18n'
import { ApplicationForm } from './ApplicationForm'

const setup = () => {
  setLanguage('en')
  const onSubmit = vi.fn().mockResolvedValue(undefined)
  render(<ApplicationForm resumes={[]} submitLabel="Add application" onSubmit={onSubmit} onCancel={() => {}} />)
  return { onSubmit, user: userEvent.setup() }
}

describe('ApplicationForm', () => {
  it('requires company and role', async () => {
    const { onSubmit, user } = setup()
    await user.click(screen.getByRole('button', { name: 'Add application' }))
    expect(await screen.findAllByText('This field is required.')).toHaveLength(2)
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('rejects non-http links and an inverted salary range', async () => {
    const { onSubmit, user } = setup()
    await user.type(screen.getByLabelText('Company'), 'Acme')
    await user.type(screen.getByLabelText('Role'), 'Backend Engineer')
    await user.type(screen.getByLabelText('Job posting URL'), 'javascript:alert(1)')
    await user.type(screen.getByLabelText('Minimum'), '200')
    await user.type(screen.getByLabelText('Maximum'), '100')
    await user.click(screen.getByRole('button', { name: 'Add application' }))
    expect(await screen.findByText('Use a full link starting with http:// or https://')).toBeInTheDocument()
    expect(screen.getByText('Minimum must not exceed maximum.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('submits clean, typed values', async () => {
    const { onSubmit, user } = setup()
    await user.type(screen.getByLabelText('Company'), '  Acme ')
    await user.type(screen.getByLabelText('Role'), 'Backend Engineer')
    await user.selectOptions(screen.getByLabelText('Source'), 'LINKEDIN')
    await user.type(screen.getByLabelText('Minimum'), '80000')
    await user.type(screen.getByLabelText('Currency'), 'try')
    await user.click(screen.getByRole('button', { name: 'Add application' }))
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({
        companyName: 'Acme',
        title: 'Backend Engineer',
        source: 'LINKEDIN',
        status: 'SAVED',
        workMode: null,
        salaryMin: 80000,
        salaryMax: null,
        currency: 'TRY',
      }),
    )
  })
})
