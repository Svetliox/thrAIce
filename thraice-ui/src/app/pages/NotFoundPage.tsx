import {useNavigate} from 'react-router-dom'

export function NotFoundPage() {
  const navigate = useNavigate()

  return (
    <div style={{
      minHeight: '100vh',
      background: '#f9fafb',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      padding: '1rem'
    }}>
      <div style={{ textAlign: 'center' }}>
        <div style={{ marginBottom: '2rem' }}>
          <h1 style={{
            fontSize: '9rem',
            fontWeight: 700,
            color: '#d1d5db',
            lineHeight: 1
          }}>
            404
          </h1>
        </div>
        <h2 style={{
          fontSize: '1.875rem',
          fontWeight: 700,
          color: '#111827',
          marginBottom: '1rem'
        }}>
          Page not found
        </h2>
        <p style={{
          color: '#6b7280',
          marginBottom: '2rem',
          maxWidth: '28rem',
          margin: '0 auto 2rem'
        }}>
          The page you're looking for doesn't exist or has been moved.
        </p>
        <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
          <button
            onClick={() => navigate(-1)}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.5rem',
              padding: '0.5rem 1rem',
              background: '#e5e7eb',
              color: '#374151',
              borderRadius: '0.375rem',
              border: 'none',
              cursor: 'pointer',
              fontWeight: 500
            }}
          >
            <svg
              style={{ width: '1rem', height: '1rem' }}
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M10 19l-7-7m0 0l7-7m-7 7h18"
              />
            </svg>
            Go Back
          </button>
          <button
            onClick={() => navigate('/projects')}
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
            Go to Projects
          </button>
        </div>
      </div>
    </div>
  )
}

