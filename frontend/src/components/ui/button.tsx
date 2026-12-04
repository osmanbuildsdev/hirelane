import { cva, type VariantProps } from 'class-variance-authority'
import type { ButtonHTMLAttributes } from 'react'
import { cn } from '@/lib/cn'

const buttonVariants = cva(
  'inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-control border font-medium transition-colors disabled:pointer-events-none disabled:opacity-50 cursor-pointer',
  {
    variants: {
      variant: {
        primary: 'border-accent bg-accent text-white hover:bg-accent-hover',
        secondary: 'border-line-strong bg-white text-ink hover:bg-sidebar',
        ghost: 'border-transparent bg-transparent text-ink-2 hover:bg-sidebar hover:text-ink',
        danger: 'border-line-strong bg-white text-danger hover:bg-sidebar',
      },
      size: {
        sm: 'h-8 px-2.5 text-[13px]',
        md: 'h-[34px] px-3',
        lg: 'h-10 px-3.5',
        icon: 'size-[34px] p-0',
      },
    },
    defaultVariants: { variant: 'secondary', size: 'md' },
  },
)

export type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> &
  VariantProps<typeof buttonVariants>

export function Button({ className, variant, size, type = 'button', ...props }: ButtonProps) {
  return <button type={type} className={cn(buttonVariants({ variant, size }), className)} {...props} />
}
