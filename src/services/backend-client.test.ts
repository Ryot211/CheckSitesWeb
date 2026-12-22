import { describe, expect, it, vi } from 'vitest'
import { fetchServerSignals } from './backend-client'

const BASE_URL = 'https://api.test'

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('fetchServerSignals', () => {
  it('envía solo el dominio y devuelve las señales validadas', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      jsonResponse({
        domain: 'banco-falso.com',
        signals: [{ id: 'young-domain', weight: 40, message: 'Nuevo.' }],
      }),
    )

    const signals = await fetchServerSignals('banco-falso.com', {
      baseUrl: BASE_URL,
      fetchImpl,
    })

    expect(signals).toEqual([
      { id: 'young-domain', weight: 40, message: 'Nuevo.' },
    ])
    const [url, init] = fetchImpl.mock.calls[0]
    expect(url).toBe('https://api.test/api/v1/domains/analysis')
    expect(init.method).toBe('POST')
    expect(JSON.parse(init.body)).toEqual({ domain: 'banco-falso.com' })
  })

  it('falla si el servidor responde con un error', async () => {
    const fetchImpl = vi
      .fn()
      .mockResolvedValue(jsonResponse({ status: 429 }, 429))

    await expect(
      fetchServerSignals('banco.com', { baseUrl: BASE_URL, fetchImpl }),
    ).rejects.toThrow('429')
  })

  it('falla si el servidor no responde a tiempo', async () => {
    // Una respuesta que nunca llega, salvo que se cancele la petición.
    const fetchImpl = vi.fn(
      (_input: RequestInfo | URL, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('Cancelada', 'AbortError')),
          )
        }),
    )

    await expect(
      fetchServerSignals('banco.com', {
        baseUrl: BASE_URL,
        fetchImpl,
        timeoutMs: 10,
      }),
    ).rejects.toThrow()
  })
})
