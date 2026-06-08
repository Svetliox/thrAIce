import type {ReactNode} from 'react'
import {Component} from 'react'

interface Props {
  children: ReactNode
  fallback?: ReactNode
}

interface State {
  hasError: boolean
  error?: Error
  errorInfo?: React.ErrorInfo
}

export class ErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props)
    this.state = { hasError: false }
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error }
  }

  componentDidCatch(error: Error, errorInfo: React.ErrorInfo) {
    console.error('ErrorBoundary caught error:', error, errorInfo)
    this.setState({ error, errorInfo })
  }

  render() {
    if (this.state.hasError) {
      if (this.props.fallback) {
        return this.props.fallback
      }

      return (
        <div style={{
          minHeight: '100vh',
          background: '#f9fafb',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          padding: '1rem'
        }}>
          <div style={{
            maxWidth: '48rem',
            width: '100%',
            background: 'white',
            borderRadius: '0.5rem',
            boxShadow: '0 1px 3px 0 rgb(0 0 0 / 0.1)',
            padding: '2rem'
          }}>
            <div style={{ display: 'flex', alignItems: 'flex-start', gap: '1rem' }}>
              <svg
                style={{ width: '3rem', height: '3rem', color: '#ef4444', flexShrink: 0 }}
                fill="none"
                viewBox="0 0 24 24"
                stroke="currentColor"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
                />
              </svg>
              <div style={{ flex: 1 }}>
                <h1 style={{
                  fontSize: '1.5rem',
                  fontWeight: 700,
                  color: '#111827',
                  marginBottom: '0.5rem'
                }}>
                  Something went wrong
                </h1>
                <p style={{
                  color: '#6b7280',
                  marginBottom: '1rem'
                }}>
                  The application encountered an unexpected error. Please try refreshing the page.
                </p>

                {this.state.error && (
                  <details style={{ marginBottom: '1rem' }}>
                    <summary style={{
                      cursor: 'pointer',
                      fontSize: '0.875rem',
                      fontWeight: 500,
                      color: '#374151'
                    }}>
                      Technical details
                    </summary>
                    <div style={{
                      marginTop: '0.5rem',
                      background: '#f9fafb',
                      border: '1px solid #e5e7eb',
                      borderRadius: '0.25rem',
                      padding: '1rem',
                      overflow: 'auto'
                    }}>
                      <p style={{
                        fontSize: '0.875rem',
                        fontFamily: 'monospace',
                        color: '#dc2626',
                        marginBottom: '0.5rem'
                      }}>
                        {this.state.error.toString()}
                      </p>
                      {this.state.errorInfo && (
                        <pre style={{
                          fontSize: '0.75rem',
                          color: '#374151',
                          overflowX: 'auto',
                          whiteSpace: 'pre-wrap'
                        }}>
                          {this.state.errorInfo.componentStack}
                        </pre>
                      )}
                    </div>
                  </details>
                )}

                <div style={{ display: 'flex', gap: '0.75rem' }}>
                  <button
                    onClick={() => window.location.reload()}
                    style={{
                      padding: '0.5rem 1rem',
                      background: '#2563eb',
                      color: 'white',
                      borderRadius: '0.375rem',
                      border: 'none',
                      cursor: 'pointer',
                      fontWeight: 500
                    }}
                  >
                    Refresh Page
                  </button>
                  <button
                    onClick={() => window.location.href = '/'}
                    style={{
                      padding: '0.5rem 1rem',
                      background: '#e5e7eb',
                      color: '#374151',
                      borderRadius: '0.375rem',
                      border: 'none',
                      cursor: 'pointer',
                      fontWeight: 500
                    }}
                  >
                    Go Home
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      )
    }

    return this.props.children
  }
}


