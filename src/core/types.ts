// Una sospecha detectada por cualquiera de los analizadores (URL o página).
export interface Signal {
  id: string
  weight: number
  message: string
}
