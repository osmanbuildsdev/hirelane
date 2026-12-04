import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Link, useLocation, useNavigate } from 'react-router'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Field } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { login } from './api'
import { AuthLayout } from './AuthLayout'
import { useFormError } from './useFormError'

const schema = z.object({
  email: z.email('validation.email'),
  password: z.string().min(1, 'validation.required'),
})
type Values = z.infer<typeof schema>

export function LoginPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const location = useLocation()
  const toMessage = useFormError()
  const [formError, setFormError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Values>({ resolver: zodResolver(schema) })
  const { errors, isSubmitting } = formState

  const onSubmit = handleSubmit(async (values) => {
    setFormError(null)
    try {
      await login(values.email, values.password)
      const from = (location.state as { from?: string } | null)?.from ?? '/'
      void navigate(from, { replace: true })
    } catch (err) {
      setFormError(toMessage(err))
    }
  })

  return (
    <AuthLayout title={t('auth.signInTitle')}>
      <form onSubmit={onSubmit} noValidate className="flex flex-col gap-[18px]">
        {formError && (
          <p role="alert" className="rounded-control bg-warn-tint px-3 py-2 text-[13px] text-warn-ink">
            {formError}
          </p>
        )}
        <Field id="email" label={t('auth.email')} error={errors.email && t(errors.email.message!)}>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            autoFocus
            aria-invalid={!!errors.email}
            aria-describedby={errors.email ? 'email-error' : undefined}
            {...register('email')}
          />
        </Field>
        <Field id="password" label={t('auth.password')} error={errors.password && t(errors.password.message!)}>
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            aria-invalid={!!errors.password}
            aria-describedby={errors.password ? 'password-error' : undefined}
            {...register('password')}
          />
        </Field>
        <Button type="submit" variant="primary" size="lg" disabled={isSubmitting}>
          {t('auth.signIn')}
        </Button>
        <p className="text-center text-[13px] text-muted">
          {t('auth.noAccount')}{' '}
          <Link to="/register" className="text-accent hover:underline">
            {t('auth.createAccount')}
          </Link>
        </p>
      </form>
    </AuthLayout>
  )
}
