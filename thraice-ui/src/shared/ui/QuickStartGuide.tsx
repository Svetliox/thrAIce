import {useState} from 'react'

interface QuickStartGuideProps {
  onClose: () => void
}

export function QuickStartGuide({ onClose }: QuickStartGuideProps) {
  const [step, setStep] = useState(1)

  const steps = [
    {
      title: 'Create an Agent',
      description: 'Agents are AI identities that execute tools through thrAIce gateway.',
      code: `POST /api/v1/projects/{projectId}/agents
{
  "name": "my-ai-agent",
  "description": "My first agent"
}`
    },
    {
      title: 'Get Client Credentials',
      description: "Save the clientId and clientSecret - you won't see them again!",
      code: `Response:
{
  "clientId": "my-ai-agent-abc123",
  "clientSecret": "cs_..."
}`
    },
    {
      title: 'Exchange for JWT',
      description: 'Use client credentials to obtain a JWT token.',
      code: `POST /api/v1/auth/token
{
  "grantType": "client_credentials",
  "clientId": "my-ai-agent-abc123",
  "clientSecret": "cs_..."
}`
    },
    {
      title: 'Execute Tools',
      description: 'Use the JWT to execute tools through the gateway.',
      code: `POST /api/v1/gateway/execute
Authorization: Bearer <jwt>

{
  "toolName": "weather-api",
  "input": { "city": "Sofia" }
}`
    }
  ]

  return (
    <div style={{
      position: 'fixed',
      inset: 0,
      background: 'rgba(0, 0, 0, 0.5)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      zIndex: 50,
      padding: '1rem'
    }}>
      <div style={{
        background: '#0f1624',
        borderRadius: '0.5rem',
        boxShadow: '0 20px 25px -5px rgb(0 0 0 / 0.1)',
        maxWidth: '42rem',
        width: '100%',
        border: '1px solid rgba(255, 255, 255, 0.08)'
      }}>
        <div style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '1.5rem',
          borderBottom: '1px solid rgba(255, 255, 255, 0.08)'
        }}>
          <h2 style={{ fontSize: '1.25rem', fontWeight: 700 }}>Quick Start Guide</h2>
          <button
            onClick={onClose}
            style={{
              color: 'rgba(255, 255, 255, 0.62)',
              background: 'none',
              border: 'none',
              cursor: 'pointer',
              padding: 0
            }}
          >
            <svg
              style={{ width: '1.25rem', height: '1.25rem' }}
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M6 18L18 6M6 6l12 12"
              />
            </svg>
          </button>
        </div>

        <div style={{ padding: '1.5rem' }}>
          <div style={{ marginBottom: '1.5rem' }}>
            <div style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              marginBottom: '1rem'
            }}>
              <span style={{ fontSize: '0.875rem', color: 'rgba(255, 255, 255, 0.62)' }}>
                Step {step} of {steps.length}
              </span>
              <div style={{ display: 'flex', gap: '0.25rem' }}>
                {steps.map((_, i) => (
                  <div
                    key={i}
                    style={{
                      height: '0.25rem',
                      width: '2rem',
                      borderRadius: '9999px',
                      background: i + 1 <= step ? '#7c5cff' : 'rgba(255, 255, 255, 0.1)'
                    }}
                  />
                ))}
              </div>
            </div>

            <h3 style={{
              fontSize: '1.125rem',
              fontWeight: 600,
              marginBottom: '0.5rem'
            }}>
              {steps[step - 1].title}
            </h3>
            <p style={{
              color: 'rgba(255, 255, 255, 0.62)',
              marginBottom: '1rem'
            }}>
              {steps[step - 1].description}
            </p>

            <pre style={{
              background: '#000',
              color: '#e5e7eb',
              padding: '1rem',
              borderRadius: '0.375rem',
              overflowX: 'auto',
              fontSize: '0.875rem',
              fontFamily: 'var(--mono)'
            }}>
              {steps[step - 1].code}
            </pre>
          </div>

          <div style={{
            display: 'flex',
            justifyContent: 'space-between'
          }}>
            <button
              onClick={() => setStep(Math.max(1, step - 1))}
              disabled={step === 1}
              style={{
                padding: '0.5rem 1rem',
                color: 'rgba(255, 255, 255, 0.92)',
                background: 'rgba(255, 255, 255, 0.05)',
                borderRadius: '0.375rem',
                border: '1px solid rgba(255, 255, 255, 0.08)',
                cursor: 'pointer',
                fontWeight: 500,
                opacity: step === 1 ? 0.5 : 1
              }}
            >
              Previous
            </button>
            <button
              onClick={() => {
                if (step === steps.length) {
                  onClose()
                } else {
                  setStep(step + 1)
                }
              }}
              style={{
                padding: '0.5rem 1rem',
                background: '#7c5cff',
                color: 'white',
                borderRadius: '0.375rem',
                border: 'none',
                cursor: 'pointer',
                fontWeight: 500
              }}
            >
              {step === steps.length ? 'Get Started' : 'Next'}
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}

