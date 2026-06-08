export function DataState(props: {
  state: 'loading' | 'error' | 'empty'
  title: string
  description?: React.ReactNode
}) {
  if (props.state === 'loading') {
    return (
      <div className="DataState" role="status" aria-live="polite">
        <div className="DataState__title">{props.title}</div>
        {props.description ? <div className="DataState__desc muted">{props.description}</div> : null}
      </div>
    )
  }

  if (props.state === 'error') {
    return (
      <div className="DataState DataState--error" role="alert">
        <div className="DataState__title">{props.title}</div>
        {props.description ? <div className="DataState__desc muted">{props.description}</div> : null}
      </div>
    )
  }

  return (
    <div className="DataState" role="status" aria-live="polite">
      <div className="DataState__title">{props.title}</div>
      {props.description ? <div className="DataState__desc muted">{props.description}</div> : null}
    </div>
  )
}

