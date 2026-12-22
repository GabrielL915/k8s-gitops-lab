import type { ComponentProps } from 'react'
import styles from './styles.module.css'

type ButtonProps = Omit<ComponentProps<'button'>, 'className'> & {
  variant?: 'primary' | 'quiet'
}

export function Button({ variant = 'primary', type = 'button', ...props }: ButtonProps) {
  return <button {...props} type={type} className={styles.button} data-variant={variant} />
}
