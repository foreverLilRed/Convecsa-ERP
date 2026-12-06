<script setup lang="ts">
import { ArrowRightLeftIcon, FileTextIcon, PlusIcon, Trash2Icon, XIcon } from '@lucide/vue'
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { toast } from 'vue-sonner'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableEmpty,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  abrirDocumentoDestacamento,
  crearDestacamento,
  eliminarDestacamento,
  listarDestacamentos,
  listarPersonalObra,
  listarProyectos,
} from '@/services/construccion/construccionService'
import type { DestacamentoCc, PersonalObra, Proyecto } from '@/types/construccion'
import { fieldInputClass, fieldSelectClass } from './fieldClasses'

const inputClass = fieldInputClass
const selectClass = fieldSelectClass

const route = useRoute()
const proyectoId = computed(() => Number(route.params.id))
const loading = ref(true)
const acting = ref(false)
const personal = ref<PersonalObra[]>([])
const destacamentos = ref<DestacamentoCc[]>([])
const proyectos = ref<Proyecto[]>([])

const modalOpen = ref(false)
const formError = ref('')
const form = ref({
  contratoId: '',
  proyectoId: '',
  fechaDesde: '',
  fechaHasta: '',
  motivo: '',
  centroCosto: '',
  categoriaObrera: '',
  ciudadEmision: '',
})

const personalBase = computed(() => personal.value.filter((item) => !item.origenObra))
const personalDestacado = computed(() => personal.value.filter((item) => item.origenObra))
const destacamentosOrdenados = computed(() =>
  [...destacamentos.value].sort((a, b) => (a.fechaDesde < b.fechaDesde ? 1 : -1)),
)
const obrasDestino = computed(() =>
  proyectos.value.filter((item) => item.id !== proyectoId.value).sort((a, b) => a.nombre.localeCompare(b.nombre)),
)

function categoriaLabel(categoria: string | null): string {
  if (categoria === 'OPERARIO') return 'Operario'
  if (categoria === 'OFICIAL') return 'Oficial'
  if (categoria === 'PEON') return 'Peón'
  return '—'
}

function fechaCorta(valor: string | null): string {
  if (!valor) return '—'
  const [y, m, d] = valor.split('-')
  return d && m && y ? `${d}/${m}/${y}` : valor
}

function estadoBadge(estado: DestacamentoCc['estado']): string {
  if (estado === 'VIGENTE') return 'border-emerald-300 bg-emerald-50 text-emerald-800'
  if (estado === 'PROGRAMADO') return 'border-sky-300 bg-sky-50 text-sky-800'
  return 'border-slate-300 bg-slate-100 text-slate-600'
}

async function load() {
  loading.value = true
  try {
    const [listaPersonal, listaDestacamentos, listaProyectos] = await Promise.all([
      listarPersonalObra(proyectoId.value),
      listarDestacamentos(proyectoId.value),
      listarProyectos(true),
    ])
    personal.value = listaPersonal
    destacamentos.value = listaDestacamentos
    proyectos.value = listaProyectos
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'No se pudo cargar el personal de la obra.')
  } finally {
    loading.value = false
  }
}

function abrirModal() {
  formError.value = ''
  const hoy = new Date()
  const iso = (fecha: Date) => fecha.toISOString().slice(0, 10)
  const inicio = new Date(hoy.getFullYear(), hoy.getMonth(), 1)
  const fin = new Date(hoy.getFullYear(), hoy.getMonth() + 1, 0)
  form.value = {
    contratoId: '',
    proyectoId: '',
    fechaDesde: iso(inicio),
    fechaHasta: iso(fin),
    motivo: 'Destacamento a otra obra según cláusula de desplazamiento',
    centroCosto: '',
    categoriaObrera: '',
    ciudadEmision: '',
  }
  modalOpen.value = true
}

async function onGuardar() {
  formError.value = ''
  if (!form.value.contratoId) {
    formError.value = 'Seleccione el obrero.'
    return
  }
  if (!form.value.fechaDesde || !form.value.fechaHasta) {
    formError.value = 'Indique el rango del destacamento.'
    return
  }
  if (!form.value.proyectoId) {
    formError.value = 'Seleccione la obra destino del destacamento.'
    return
  }
  if (form.value.fechaHasta < form.value.fechaDesde) {
    formError.value = 'La fecha hasta no puede ser anterior al desde.'
    return
  }
  acting.value = true
  try {
    const destinoId = Number(form.value.proyectoId || proyectoId.value)
    const destino = obrasDestino.value.find((item) => item.id === destinoId)
    await crearDestacamento(destinoId, {
      contratoId: Number(form.value.contratoId),
      proyectoId: destinoId,
      fechaDesde: form.value.fechaDesde,
      fechaHasta: form.value.fechaHasta,
      motivo: form.value.motivo,
      centroCosto: form.value.centroCosto.trim() || null,
      categoriaObrera: (form.value.categoriaObrera || null) as DestacamentoCc['categoriaObrera'],
      ciudadEmision: form.value.ciudadEmision.trim() || null,
    })
    modalOpen.value = false
    await load()
    if (destinoId === proyectoId.value) {
      toast.success('Obrero destacado.')
    } else {
      toast.success(
        `Obrero destacado a ${destino ? `${destino.codigo} · ${destino.nombre}` : 'la obra destino'}. ` +
          'El anexo y el tareo de esos días se gestionan en esa obra.',
      )
    }
  } catch (err) {
    formError.value = err instanceof Error ? err.message : 'No se pudo destacar al obrero.'
  } finally {
    acting.value = false
  }
}

