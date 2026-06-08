export function Skeleton({ className = '', style = {} }: { className?: string; style?: React.CSSProperties }) {
  return (
    <div
      className={className}
      style={{
        animation: 'pulse 2s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        background: '#e5e7eb',
        borderRadius: '0.25rem',
        ...style
      }}
    />
  )
}

export function TableSkeleton({ rows = 5, cols = 4 }: { rows?: number; cols?: number }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} style={{ display: 'flex', gap: '1rem' }}>
          {Array.from({ length: cols }).map((_, j) => (
            <Skeleton key={j} style={{ height: '2rem', flex: 1 }} />
          ))}
        </div>
      ))}
    </div>
  )
}

