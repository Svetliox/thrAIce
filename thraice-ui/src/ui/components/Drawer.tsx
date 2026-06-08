import {useEffect} from 'react'

export function Drawer({ title, isOpen, onClose, children }: {
  title: string
  isOpen: boolean
  onClose: () => void
  children: React.ReactNode
}) {
  useEffect(() => {
    if (!isOpen) return
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [isOpen, onClose])

  if (!isOpen) return null

  return (
    <div className="Drawer__backdrop" role="dialog" aria-modal="true" aria-label={title}>
      <div className="Drawer">
        <div className="Drawer__header">
          <div className="Drawer__title mono">{title}</div>
          <button className="Button Button--secondary" onClick={onClose}>
            Close
          </button>
        </div>
        <div className="Drawer__content">{children}</div>
      </div>
    </div>
  )
}
