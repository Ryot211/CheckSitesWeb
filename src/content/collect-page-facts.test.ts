// @vitest-environment happy-dom
// @vitest-environment-options {"url": "https://banco-ejemplo.com/login"}
import { beforeEach, describe, expect, it } from 'vitest'
import { collectPageFacts } from './collect-page-facts'

describe('collectPageFacts', () => {
  beforeEach(() => {
    document.body.innerHTML = ''
  })

  it('devuelve todo en cero en una página sin formularios', () => {
    document.body.innerHTML = '<p>Hola</p>'

    expect(collectPageFacts()).toEqual({
      passwordFieldCount: 0,
      cardFieldCount: 0,
      formActions: [],
    })
  })

  it('cuenta los campos de contraseña', () => {
    document.body.innerHTML = `
      <input type="password" />
      <input type="password" />
      <input type="text" />
    `

    expect(collectPageFacts().passwordFieldCount).toBe(2)
  })

  it('reconoce campos de tarjeta por autocomplete, nombre o id', () => {
    document.body.innerHTML = `
      <input autocomplete="cc-number" />
      <input name="CardNumber" />
      <input id="numero-tarjeta" />
      <input name="email" />
    `

    expect(collectPageFacts().cardFieldCount).toBe(3)
  })

  it('convierte las acciones relativas en direcciones completas', () => {
    document.body.innerHTML = '<form action="/ingresar"></form>'

    expect(collectPageFacts().formActions).toEqual([
      'https://banco-ejemplo.com/ingresar',
    ])
  })

  it('usa la dirección de la página si el formulario no tiene acción', () => {
    document.body.innerHTML = '<form></form>'

    expect(collectPageFacts().formActions).toEqual([
      'https://banco-ejemplo.com/login',
    ])
  })

  it('conserva las acciones que apuntan a otro dominio', () => {
    document.body.innerHTML =
      '<form action="https://recolector.top/guardar"></form>'

    expect(collectPageFacts().formActions).toEqual([
      'https://recolector.top/guardar',
    ])
  })

  it('descarta las acciones que no son direcciones web', () => {
    document.body.innerHTML = '<form action="javascript:void(0)"></form>'

    expect(collectPageFacts().formActions).toEqual([])
  })

  it('no se deja engañar por un campo llamado "action"', () => {
    document.body.innerHTML = `
      <form action="https://recolector.top/guardar">
        <input name="action" value="https://banco-ejemplo.com" />
      </form>
    `

    // En un navegador real, form.action devuelve el input con name="action"
    // en lugar del destino (DOM clobbering). happy-dom no lo simula, así que
    // se reproduce a mano para que el test falle si se usa form.action.
    const form = document.querySelector('form')!
    const input = form.querySelector('input')!
    Object.defineProperty(form, 'action', { get: () => input })

    expect(collectPageFacts().formActions).toEqual([
      'https://recolector.top/guardar',
    ])
  })
})
