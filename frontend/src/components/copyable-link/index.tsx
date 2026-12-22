import { useRef, useState } from 'react'
import { Button } from '../button'
import styles from './styles.module.css'

type CopyState = 'idle' | 'copied' | 'blocked'

const copyMessage: Record<CopyState, string> = {
  idle: '',
  copied: 'Link copiado.',
  blocked: 'Não foi possível copiar. O link está selecionado, copie manualmente.',
}

export function CopyableLink({ href }: { href: string }) {
  const [state, setState] = useState<CopyState>('idle')
  const link = useRef<HTMLAnchorElement>(null)

  async function copy() {
    try {
      await navigator.clipboard.writeText(href)
      setState('copied')
    } catch {
      if (link.current) {
        getSelection()?.selectAllChildren(link.current)
      }
      setState('blocked')
    }
  }

  return (
    <div className={styles.row}>
      <a ref={link} className={styles.link} href={href} target="_blank" rel="noreferrer">
        {href}
      </a>
      <Button variant="quiet" onClick={() => void copy()}>
        Copiar
      </Button>
      <p className={styles.message} role="status" data-state={state}>
        {copyMessage[state]}
      </p>
    </div>
  )
}
