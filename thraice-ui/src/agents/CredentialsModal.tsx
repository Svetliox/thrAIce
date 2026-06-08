import {useState} from 'react'

export type CredentialsModalProps = {
  title: string
  message: string
  clientId: string
  clientSecret: string
  onClose: () => void
}

export function CredentialsModal({ title, message, clientId, clientSecret, onClose }: CredentialsModalProps) {
  const [copied, setCopied] = useState<'clientId' | 'clientSecret' | null>(null)

  async function copy(text: string, field: 'clientId' | 'clientSecret') {
    await navigator.clipboard.writeText(text)
    setCopied(field)
    window.setTimeout(() => setCopied(null), 1500)
  }

  return (
    <div className="DrawerRoot" role="dialog" aria-modal="true" aria-labelledby="credentials-modal-title">
      <div className="DrawerBackdrop" onClick={onClose} />
      <div className="DrawerPanel" style={{ maxWidth: 760 }}>
        <div className="stack">
          <div>
            <h2 id="credentials-modal-title">{title}</h2>
            <p className="muted small">{message}</p>
          </div>

          <div className="Field">
            <span className="Field__label">Client ID</span>
            <div className="row" style={{ gap: 8 }}>
              <input className="mono" value={clientId} readOnly />
              <button type="button" className="Button Button--secondary" onClick={() => copy(clientId, 'clientId')}>
                {copied === 'clientId' ? 'Copied' : 'Copy'}
              </button>
            </div>
          </div>

          <div className="Field">
            <span className="Field__label">Client Secret</span>
            <div className="row" style={{ gap: 8 }}>
              <input className="mono" value={clientSecret} readOnly />
              <button type="button" className="Button Button--secondary" onClick={() => copy(clientSecret, 'clientSecret')}>
                {copied === 'clientSecret' ? 'Copied' : 'Copy'}
              </button>
            </div>
          </div>

          <div className="Card" style={{ padding: 12 }}>
            <div className="small muted" style={{ marginBottom: 8 }}>Token exchange example</div>
            <pre className="Console" style={{ margin: 0 }}>{`POST /api/v1/auth/token
Content-Type: application/json

{
  "grantType": "client_credentials",
  "clientId": "${clientId}",
  "clientSecret": "${clientSecret}"
}`}</pre>
          </div>

          <div className="row" style={{ justifyContent: 'flex-end' }}>
            <button type="button" className="Button" onClick={onClose}>
              I&apos;ve saved the credentials
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}

