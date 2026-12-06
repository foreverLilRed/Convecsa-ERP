<script setup lang="ts">
import { ArrowLeftIcon } from '@lucide/vue'
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'

import { Button } from '@/components/ui/button'
import { obtenerProyecto, obtenerResumenObra } from '@/services/construccion/construccionService'
import { getSession } from '@/services/auth/authService'
import { esAlmacen } from '@/types/auth'
import type { Proyecto, ProyectoResumen } from '@/types/construccion'

type TabObra = {
  name: string
  label: string
}

const TAB_OBRA: TabObra[] = [
  { name: 'obra-inicio', label: 'Resumen' },
  { name: 'obra-tareo', label: 'Tareo' },
  { name: 'obra-planilla', label: 'Planilla' },
  { name: 'obra-presupuesto', label: 'Presupuesto' },
  { name: 'obra-almacen', label: 'Almacén' },
  { name: 'obra-personal', label: 'Obreros' },
  { name: 'obra-recursos', label: 'Recursos' },
  { name: 'obra-avances', label: 'Avances' },
  { name: 'obra-financiamiento', label: 'Financiamiento' },
  { name: 'obra-rentabilidad', label: 'Rentabilidad' },
  { name: 'obra-documentos', label: 'Documentos' },
  { name: 'obra-bitacora', label: 'Bitácora' },
  { name: 'obra-soma', label: 'SOMA' },
]

const route = useRoute()
const router = useRouter()
const proyectoId = computed(() => Number(route.params.id))
const proyecto = ref<Proyecto | null>(null)
const resumen = ref<ProyectoResumen | null>(null)
const soloAlmacen = computed(() => esAlmacen(getSession()?.rol))

const tabs = computed(() => {
  if (!soloAlmacen.value) {
    return TAB_OBRA
  }
  return TAB_OBRA.filter((item) => item.name === 'obra-almacen')
})

const rutaActiva = computed(() => String(route.name ?? ''))

const estadoLabel = computed(() => {
  if (!proyecto.value) return ''
  if (!proyecto.value.activo) return 'Inactiva'
  if (proyecto.value.estadoObra === 'PARALIZADA') return 'Paralizada'
  if (proyecto.value.estadoObra === 'LIQUIDADA') return 'Liquidada'
  return 'En ejecución'
})

async function load() {
  if (!Number.isFinite(proyectoId.value) || proyectoId.value <= 0) {
    return
  }
  try {
    const [datos, indicadores] = await Promise.all([
      obtenerProyecto(proyectoId.value),
      obtenerResumenObra(proyectoId.value).catch(() => null),
    ])
    proyecto.value = datos
    resumen.value = indicadores
    if (datos) {
      document.title = `${datos.codigo} · ${datos.nombre}`
    }
  } catch {
    // El propio contenido muestra el error; el layout solo pierde los indicadores.
  }
}

function volverAObras() {
  void router.push({ name: 'proyectos' })
}

onMounted(() => {
  void load()
})

watch(proyectoId, () => {
  void load()
})
</script>

<template>
  <div class="min-h-screen bg-palette-soft text-slate-700">
    <header class="sticky top-0 z-30 border-b border-palette-navy/40 bg-palette-navy text-white">
      <div class="mx-auto flex max-w-[1600px] flex-wrap items-center gap-3 px-4 py-2.5">
        <Button
          variant="ghost"
          class="h-9 gap-1.5 px-2.5 text-white hover:bg-white/10 hover:text-white"
          type="button"
          @click="volverAObras"
        >
          <ArrowLeftIcon class="size-4" />
          Obras
        </Button>

        <div class="min-w-0 flex-1">
          <p class="truncate text-sm font-bold">
            <span v-if="proyecto" class="mr-2 rounded bg-white/15 px-1.5 py-0.5 font-mono text-[11px]">
              {{ proyecto.codigo }}
            </span>
            {{ proyecto?.nombre ?? 'Obra' }}
          </p>
          <p class="truncate text-[11px] text-white/70">
            <span v-if="proyecto?.ubicacion">{{ proyecto.ubicacion }} · </span>
            {{ estadoLabel }}
          </p>
        </div>

        <dl class="hidden gap-4 text-[11px] sm:flex">
          <div>
            <dt class="text-white/60">Obreros</dt>
            <dd class="font-bold">{{ resumen?.obrerosActivos ?? '—' }}</dd>
          </div>
          <div>
            <dt class="text-white/60">Alertas</dt>
            <dd class="font-bold" :class="(resumen?.alertasCriticas ?? 0) > 0 ? 'text-rose-300' : ''">
              {{ resumen?.alertas ?? '—' }}
            </dd>
          </div>
          <div>
            <dt class="text-white/60">Avance mes</dt>
            <dd class="font-bold">
              {{ resumen?.avanceMesPct == null ? '—' : `${resumen?.avanceMesPct}%` }}
            </dd>
          </div>
        </dl>
      </div>

      <nav class="mx-auto flex max-w-[1600px] gap-1 overflow-x-auto px-4 pb-1" aria-label="Secciones de la obra">
        <RouterLink
          v-for="item in tabs"
          :key="item.name"
          :to="{ name: item.name, params: { id: String(proyectoId) } }"
          class="whitespace-nowrap rounded-t-md px-3 py-2 text-xs font-semibold text-white/70 transition hover:bg-white/10 hover:text-white"
          :class="rutaActiva === item.name ? 'bg-palette-soft !text-palette-navy' : ''"
          :aria-current="rutaActiva === item.name ? 'page' : undefined"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
    </header>

    <main class="mx-auto max-w-[1600px] px-3 py-4 sm:px-4">
      <RouterView />
    </main>
  </div>
</template>
