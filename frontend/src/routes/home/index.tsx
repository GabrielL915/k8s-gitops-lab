import { Links } from '../../features/links'
import styles from './styles.module.css'

export function Home() {
  return (
    <main className={styles.page}>
      <h1 className={styles.title}>Encurtador de links</h1>
      <Links />
    </main>
  )
}
