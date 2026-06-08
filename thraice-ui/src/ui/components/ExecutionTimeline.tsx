type StepTone = 'neutral' | 'ok' | 'warn' | 'danger'

type ExecutionTimelineStep = {
  title: string
  description?: string
  tone?: StepTone
  right?: React.ReactNode
  children?: React.ReactNode
}

export function ExecutionTimeline({ steps }: { steps: ExecutionTimelineStep[] }) {
  return (
    <ol className="ExecTimeline" aria-label="Execution flow">
      {steps.map((s, i) => {
        const tone = s.tone ?? 'neutral'
        return (
          <li key={i} className="ExecTimeline__item">
            <div className={`ExecTimeline__rail ExecTimeline__rail--${tone}`} aria-hidden />
            <div className="ExecTimeline__body">
              <div className="ExecTimeline__head">
                <div className="ExecTimeline__titleWrap">
                  <div className="ExecTimeline__kicker mono">Step {i + 1}</div>
                  <div className="ExecTimeline__title">{s.title}</div>
                  {s.description && <div className="ExecTimeline__desc muted">{s.description}</div>}
                </div>
                {s.right && <div className="ExecTimeline__right">{s.right}</div>}
              </div>

              {s.children && <div className="ExecTimeline__content">{s.children}</div>}
            </div>
          </li>
        )
      })}
    </ol>
  )
}