async function onVerAnexo(item: DestacamentoCc) {
  try {
    await abrirDocumentoDestacamento(proyectoId.value, item.id)
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'No se pudo abrir el anexo.')
  }
}

async function onEliminar(item: DestacamentoCc) {
  if (!window.confirm(`¿Anular el destacamento de ${item.personaApellidos}, ${item.personaNombres}?`)) {
    return
  }
  acting.value = true
  try {
    await eliminarDestacamento(proyectoId.value, item.id)
    await load()
    toast.success('Destacamento anulado.')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'No se pudo anular el destacamento.')
  } finally {
    acting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <section class="space-y-4">
    <div class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
      <div>
        <h2 class="text-xl font-bold text-palette-navy">Obreros de la obra</h2>
        <p class="mt-1 text-sm text-slate-500">
          Personal base y obreros destacados. El destacamento mueve el tareo de esos días a esta obra.
        </p>
      </div>
      <Button
        class="bg-palette-navy text-white hover:bg-palette-royal"
        type="button"
        :disabled="acting"
        @click="abrirModal"
      >
        <PlusIcon data-icon="inline-start" />
        Destacar obrero
      </Button>
    </div>

    <div v-if="loading" class="space-y-2">
      <Skeleton class="h-10 w-full" />
      <Skeleton v-for="row in 5" :key="row" class="h-12 w-full" />
    </div>

    <template v-else>
      <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-4">
        <h3 class="mb-3 text-sm font-semibold text-palette-navy">
          Obreros de la obra
          <span class="ml-1 font-normal text-slate-500">({{ personal.length }})</span>
        </h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Obrero</TableHead>
              <TableHead>Documento</TableHead>
              <TableHead>Categoría</TableHead>
              <TableHead>Origen</TableHead>
              <TableHead>Ingreso</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="item in personal" :key="`${item.personaId}-${item.origenObra ?? 'base'}`">
              <TableCell class="font-medium">{{ item.apellidos }}, {{ item.nombres }}</TableCell>
              <TableCell class="text-slate-500">{{ item.numeroDocumento }}</TableCell>
              <TableCell>{{ categoriaLabel(item.categoria) }}</TableCell>
              <TableCell>
                <Badge v-if="item.origenObra" class="border-sky-300 bg-sky-50 text-sky-800">
                  Destacado de {{ item.origenObra }}
                </Badge>
                <span v-else class="text-slate-500">Base</span>
              </TableCell>
              <TableCell class="text-slate-500">{{ fechaCorta(item.fechaIngreso) }}</TableCell>
            </TableRow>
            <TableEmpty v-if="!personal.length" :colspan="5">
              <span class="text-slate-500">Sin personal. Asigne el contrato RCC a esta obra o destaque un obrero.</span>
            </TableEmpty>
          </TableBody>
        </Table>
        <p v-if="personalDestacado.length" class="mt-2 text-xs text-slate-500">
          {{ personalDestacado.length }} obrero{{ personalDestacado.length === 1 ? '' : 's' }} destacado{{ personalDestacado.length === 1 ? '' : 's' }}
          a esta obra.
        </p>
      </div>

      <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-4">
        <h3 class="mb-3 text-sm font-semibold text-palette-navy">Destacamentos de esta obra</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Obrero</TableHead>
              <TableHead>Obra de origen</TableHead>
              <TableHead>Desde</TableHead>
              <TableHead>Hasta</TableHead>
              <TableHead>Motivo</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead class="text-right">Acciones</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="item in destacamentosOrdenados" :key="item.id">
              <TableCell>
                <span class="block font-medium">{{ item.personaApellidos }}, {{ item.personaNombres }}</span>
                <span class="block text-xs text-slate-500">{{ item.numeroDocumento }}</span>
              </TableCell>
              <TableCell class="text-slate-600">{{ item.proyectoOrigenNombre || '—' }}</TableCell>
              <TableCell class="whitespace-nowrap">{{ fechaCorta(item.fechaDesde) }}</TableCell>
              <TableCell class="whitespace-nowrap">{{ fechaCorta(item.fechaHasta) }}</TableCell>
              <TableCell class="max-w-64 truncate text-slate-600" :title="item.motivo">{{ item.motivo }}</TableCell>
              <TableCell>
                <Badge class="border" :class="estadoBadge(item.estado)">
                  {{ item.estado === 'VIGENTE' ? 'Vigente' : item.estado === 'PROGRAMADO' ? 'Programado' : 'Vencido' }}
                </Badge>
              </TableCell>
              <TableCell>
                <div class="flex justify-end gap-1">
                  <Button
                    variant="outline"
                    size="sm"
                    class="h-8 px-2"
                    type="button"
                    :disabled="acting"
                    @click="onVerAnexo(item)"
                  >
                    <FileTextIcon data-icon="inline-start" />
                    Anexo
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-8 text-rose-700"
                    type="button"
                    :disabled="acting"
                    aria-label="Anular destacamento"
                    @click="onEliminar(item)"
                  >
                    <Trash2Icon class="size-4" />
                  </Button>
                </div>
              </TableCell>
            </TableRow>
            <TableEmpty v-if="!destacamentos.length" :colspan="7">
              <span class="text-slate-500">Sin destacamentos registrados en esta obra.</span>
            </TableEmpty>
          </TableBody>
        </Table>
      </div>
    </template>

    <Teleport to="body">
      <div
        v-if="modalOpen"
        class="fixed inset-0 z-[80] flex items-start justify-center overflow-y-auto bg-palette-navy/50 p-4 backdrop-blur-[1px]"
        role="dialog"
        aria-modal="true"
        aria-labelledby="destacamento-title"
      >
        <div class="mt-10 w-full max-w-2xl rounded-2xl border border-slate-200 bg-white shadow-2xl">
          <header class="flex items-start justify-between gap-4 border-b border-slate-200 px-5 py-4">
            <div>
              <p class="text-[10px] font-semibold uppercase tracking-widest text-palette-royal">
                <ArrowRightLeftIcon class="mr-1 inline size-3" />
                Destacamento
              </p>
              <h3 id="destacamento-title" class="text-lg font-semibold text-palette-navy">Destacar obrero</h3>
              <p class="mt-1 text-sm text-slate-500">
                El contrato conserva su obra base. Solo se mueve el tareo del rango indicado.
              </p>
            </div>
            <Button variant="ghost" size="icon" type="button" aria-label="Cerrar" @click="modalOpen = false">
              <XIcon />
            </Button>
          </header>

          <form class="grid gap-3 px-5 py-4 sm:grid-cols-2" @submit.prevent="onGuardar">
            <div class="sm:col-span-2">
              <label class="text-sm font-medium text-slate-700" for="destacamento-persona">Obrero</label>
              <select id="destacamento-persona" v-model="form.contratoId" :class="selectClass" class="mt-1">
                <option value="">Seleccione</option>
                <option
                  v-for="item in personalBase"
                  :key="item.contratoId"
                  :value="String(item.contratoId)"
                >
                  {{ item.apellidos }}, {{ item.nombres }} · {{ item.numeroDocumento }}
                </option>
              </select>
              <p class="mt-1 text-xs text-slate-500">
                Se listan los obreros con contrato RCC activo en esta obra. Indique la obra destino: el obrero conserva
                su contrato base y solo se mueve el tareo del rango.
              </p>
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-obra">Obra destino</label>
              <select id="destacamento-obra" v-model="form.proyectoId" :class="selectClass" class="mt-1">
                <option value="">Seleccione la obra destino</option>
                <option v-for="item in obrasDestino" :key="item.id" :value="String(item.id)">
                  {{ item.codigo }} · {{ item.nombre }}
                </option>
              </select>
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-categoria">Categoría en destino</label>
              <select id="destacamento-categoria" v-model="form.categoriaObrera" :class="selectClass" class="mt-1">
                <option value="">Mantener la del contrato</option>
                <option value="OPERARIO">Operario</option>
                <option value="OFICIAL">Oficial</option>
                <option value="PEON">Peón</option>
              </select>
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-desde">Desde</label>
              <Input id="destacamento-desde" v-model="form.fechaDesde" :class="inputClass" class="mt-1" type="date" />
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-hasta">Hasta</label>
              <Input id="destacamento-hasta" v-model="form.fechaHasta" :class="inputClass" class="mt-1" type="date" />
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-centro">Centro de costo</label>
              <Input id="destacamento-centro" v-model="form.centroCosto" :class="inputClass" class="mt-1" maxlength="40" />
            </div>
            <div>
              <label class="text-sm font-medium text-slate-700" for="destacamento-ciudad">Ciudad de emisión</label>
              <Input id="destacamento-ciudad" v-model="form.ciudadEmision" :class="inputClass" class="mt-1" maxlength="80" />
            </div>
            <div class="sm:col-span-2">
              <label class="text-sm font-medium text-slate-700" for="destacamento-motivo">Motivo</label>
              <Input id="destacamento-motivo" v-model="form.motivo" :class="inputClass" class="mt-1" maxlength="500" />
            </div>

            <p v-if="formError" class="sm:col-span-2 rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-900" role="alert">
              {{ formError }}
            </p>

            <footer class="sm:col-span-2 flex justify-end gap-2 border-t border-slate-200 pt-3">
              <Button variant="outline" type="button" @click="modalOpen = false">Cancelar</Button>
              <Button
                class="bg-palette-navy text-white hover:bg-palette-royal"
                type="submit"
                :disabled="acting"
              >
                {{ acting ? 'Destacando…' : 'Destacar' }}
              </Button>
            </footer>
          </form>
        </div>
      </div>
    </Teleport>
  </section>
</template>
