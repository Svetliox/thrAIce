export function PageToolbar(props: {
  title: string
  description?: React.ReactNode
  actions?: React.ReactNode
}) {
  return (
    <div className="PageHeader">
      <div className="PageToolbar">
        <div className="PageToolbar__main">
          <h1 className="h1">{props.title}</h1>
          {props.description ? <div className="PageToolbar__desc muted">{props.description}</div> : null}
        </div>
        {props.actions ? <div className="PageToolbar__actions">{props.actions}</div> : null}
      </div>
    </div>
  )
}

