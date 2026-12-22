import { useId, useRef, useState, type FormEvent } from 'react'
import { createLink, type Link } from '../../../api/links'
import { Button } from '../../../components/button'
import { CopyableLink } from '../../../components/copyable-link'
import { Notice } from '../../../components/notice'
import { TextField } from '../../../components/text-field'
import { failureMessage } from '../failure-message'
import { shortUrl } from '../short-url'
import { afterAnswer, type CreateState, type RejectionMessages } from './state'
import styles from './styles.module.css'

const lastFourDigitYear = '9999-12-31T23:59'

function expiryProblem({ rangeOverflow }: ValidityState): string {
  return rangeOverflow
    ? 'Informe uma data até o ano 9999.'
    : 'Preencha a data e a hora, ou limpe o campo.'
}

function CreatedLink({ link }: { link: Link }) {
  const titleId = useId()
  return (
    <div className={styles.created} role="group" aria-labelledby={titleId}>
      <p id={titleId}>Link criado</p>
      <CopyableLink href={shortUrl(link.code)} />
    </div>
  )
}

function FormFailure({ state }: { state: CreateState }) {
  if (state.status === 'failed') {
    return <Notice>Não foi possível criar o link. {failureMessage(state.error)}</Notice>
  }
  if (state.status === 'rejected' && state.messages.form) {
    return <Notice>{state.messages.form}</Notice>
  }
  return null
}

export function CreateLink({ onCreated }: { onCreated: () => void }) {
  const [state, setState] = useState<CreateState>({ status: 'editing' })
  const form = useRef<HTMLFormElement>(null)
  const url = useRef<HTMLInputElement>(null)
  const expiry = useRef<HTMLInputElement>(null)
  const sending = useRef(false)
  const submitting = state.status === 'submitting'
  const messages: RejectionMessages = state.status === 'rejected' ? state.messages : {}

  function settle(next: CreateState) {
    setState(next)
    if (next.status === 'created') {
      form.current?.reset()
      onCreated()
    }
    if (next.status === 'rejected') {
      const rejected = next.messages.url ? url : next.messages.expiresAt ? expiry : null
      rejected?.current?.focus()
    }
  }

  async function submit(urlInput: HTMLInputElement, expiryInput: HTMLInputElement) {
    if (!expiryInput.validity.valid) {
      settle({
        status: 'rejected',
        messages: { expiresAt: expiryProblem(expiryInput.validity) },
      })
      return
    }
    setState({ status: 'submitting' })
    const result = await createLink({
      url: urlInput.value.trim(),
      expiresAt: expiryInput.value === '' ? null : new Date(expiryInput.value),
    })
    settle(afterAnswer(result))
  }

  async function submitOnce(urlInput: HTMLInputElement, expiryInput: HTMLInputElement) {
    if (sending.current) {
      return
    }
    sending.current = true
    try {
      await submit(urlInput, expiryInput)
    } finally {
      sending.current = false
    }
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (url.current && expiry.current) {
      void submitOnce(url.current, expiry.current)
    }
  }

  return (
    <section className={styles.section}>
      <form ref={form} className={styles.form} noValidate onSubmit={handleSubmit}>
        <div className={styles.url}>
          <TextField
            ref={url}
            label="URL de destino"
            name="url"
            type="url"
            placeholder="https://exemplo.com/pagina"
            autoComplete="off"
            readOnly={submitting}
            error={messages.url}
          />
        </div>
        <div className={styles.expiry}>
          <TextField
            ref={expiry}
            label="Expira em (opcional)"
            name="expiresAt"
            type="datetime-local"
            max={lastFourDigitYear}
            readOnly={submitting}
            error={messages.expiresAt}
          />
        </div>
        <div className={styles.actions}>
          <Button type="submit" aria-disabled={submitting}>
            {submitting ? 'Encurtando…' : 'Encurtar'}
          </Button>
        </div>
      </form>
      <FormFailure state={state} />
      <div role="status">{state.status === 'created' && <CreatedLink link={state.link} />}</div>
    </section>
  )
}
