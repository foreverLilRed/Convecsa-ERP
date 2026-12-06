<script setup lang="ts">
import { PlusIcon, XIcon } from '@lucide/vue'
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from 'vue-sonner'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { getSession } from '@/services/auth/authService'
import {
  crearProyecto,
  listarProyectos,
  listarResumenesObra,
  obtenerCatalogosConstruccion,
} from '@/services/construccion/construccionService'
import { esAlmacen, esGerencia } from '@/types/auth'
import type { ConstruccionCatalogos, Proyecto, ProyectoResumen } from '@/types/construccion'

type FiltroObra = 'TODAS' | 'ACTIVAS' | 'EJECUCION' | 'PARALIZADAS'

const FILTROS: { value: FiltroObra; label: string }[] = [
  { value: 'TODAS', label: 'Todas' },
  { value: 'ACTIVAS', label: 'Activas' },
  { value: 'EJECUCION', label: 'En ejecución' },
  { value: 'PARALIZADAS', label: 'Paralizadas' },
]

const inputClass =
  'mt-1.5 block h-10 min-w-0 w-full rounded-lg border border-slate-200 bg-white px-3 py-0 text-sm text-slate-900 placeholder-slate-400 focus:border-sky-600 focus:outline-none focus:ring-2 focus:ring-sky-500/20'

const money = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' })
const router = useRouter()
const loading = ref(true)
const proyectos = ref<Proyecto[]>([])
const resumenes = ref<Record<number, ProyectoResumen>>({})
const filtro = ref<FiltroObra>('TODAS')
const catalogos = ref<ConstruccionCatalogos | null>(null)
const modalOpen = ref(false)
const submitting = ref(false)
const formError = ref('')
const form = reactive({
  codigo: '',
  nombre: '',
  ubicacion: '',
  centroCosto: '',
  valorObra: '',
  nivelRiesgo: '' as '' | 'BAJO' | 'MEDIO' | 'ALTO',
  tasaSctrSalud: '',
  tasaSctrPension: '',
})

const gerencia = computed(() => esGerencia(getSession()?.rol))
const almacenRol = computed(() => esAlmacen(getSession()?.rol))

function abrirObra(id: number) {
  if (almacenRol.value) {
    void router.push({ name: 'proyecto-almacen', params: { id: String(id) } })
    return
  }
  const ruta = router.resolve({ name: 'obra-inicio', params: { id: String(id) } })
  const abierta = window.open(ruta.href, '_blank')
  if (!abierta) {
    toast.error('El navegador bloqueó la nueva pestaña. Permita ventanas emergentes para este sitio.')
    return
  }
  abierta.opener = null
}

function onTarjetaKey(event: KeyboardEvent, id: number) {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    abrirObra(id)
  }
}

const proyectosFiltrados = computed(() => {
  const lista = proyectos.value
  if (filtro.value === 'ACTIVAS') {
    return lista.filter((item) => item.activo)
  }
  if (filtro.value === 'EJECUCION') {
    return lista.filter((item) => item.estadoObra === 'EN_EJECUCION')
  }
  if (filtro.value === 'PARALIZADAS') {
    return lista.filter((item) => item.estadoObra === 'PARALIZADA')
  }
  return lista
})

function resumenDe(id: number): ProyectoResumen | null {
  return resumenes.value[id] ?? null
}

function avanceBarra(resumen: ProyectoResumen | null): number {
  const valor = Number(resumen?.avanceMesPct ?? 0)
  return Math.max(0, Math.min(100, valor))
}

function estadoBadgeClase(proyecto: Proyecto): string {
  if (!proyecto.activo) {
    return 'border-slate-300 bg-slate-100 text-slate-600'
  }
  if (proyecto.estadoObra === 'PARALIZADA') {
    return 'border-amber-300 bg-amber-50 text-amber-800'
  }
  if (proyecto.estadoObra === 'LIQUIDADA') {
    return 'border-slate-300 bg-slate-100 text-slate-600'
  }
  return 'border-emerald-300 bg-emerald-50 text-emerald-800'
}

function fechaCorta(valor: string | null | undefined): string {
  if (!valor) return '—'
  const [y, m, d] = valor.split('-')
  return d && m && y ? `${d}/${m}/${y}` : valor
}

