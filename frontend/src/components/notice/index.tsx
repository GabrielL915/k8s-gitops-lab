import type { ReactNode } from 'react'
import styles from './styles.module.css'

export function Notice({ children, action }: { children: ReactNode; action?: ReactNode }) {
  return (
    <div className={styles.notice} role="alert">
      <p className={styles.message}>{children}</p>
      {action}
    </div>
  )
}
