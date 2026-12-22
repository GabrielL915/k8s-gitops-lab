import { useId, useRef } from 'react'
import type { Link } from '../../../api/links'
import { Button } from '../../../components/button'
import { Notice } from '../../../components/notice'
import { formatDateTime, formatInteger } from '../../../shared/pt-br'
import { failureMessage } from '../failure-message'
import { shortUrl } from '../short-url'
import { firstPage, isSamePage, neighborsOf, pageNumber, type PageTrail } from './page-trail'
import type { ListState, ShownPage } from './state'
import styles from './styles.module.css'

type ShowPage = (trail: PageTrail) => void

type LinkListProps = { state: ListState; onRefresh: () => void; onShowPage: ShowPage }

function statusText(state: ListState): string {
  switch (state.status) {
    case 'loading':
      return 'Carregando…'
    case 'failed':
      return ''
    case 'ready': {
      const { shown, activity } = state
      if (activity.status === 'loading' && !isSamePage(activity.request.trail, shown.trail)) {
        return 'Carregando…'
      }
      const { previous, next } = neighborsOf(shown.trail, shown.nextCursor)
      return previous || next ? `Página ${pageNumber(shown.trail)}` : ''
    }
  }
}

function failureSummary(state: ListState, failed: PageTrail): string {
  if (state.status !== 'ready') {
    return 'Não foi possível carregar os links.'
  }
  return isSamePage(state.shown.trail, failed)
    ? 'A lista pode estar desatualizada.'
    : `Não foi possível abrir a página ${pageNumber(failed)}.`
}

function ListFailure({ state, onRetry }: { state: ListState; onRetry: () => void }) {
  const failure = state.status === 'ready' ? state.activity : state
  if (failure.status !== 'failed') {
    return null
  }
  return (
    <Notice
      action={
        <Button variant="quiet" onClick={onRetry}>
          Tentar de novo
        </Button>
      }
    >
      {failureSummary(state, failure.trail)} {failureMessage(failure.error)}
    </Notice>
  )
}

function Expiry({ expiresAt, now }: { expiresAt: Date | null; now: Date }) {
  if (expiresAt === null) {
    return <span>Sem expiração</span>
  }
  if (expiresAt <= now) {
    return <span className={styles.expired}>Expirado</span>
  }
  return (
    <span>
      Expira em <time dateTime={expiresAt.toISOString()}>{formatDateTime(expiresAt)}</time>
    </span>
  )
}

function LinkItem({ link, now }: { link: Link; now: Date }) {
  const href = shortUrl(link.code)
  return (
    <li className={styles.item}>
      <a className={styles.short} href={href} target="_blank" rel="noreferrer">
        {href}
      </a>
      <p className={styles.clicks}>
        <strong>{formatInteger(link.clickCount)}</strong>{' '}
        {link.clickCount === 1 ? 'clique' : 'cliques'}
      </p>
      <p className={styles.target} title={link.url}>
        {link.url}
      </p>
      <p className={styles.details}>
        <span>
          Criado em{' '}
          <time dateTime={link.createdAt.toISOString()}>{formatDateTime(link.createdAt)}</time>
        </span>
        <Expiry expiresAt={link.expiresAt} now={now} />
      </p>
    </li>
  )
}

function Links({ shown }: { shown: ShownPage }) {
  if (shown.links.length === 0) {
    return (
      <p className={styles.empty}>
        {isSamePage(shown.trail, firstPage)
          ? 'Nenhum link ainda. Crie o primeiro no formulário acima.'
          : 'Não há links nesta página.'}
      </p>
    )
  }
  return (
    <ul className={styles.items}>
      {shown.links.map((link) => (
        <LinkItem key={link.code} link={link} now={shown.receivedAt} />
      ))}
    </ul>
  )
}

function Pagination({ shown, onShowPage }: { shown: ShownPage; onShowPage: ShowPage }) {
  const { previous, next } = neighborsOf(shown.trail, shown.nextCursor)
  if (!previous && !next) {
    return null
  }
  return (
    <nav className={styles.pagination} aria-label="Páginas de links">
      {previous && (
        <Button variant="quiet" onClick={() => onShowPage(previous)}>
          Página anterior
        </Button>
      )}
      {next && (
        <Button variant="quiet" onClick={() => onShowPage(next)}>
          Próxima página
        </Button>
      )}
    </nav>
  )
}

export function LinkList({ state, onRefresh, onShowPage }: LinkListProps) {
  const titleId = useId()
  const title = useRef<HTMLHeadingElement>(null)

  function retry() {
    title.current?.focus()
    onRefresh()
  }

  function turnPage(trail: PageTrail) {
    title.current?.focus()
    onShowPage(trail)
  }

  return (
    <section className={styles.section} aria-labelledby={titleId}>
      <header className={styles.header}>
        <h2 id={titleId} ref={title} tabIndex={-1} className={styles.title}>
          Links criados
        </h2>
        <p className={styles.status} role="status">
          {statusText(state)}
        </p>
      </header>
      <ListFailure state={state} onRetry={retry} />
      {state.status === 'ready' && (
        <>
          <Links shown={state.shown} />
          <Pagination shown={state.shown} onShowPage={turnPage} />
        </>
      )}
    </section>
  )
}