const activos = computed(() => proyectos.value.filter((item) => item.activo).length)
const hayAlertaUit = computed(() => proyectos.value.some((item) => item.alertaUit))
const umbralUit = computed(() => catalogos.value?.umbralUit ?? 275000)
const uitAnio = computed(() => catalogos.value?.uitAnio ?? proyectos.value[0]?.uitAnio ?? new Date().getFullYear())
const formAlertaUit = computed(() => {
  const valor = Number(form.valorObra.replace(',', '.'))
  return form.valorObra.trim() !== '' && Number.isFinite(valor) && valor > umbralUit.value
})

async function load() {
  loading.value = true
  try {
    const [lista, cats, listaResumenes] = await Promise.all([
      listarProyectos(),
      obtenerCatalogosConstruccion(),
      listarResumenesObra().catch(() => [] as ProyectoResumen[]),
    ])
    proyectos.value = lista
    catalogos.value = cats
    resumenes.value = Object.fromEntries(listaResumenes.map((item) => [item.proyectoId, item]))
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'No se pudieron cargar las obras.')
  } finally {
    loading.value = false
  }
}

function formatValor(valor: number | null): string {
  return valor == null ? '—' : money.format(valor)
}

function parseTasa(texto: string): number | false {
  const limpio = texto.trim().replace(',', '.')
  if (!limpio) {
    return 0
  }
  const valor = Number(limpio)
  if (!Number.isFinite(valor) || valor < 0 || valor > 1) {
    return false
  }
  return valor
}

function formatTasa(valor: number | null): string {
  if (valor == null || valor === 0) {
    return '—'
  }
  return `${(valor * 100).toLocaleString('es-PE', { maximumFractionDigits: 4 })}%`
}

function riesgoLabel(valor: Proyecto['nivelRiesgo']): string {
  if (valor === 'BAJO') return 'Bajo'
  if (valor === 'MEDIO') return 'Medio'
  if (valor === 'ALTO') return 'Alto'
  return '—'
}

function estadoObraLabel(estado: Proyecto['estadoObra'] | undefined): string {
  if (estado === 'PARALIZADA') return 'Paralizada'
  if (estado === 'LIQUIDADA') return 'Liquidada'
  return 'En ejecución'
}

function estadoCelda(proyecto: Proyecto): string {
  const estado = estadoObraLabel(proyecto.estadoObra)
  return proyecto.activo ? estado : `${estado} · Inactiva`
}

function lockBodyScroll() {
  const scrollbarWidth = window.innerWidth - document.documentElement.clientWidth
  document.body.style.overflow = 'hidden'
  document.body.style.paddingRight = scrollbarWidth > 0 ? `${scrollbarWidth}px` : ''
}

function unlockBodyScroll() {
  document.body.style.overflow = ''
  document.body.style.paddingRight = ''
}

function onDocumentKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && modalOpen.value && !submitting.value) {
    modalOpen.value = false
  }
}

watch(modalOpen, (isOpen) => {
  if (isOpen) {
    form.codigo = ''
    form.nombre = ''
    form.ubicacion = ''
    form.centroCosto = ''
    form.valorObra = ''
    form.nivelRiesgo = ''
    form.tasaSctrSalud = ''
    form.tasaSctrPension = ''
    formError.value = ''
    submitting.value = false
    lockBodyScroll()
    document.addEventListener('keydown', onDocumentKeydown)
  } else {
    document.removeEventListener('keydown', onDocumentKeydown)
  }
})

onUnmounted(() => {
  document.removeEventListener('keydown', onDocumentKeydown)
  unlockBodyScroll()
})

onMounted(() => {
  void load()
})

