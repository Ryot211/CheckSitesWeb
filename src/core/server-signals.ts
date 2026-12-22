import { getDomain } from 'tldts'
import type { Signal } from './types'

const MAX_WEIGHT = 100

// Por privacidad, al servidor solo se envía el dominio registrado: nunca los
// subdominios, la ruta ni los parámetros, que pueden contener datos personales.
export function getRegistrableDomain(url: string): string | null {
  return getDomain(url)
}

// La respuesta del servidor no se usa tal cual: solo se aceptan señales con la
// forma esperada, y se copian únicamente los campos conocidos.
export function parseServerSignals(data: unknown): Signal[] {
  if (!isRecord(data) || !Array.isArray(data.signals)) {
    return []
  }

  return data.signals.filter(isValidSignal).map((signal) => ({
    id: signal.id,
    weight: signal.weight,
    message: signal.message,
  }))
}

function isValidSignal(value: unknown): value is Signal {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.message === 'string' &&
    typeof value.weight === 'number' &&
    value.weight >= 0 &&
    value.weight <= MAX_WEIGHT
  )
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}
