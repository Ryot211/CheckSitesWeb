export type ServerStatus = 'off' | 'loading' | 'ok' | 'error'

interface ServerToggleProps {
  enabled: boolean
  status: ServerStatus
  onChange: (enabled: boolean) => void
}

const STATUS_MESSAGES: Record<ServerStatus, string> = {
  off: 'Desactivado: nada sale de tu navegador.',
  loading: 'Consultando el servidor...',
  ok: 'Solo se envió el dominio, sin la dirección completa.',
  error: 'Servidor no disponible: se muestra solo el análisis local.',
}

export function ServerToggle({ enabled, status, onChange }: ServerToggleProps) {
  return (
    <footer className="pill popup-footer">
      <label className="server-toggle">
        <input
          type="checkbox"
          role="switch"
          checked={enabled}
          onChange={(event) => onChange(event.target.checked)}
        />
        <span>Análisis en servidor</span>
      </label>
      <p className="server-status" aria-live="polite">
        {STATUS_MESSAGES[status]}
      </p>
    </footer>
  )
}
