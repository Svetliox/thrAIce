import type {ReactNode} from 'react'

type Tone = 'neutral' | 'ok' | 'warn' | 'danger'

const toneClass: Record<Tone, string> = {
  neutral: 'Pill',
  ok: 'Pill Pill--ok',
  warn: 'Pill Pill--warn',
  danger: 'Pill Pill--warn',
}

/** Maps an entity status string to a colored pill. */
export function StatusPill({ status }: { status?: string | null }) {
  const value = (status ?? 'UNKNOWN').toUpperCase()
  let tone: Tone = 'neutral'
  if (value === 'ACTIVE') tone = 'ok'
  else if (value === 'DISABLED' || value === 'REVOKED' || value === 'ARCHIVED') tone = 'warn'
  return <span className={toneClass[tone]}>{value}</span>
}

/** Compact KPI card used on dashboards. */
export function StatCard(props: { label: string; value: ReactNode; hint?: ReactNode }) {
  return (
    <div className="StatCard">
      <div className="StatCard__label">{props.label}</div>
      <div className="StatCard__value">{props.value}</div>
      {props.hint ? <div className="StatCard__hint muted">{props.hint}</div> : null}
    </div>
  )
}

