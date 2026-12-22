import { describe, expect, it } from 'vitest'
import { getRegistrableDomain, parseServerSignals } from './server-signals'

describe('getRegistrableDomain', () => {
  it('devuelve solo el dominio registrado, sin subdominios ni ruta', () => {
    expect(
      getRegistrableDomain('https://login.banco-falso.com/cuenta?token=123'),
    ).toBe('banco-falso.com')
  })

  it('respeta los sufijos de dos partes como .com.ec', () => {
    expect(getRegistrableDomain('https://www.produbanco.com.ec/')).toBe(
      'produbanco.com.ec',
    )
  })

  it('devuelve null para direcciones IP', () => {
    expect(getRegistrableDomain('http://192.168.1.10/login')).toBeNull()
  })
})

describe('parseServerSignals', () => {
  it('acepta una respuesta con señales válidas', () => {
    const signals = parseServerSignals({
      domain: 'banco-falso.com',
      signals: [{ id: 'young-domain', weight: 40, message: 'Dominio nuevo.' }],
    })

    expect(signals).toEqual([
      { id: 'young-domain', weight: 40, message: 'Dominio nuevo.' },
    ])
  })

  it('descarta las señales con una forma inválida', () => {
    const signals = parseServerSignals({
      signals: [
        { id: 'ok', weight: 10, message: 'Válida.' },
        { id: 'sin-mensaje', weight: 10 },
        { id: 'peso-texto', weight: '10', message: 'x' },
        { id: 'peso-excesivo', weight: 500, message: 'x' },
        { id: 'peso-negativo', weight: -5, message: 'x' },
        null,
        'texto suelto',
      ],
    })

    expect(signals.map((s) => s.id)).toEqual(['ok'])
  })

  it('devuelve una lista vacía si la respuesta no tiene la forma esperada', () => {
    expect(parseServerSignals(null)).toEqual([])
    expect(parseServerSignals({ signals: 'no es una lista' })).toEqual([])
    expect(parseServerSignals('texto')).toEqual([])
  })

  it('descarta los campos extra de cada señal', () => {
    const [signal] = parseServerSignals({
      signals: [
        { id: 'a', weight: 5, message: 'm', html: '<script>alert(1)</script>' },
      ],
    })

    expect(signal).toEqual({ id: 'a', weight: 5, message: 'm' })
  })
})
