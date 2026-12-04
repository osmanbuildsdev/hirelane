import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Field } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { register as registerAccount } from './api'
import { AuthLayout } from './AuthLayout'
import { useFormError } from './useFormError'

const schema = z.object({
  fullName: z.string().max(200).optional(),
  email: z.email('validation.email'),
  password: z.string().min(8, 'validation.passwordLength').max(72, 'validation.passwordLength'),
})
type Values = z.infer<typeof schema>

export function RegisterPage() {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const toMessage = useFormError()
  const [formError, setFormError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Values>({ resolver: zodResolver(schema) })
  const { errors, isSubmitting } = formState

  const onSubmit = handleSubmit(async (values) => {
    setFormError(null)
    try {
      await registerAccount({
        ...values,
        fullName: values.fullName?.trim() || undefined,
        locale: i18n.resolvedLanguage === 'tr' ? 'tr' : 'en',
      })
      void navigate('/', { replace: true })
    } catch (err) {
      setFormError(toMessage(err))
    }
  })

  return (
    <AuthLayout title={t('auth.signUpTitle')}>
      <form onSubmit={onSubmit} noValidate className="flex flex-col gap-[18px]">
        {formError && (
          <p role="alert" className="rounded-control bg-warn-tint px-3 py-2 text-[13px] text-warn-ink">
            {formError}
          </p>
        )}
        <Field id="fullName" label={t('auth.fullName')} hint={<span className="text-xs text-muted">{t('auth.optional')}</span>}>
          <Input id="fullName" autoComplete="name" autoFocus {...register('fullName')} />
        </Field>
        <Field id="email" label={t('auth.email')} error={errors.email && t(errors.email.message!)}>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            aria-invalid={!!errors.email}
            aria-describedby={errors.email ? 'email-error' : undefined}
            {...register('email')}
          />
        </Field>
        <Field
          id="password"
          label={t('auth.password')}
          error={errors.password && t(errors.password.message!)}
        >
          <Input
            id="password"
            type="password"
            autoComplete="new-password"
            aria-invalid={!!errors.password}
            aria-describedby={errors.password ? 'password-error' : 'password-hint'}
            {...register('password')}
          />
          {!errors.password && (
            <p id="password-hint" className="text-xs text-muted">
              {t('auth.passwordHint')}
            </p>
          )}
        </Field>
        <Button type="submit" variant="primary" size="lg" disabled={isSubmitting}>
          {t('auth.signUp')}
        </Button>
        <p className="text-center text-[13px] text-muted">
          {t('auth.haveAccount')}{' '}
          <Link to="/login" className="text-accent hover:underline">
            {t('auth.signIn')}
          </Link>
        </p>
      </form>
    </AuthLayout>
  )
}