async function onCrear() {
  formError.value = ''
  if (!form.codigo.trim() || !form.nombre.trim()) {
    formError.value = 'Ingrese código y nombre de la obra.'
    toast.error(formError.value)
    return
  }
  const valorTexto = form.valorObra.trim().replace(',', '.')
  let valorObra: number | null = null
  if (valorTexto) {
    valorObra = Number(valorTexto)
    if (!Number.isFinite(valorObra) || valorObra < 0) {
      formError.value = 'El valor de obra debe ser un monto válido.'
      toast.error(formError.value)
      return
    }
  }
  const tasaSalud = parseTasa(form.tasaSctrSalud)
  const tasaPension = parseTasa(form.tasaSctrPension)
  if (tasaSalud === false || tasaPension === false) {
    formError.value = 'Las tasas SCTR deben ser un decimal entre 0 y 1.'
    toast.error(formError.value)
    return
  }
  submitting.value = true
  try {
    const creado = await crearProyecto({
      codigo: form.codigo.trim(),
      nombre: form.nombre.trim(),
      ubicacion: form.ubicacion.trim() || null,
      centroCosto: form.centroCosto.trim() || null,
      valorObra,
      nivelRiesgo: form.nivelRiesgo || null,
      tasaSctrSalud: tasaSalud,
      tasaSctrPension: tasaPension,
      estadoObra: 'EN_EJECUCION',
    })
    if (creado.alertaUit) {
      toast.warning(
        `Obra registrada. El valor supera 50 UIT (${creado.uitAnio}); es una alerta, no un bloqueo.`,
      )
    } else {
      toast.success('Obra registrada.')
    }
    modalOpen.value = false
    await load()
  } catch (err) {
    const message = err instanceof Error ? err.message : 'No se pudo crear la obra.'
    formError.value = message
    toast.error(message)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section>
    <p class="text-xs font-semibold uppercase tracking-widest text-palette-royal">Proyectos</p>
    <h2 class="mt-2 text-2xl font-bold tracking-tight text-palette-navy sm:text-3xl">Obras</h2>
    <p class="mt-3 max-w-2xl text-sm leading-relaxed text-slate-500">
      Obras de construcción civil para tareo semanal y liquidación de planilla RCC. El personal se
      asigna al registrar un contrato del régimen Construcción Civil.
    </p>

    <div
      v-if="hayAlertaUit"
      class="mt-4 rounded-lg border border-amber-300 bg-amber-50 px-4 py-3 text-sm text-amber-950"
    >
      Hay obras cuyo valor supera 50 UIT ({{ uitAnio }}). Es una alerta informativa: no bloquea el
      tareo ni la liquidación.
    </div>

    <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
      <div class="flex flex-wrap gap-1.5" role="group" aria-label="Filtrar obras">
        <button
          v-for="item in FILTROS"
          :key="item.value"
          type="button"
          class="rounded-full border px-3 py-1.5 text-xs font-semibold transition"
          :class="filtro === item.value
            ? 'border-palette-navy bg-palette-navy text-white'
            : 'border-slate-200 bg-white text-slate-600 hover:border-palette-cyan hover:text-palette-navy'"
          @click="filtro = item.value"
        >
          {{ item.label }}
        </button>
      </div>
      <Button
        v-if="gerencia"
        class="h-10 bg-palette-navy px-4 text-white hover:bg-palette-royal"
        type="button"
        @click="modalOpen = true"
      >
        <PlusIcon data-icon="inline-start" />
        Nueva obra
      </Button>
    </div>

    <p class="mt-3 text-sm text-slate-500">
      {{ loading
        ? 'Cargando…'
        : `${proyectosFiltrados.length} obra${proyectosFiltrados.length === 1 ? '' : 's'} · ${activos} activa${activos === 1 ? '' : 's'}` }}
    </p>

    <div v-if="loading" class="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
      <Skeleton v-for="card in 6" :key="card" class="h-56 w-full rounded-xl" />
    </div>

    <div v-else-if="!proyectosFiltrados.length" class="mt-4 rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
      <p class="text-sm text-slate-500">
        {{ proyectos.length ? 'No hay obras con ese filtro.' : 'No hay obras registradas.' }}
      </p>
      <Button
        v-if="gerencia && !proyectos.length"
        class="mt-4 h-10 bg-palette-navy px-4 text-white hover:bg-palette-royal"
        type="button"
        @click="modalOpen = true"
      >
        <PlusIcon data-icon="inline-start" />
        Nueva obra
      </Button>
    </div>

    <div v-else class="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
      <article
        v-for="proyecto in proyectosFiltrados"
        :key="proyecto.id"
        role="button"
        tabindex="0"
        class="group flex cursor-pointer flex-col rounded-xl border border-palette-cyan/70 bg-white p-4 text-left transition hover:-translate-y-0.5 hover:border-palette-royal hover:shadow-lg focus-visible:border-sky-600 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-500/30"
        :aria-label="`Abrir obra ${proyecto.nombre}`"
        @click="abrirObra(proyecto.id)"
        @keydown="onTarjetaKey($event, proyecto.id)"
      >
        <div class="flex items-start justify-between gap-2">
          <div class="min-w-0">
            <span class="inline-flex items-center rounded bg-palette-ice px-2 py-0.5 font-mono text-[11px] font-bold text-palette-navy">
              {{ proyecto.codigo }}
            </span>
            <h3 class="mt-1.5 truncate text-base font-bold text-palette-navy" :title="proyecto.nombre">
              {{ proyecto.nombre }}
            </h3>
            <p class="mt-0.5 truncate text-xs text-slate-500">
              {{ proyecto.ubicacion || 'Sin ubicación' }}
            </p>
          </div>
          <Badge class="shrink-0 border" :class="estadoBadgeClase(proyecto)">
            {{ estadoCelda(proyecto) }}
          </Badge>
        </div>

        <p class="mt-2 truncate text-xs text-slate-600">
          <span v-if="proyecto.clienteRazon">{{ proyecto.clienteRazon }}</span>
          <span v-if="proyecto.clienteRuc" class="text-slate-400"> · RUC {{ proyecto.clienteRuc }}</span>
          <span v-if="!proyecto.clienteRazon && !proyecto.clienteRuc" class="text-slate-400">Sin cliente registrado</span>
        </p>

        <div class="mt-3 flex flex-wrap items-baseline gap-2">
          <p class="text-lg font-bold text-palette-navy">{{ formatValor(proyecto.valorObra) }}</p>
          <span
            v-if="proyecto.alertaUit"
            class="rounded bg-amber-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-amber-800"
            title="El valor de obra supera 50 UIT: es una alerta informativa"
          >
            UIT &gt; 50
          </span>
        </div>

        <dl class="mt-3 grid grid-cols-2 gap-2 border-t border-slate-100 pt-3 text-xs">
          <div>
            <dt class="text-slate-500">Obreros</dt>
            <dd class="font-semibold text-slate-800">{{ resumenDe(proyecto.id)?.obrerosActivos ?? '—' }}</dd>
          </div>
          <div>
            <dt class="text-slate-500">Alertas</dt>
            <dd
              class="font-semibold"
              :class="(resumenDe(proyecto.id)?.alertasCriticas ?? 0) > 0 ? 'text-rose-700' : 'text-slate-800'"
            >
              {{ resumenDe(proyecto.id)?.alertas ?? '—' }}
            </dd>
          </div>
          <div>
            <dt class="text-slate-500">Avance del mes</dt>
            <dd class="font-semibold text-slate-800">
              {{ resumenDe(proyecto.id)?.avanceMesPct == null ? 'Sin avance' : `${resumenDe(proyecto.id)?.avanceMesPct}%` }}
            </dd>
          </div>
          <div>
            <dt class="text-slate-500">Valorizaciones</dt>
            <dd class="font-semibold text-slate-800">{{ resumenDe(proyecto.id)?.valorizacionesPendientes ?? 0 }} pend.</dd>
          </div>
        </dl>

        <div
          v-if="resumenDe(proyecto.id)?.avanceMesPct != null"
          class="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-slate-100"
          :title="`Avance del mes: ${resumenDe(proyecto.id)?.avanceMesPct}%`"
        >
          <span class="block h-full rounded-full bg-palette-royal" :style="{ width: `${avanceBarra(resumenDe(proyecto.id))}%` }" />
        </div>

        <div class="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-slate-100 pt-3 text-[11px] text-slate-500">
          <span>Riesgo: <strong class="text-slate-700">{{ riesgoLabel(proyecto.nivelRiesgo) }}</strong></span>
          <span>SCTR: {{ formatTasa(proyecto.tasaSctrSalud) }} / {{ formatTasa(proyecto.tasaSctrPension) }}</span>
          <span>{{ fechaCorta(proyecto.fechaInicio) }} – {{ fechaCorta(proyecto.fechaFin) }}</span>
          <span v-if="proyecto.centroCosto">CC {{ proyecto.centroCosto }}</span>
        </div>

        <p class="mt-3 inline-flex items-center gap-1 text-xs font-semibold text-palette-royal group-hover:text-palette-navy">
          Abrir obra
          <span aria-hidden="true">→</span>
        </p>
      </article>
    </div>


    <Teleport to="body">
      <Transition name="modal" :duration="{ enter: 240, leave: 220 }" @after-leave="unlockBodyScroll">
        <div v-if="modalOpen" class="fixed inset-0 z-50 overflow-y-auto">
          <div class="fixed inset-0 bg-palette-navy/40" @click="!submitting && (modalOpen = false)" />
          <div class="relative flex min-h-full items-center justify-center p-4">
            <section
              class="relative z-10 w-full max-w-lg rounded-2xl border border-palette-cyan/70 bg-white shadow-lg"
              role="dialog"
              aria-modal="true"
            >
              <header class="flex items-center justify-between border-b border-palette-cyan/70 px-5 py-4">
                <h2 class="text-lg font-bold text-palette-navy">Nueva obra</h2>
                <Button variant="ghost" size="icon" type="button" :disabled="submitting" @click="modalOpen = false">
                  <XIcon />
                </Button>
              </header>
              <form class="grid gap-4 px-5 py-5" @submit.prevent="onCrear">
                <p v-if="formError" class="text-sm text-red-600">{{ formError }}</p>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-codigo">Código</label>
                  <input id="obra-codigo" v-model="form.codigo" maxlength="20" :class="inputClass" />
                </div>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-nombre">Nombre</label>
                  <input id="obra-nombre" v-model="form.nombre" maxlength="160" :class="inputClass" />
                </div>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-ubicacion">Ubicación</label>
                  <input id="obra-ubicacion" v-model="form.ubicacion" maxlength="120" :class="inputClass" />
                </div>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-cc">Centro de costo</label>
                  <input id="obra-cc" v-model="form.centroCosto" maxlength="40" :class="inputClass" />
                </div>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-riesgo">Nivel de riesgo SCTR</label>
                  <select id="obra-riesgo" v-model="form.nivelRiesgo" :class="inputClass">
                    <option value="">Sin definir</option>
                    <option value="BAJO">Bajo</option>
                    <option value="MEDIO">Medio</option>
                    <option value="ALTO">Alto</option>
                  </select>
                </div>
                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="text-sm font-medium text-slate-700" for="obra-sctr-salud">Tasa SCTR salud</label>
                    <input
                      id="obra-sctr-salud"
                      v-model="form.tasaSctrSalud"
                      inputmode="decimal"
                      placeholder="0.0125"
                      :class="inputClass"
                    />
                  </div>
                  <div>
                    <label class="text-sm font-medium text-slate-700" for="obra-sctr-pension">Tasa SCTR pensión</label>
                    <input
                      id="obra-sctr-pension"
                      v-model="form.tasaSctrPension"
                      inputmode="decimal"
                      placeholder="0.0125"
                      :class="inputClass"
                    />
                  </div>
                </div>
                <p class="text-xs text-slate-500">
                  Ingrese la tasa en decimal (1.25% = 0.0125). Cero no genera línea de aporte.
                </p>
                <div>
                  <label class="text-sm font-medium text-slate-700" for="obra-valor">Valor de obra (S/)</label>
                  <input
                    id="obra-valor"
                    v-model="form.valorObra"
                    inputmode="decimal"
                    placeholder="Opcional"
                    :class="inputClass"
                  />
                  <p v-if="formAlertaUit" class="mt-1.5 text-xs text-amber-800">
                    El valor supera 50 UIT ({{ money.format(umbralUit) }} en {{ uitAnio }}). Se puede
                    guardar: es una alerta, no un bloqueo.
                  </p>
                </div>
                <div class="flex justify-end gap-2 pt-2">
                  <Button variant="outline" type="button" :disabled="submitting" @click="modalOpen = false">
                    Cancelar
                  </Button>
                  <Button class="bg-palette-navy text-white hover:bg-palette-royal" type="submit" :disabled="submitting">
                    Guardar
                  </Button>
                </div>
              </form>
            </section>
          </div>
        </div>
      </Transition>
    </Teleport>
  </section>
</template>
