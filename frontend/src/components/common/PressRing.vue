<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** Avance de la pulsación, de 0 a 1. */
    progreso: number
    /** Diámetro en píxeles. */
    tamano?: number
  }>(),
  {
    tamano: 36,
  },
)

const trazo = 3
const radio = computed(() => (props.tamano - trazo - 1) / 2)
const centro = computed(() => props.tamano / 2)
const circunferencia = computed(() => 2 * Math.PI * radio.value)
const avance = computed(() => Math.min(1, Math.max(0, props.progreso)))
const offset = computed(() => circunferencia.value * (1 - avance.value))
</script>

<template>
  <span
    class="pointer-events-none absolute top-1/2 left-1/2 z-20 -translate-x-1/2 -translate-y-1/2"
    :style="{ width: `${tamano}px`, height: `${tamano}px` }"
    aria-hidden="true"
    data-slot="press-ring"
  >
    <svg :width="tamano" :height="tamano" :viewBox="`0 0 ${tamano} ${tamano}`" class="-rotate-90">
      <circle
        :cx="centro"
        :cy="centro"
        :r="radio"
        fill="none"
        stroke="#e2e8f0"
        :stroke-width="trazo"
      />
      <circle
        :cx="centro"
        :cy="centro"
        :r="radio"
        fill="none"
        stroke="#0052cc"
        :stroke-width="trazo"
        stroke-linecap="round"
        :stroke-dasharray="circunferencia"
        :stroke-dashoffset="offset"
      />
    </svg>
  </span>
</template>
