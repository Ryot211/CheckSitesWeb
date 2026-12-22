import { parseServerSignals } from '../core/server-signals'
import type { Signal } from '../core/types'

const DEFAULT_TIMEOUT_MS = 6000

interface BackendClientOptions {
  baseUrl?: string
  timeoutMs?: number
  // Se puede reemplazar en los tests para no salir a la red.
  fetchImpl?: typeof fetch
}

export const BACKEND_URL: string =
  import.meta.env.VITE_BACKEND_URL ?? 'http://localhost:8080'

export async function fetchServerSignals(
  domain: string,
  {
    baseUrl = BACKEND_URL,
    timeoutMs = DEFAULT_TIMEOUT_MS,
    fetchImpl = fetch,
  }: BackendClientOptions = {},
): Promise<Signal[]> {
  const response = await fetchImpl(`${baseUrl}/api/v1/domains/analysis`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ domain }),
    signal: AbortSignal.timeout(timeoutMs),
  })

  if (!response.ok) {
    throw new Error(`El servidor respondió ${response.status}`)
  }

  return parseServerSignals(await response.json())
}
