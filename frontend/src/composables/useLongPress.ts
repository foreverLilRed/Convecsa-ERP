import { onBeforeUnmount, ref } from 'vue'

export type UseLongPressOptions = {
  /** Tiempo en milisegundos que hay que mantener presionado. */
  umbralMs?: number
  /** Desplazamiento en píxeles que cancela la pulsación (para no romper el scroll). */
  toleranciaPx?: number
}

/**
 * Gesto de pulsación larga sobre un elemento.
 *
 * Uso en plantilla:
 *   @pointerdown="iniciar($event, () => accion())"
 *   @pointermove="mover"
 *   @pointerup="terminar"
 *   @pointerleave="terminar"
 *   @pointercancel="cancelar"
 *   @click="if (!consumioClic()) { ...accion corta... }"
 */
export function useLongPress(options: UseLongPressOptions = {}) {
  const umbralMs = options.umbralMs ?? 1000
  const toleranciaPx = options.toleranciaPx ?? 8

  /** Avance de la pulsación actual, de 0 a 1. Sirve para dibujar el indicador. */
  const progreso = ref(0)
  /** True mientras el puntero está presionado y la pulsación sigue activa. */
  const presionando = ref(false)

  let temporizador: ReturnType<typeof setTimeout> | null = null
  let animacion: number | null = null
  let origen: { x: number; y: number } | null = null
  let pointerId: number | null = null
  let disparado = false
  let inicio = 0

  function limpiarTemporizador() {
    if (temporizador !== null) {
      clearTimeout(temporizador)
      temporizador = null
    }
  }

  function limpiarAnimacion() {
    if (animacion !== null) {
      cancelAnimationFrame(animacion)
      animacion = null
    }
  }

  function detenerIndicador() {
    limpiarAnimacion()
    presionando.value = false
    progreso.value = 0
  }

  function animar() {
    const transcurrido = performance.now() - inicio
    progreso.value = Math.min(1, transcurrido / umbralMs)
    if (progreso.value < 1) {
      animacion = requestAnimationFrame(animar)
    }
  }

  function iniciar(event: PointerEvent, alMantener: () => void) {
    if (event.button !== 0 || !event.isPrimary) {
      return
    }
    limpiarTemporizador()
    limpiarAnimacion()
    disparado = false
    pointerId = event.pointerId
    origen = { x: event.clientX, y: event.clientY }
    inicio = performance.now()
    presionando.value = true
    progreso.value = 0
    animacion = requestAnimationFrame(animar)
    temporizador = setTimeout(() => {
      temporizador = null
      disparado = true
      detenerIndicador()
      alMantener()
    }, umbralMs)
  }

  function mover(event: PointerEvent) {
    if (temporizador === null || !origen || event.pointerId !== pointerId) {
      return
    }
    const dx = event.clientX - origen.x
    const dy = event.clientY - origen.y
    if (Math.hypot(dx, dy) > toleranciaPx) {
      limpiarTemporizador()
      origen = null
      detenerIndicador()
      // El puntero se movió: es un scroll o arrastre, no un clic corto.
      disparado = true
    }
  }

  function terminar() {
    limpiarTemporizador()
    origen = null
    detenerIndicador()
  }

  function cancelar() {
    limpiarTemporizador()
    detenerIndicador()
    origen = null
    pointerId = null
    disparado = false
  }

  /** Devuelve true una sola vez si la última pulsación fue larga. */
  function consumioClic(): boolean {
    if (!disparado) {
      return false
    }
    disparado = false
    return true
  }

  onBeforeUnmount(() => {
    limpiarTemporizador()
    limpiarAnimacion()
  })

  return { iniciar, mover, terminar, cancelar, consumioClic, progreso, presionando }
}
