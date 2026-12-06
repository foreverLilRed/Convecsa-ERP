<script setup lang="ts">
import { ArrowLeftIcon, FileTextIcon } from '@lucide/vue'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from 'vue-sonner'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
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
import { obtenerFicha360 } from '@/services/persona/personaService'
import { calcularIndicadores, SECCIONES_INDICADOR, type IndicadorSeccion } from '@/services/persona/indicadoresPersona'
import type { PersonaFicha360 } from '@/types/persona'

const props = defineProps<{ id: string }>()

const router = useRouter()
const loading = ref(true)
const ficha = ref<PersonaFicha360 | null>(null)

const money = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' })

const personaId = computed(() => Number(props.id))

const nombreCompleto = computed(() => {
  const persona = ficha.value?.persona
  if (!persona) return 'Trabajador'
  return `${persona.apellidos}, ${persona.nombres}`
})

const indicadores = computed(() => {
  const persona = ficha.value?.persona
  if (!persona) return []
  // Los indicadores se calculan sobre PersonaResumenDTO; se normalizan los nulos.
  return calcularIndicadores({
    id: persona.id ?? 0,
    apellidos: persona.apellidos,
    nombres: persona.nombres,
    tipoDocumento: persona.tipoDocumento,
    numeroDocumento: persona.numeroDocumento,
    fechaNacimiento: persona.fechaNacimiento,
    fechaEmisionDni: persona.fechaEmisionDni,
    fechaCaducidadDni: persona.fechaCaducidadDni,
    celulares: persona.celulares ?? [],
    correo: persona.correo ?? '',
    activo: persona.activo,
    gradoInstruccion: persona.gradoInstruccion ?? ('NO_ESPECIFICA' as never),
    direccion: persona.direccion ?? '',
    departamento: persona.departamento ?? '',
    provincia: persona.provincia ?? '',
    distrito: persona.distrito ?? '',
    cuentasBancarias: persona.cuentasBancarias ?? [],
    experienciasLaborales: persona.experienciasLaborales ?? [],
    fechaVigenciaEmo: persona.fechaVigenciaEmo,
    aptitudMedica: persona.aptitudMedica,
    documentosChecklist: persona.documentosChecklist ?? [],
    createdAt: persona.createdAt ?? '',
  })
})

const contratosVigentes = computed(
  () => ficha.value?.contratos.filter((contrato) => contrato.activo).length ?? 0,
)

function fecha(valor: string | null | undefined): string {
  if (!valor) return '—'
  const [anio, mes, dia] = valor.split('-')
  return dia && mes && anio ? `${dia}/${mes}/${anio}` : valor
}

function mesLargo(mes: number): string {
  const nombres = [
    'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
    'Julio', 'Agosto', 'Setiembre', 'Octubre', 'Noviembre', 'Diciembre',
  ]
  return nombres[mes - 1] ?? String(mes)
}

function indicadorClase(estado: IndicadorSeccion): string {
  if (estado === 'COMPLETO') return 'border-emerald-300 bg-emerald-50 text-emerald-800'
  if (estado === 'INCOMPLETO') return 'border-amber-300 bg-amber-50 text-amber-900'
  return 'border-slate-200 bg-slate-50 text-slate-500'
}

function indicadorLabel(estado: IndicadorSeccion): string {
  if (estado === 'COMPLETO') return 'Completo'
  if (estado === 'INCOMPLETO') return 'Incompleto'
  return 'Vacío'
}

function estadoVacacion(estado: string | null): string {
  if (estado === 'APROBADA') return 'Aprobada'
  if (estado === 'RECHAZADA') return 'Rechazada'
  return 'Pendiente'
}

function badgeVacacion(estado: string | null): string {
  if (estado === 'APROBADA') return 'border-emerald-300 bg-emerald-50 text-emerald-800'
  if (estado === 'RECHAZADA') return 'border-rose-300 bg-rose-50 text-rose-800'
  return 'border-amber-300 bg-amber-50 text-amber-900'
}

async function load() {
  loading.value = true
  try {
    ficha.value = await obtenerFicha360(personaId.value)
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'No se pudo cargar la ficha del trabajador.')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <section class="space-y-4">
    <div class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
      <div class="min-w-0">
        <Button variant="ghost" class="-ml-2 h-8 gap-1.5 px-2 text-sm text-slate-500" type="button" @click="router.push({ name: 'gh-personal' })">
          <ArrowLeftIcon class="size-4" />
          Personal
        </Button>
        <h2 class="mt-1 text-2xl font-bold tracking-tight text-palette-navy sm:text-3xl">
          <template v-if="loading">Ficha del trabajador</template>
          <template v-else>{{ nombreCompleto }}</template>
        </h2>
        <p v-if="!loading && ficha" class="mt-1 text-sm text-slate-500">
          DNI {{ ficha.persona.numeroDocumento }}
          <span v-if="ficha.persona.pension"> · {{ ficha.persona.pension }}</span>
          <span v-if="ficha.persona.cuspp"> · CUSPP {{ ficha.persona.cuspp }}</span>
        </p>
      </div>
    </div>

    <div v-if="loading" class="space-y-3">
      <Skeleton class="h-20 w-full" />
      <div class="grid gap-3 lg:grid-cols-2">
        <Skeleton class="h-56 w-full" />
        <Skeleton class="h-56 w-full" />
      </div>
    </div>

    <template v-else-if="ficha">
      <!-- Indicadores de cumplimiento -->
      <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-4">
        <h3 class="text-sm font-semibold text-palette-navy">Cumplimiento de la ficha</h3>
        <div class="mt-3 flex flex-wrap gap-2">
          <div
            v-for="(seccion, idx) in SECCIONES_INDICADOR"
            :key="seccion.key"
            class="flex items-center gap-2 rounded-md border px-3 py-1.5"
            :class="indicadorClase(indicadores[idx] ?? 'VACIO')"
          >
            <span class="text-xs font-semibold">{{ seccion.label }}</span>
            <span class="text-[11px] font-medium opacity-80">{{ indicadorLabel(indicadores[idx] ?? 'VACIO') }}</span>
          </div>
        </div>
      </div>

      <div class="grid gap-4 lg:grid-cols-2">
        <!-- Identidad y datos laborales -->
        <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-5">
          <h3 class="text-base font-semibold text-palette-navy">Datos del trabajador</h3>
          <dl class="mt-3 grid grid-cols-1 gap-x-6 gap-y-2 text-sm sm:grid-cols-2">
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Documento</dt>
              <dd class="font-medium text-slate-800">{{ ficha.persona.numeroDocumento }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Correo</dt>
              <dd class="min-w-0 truncate font-medium text-slate-800">{{ ficha.persona.correo || '—' }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Celular</dt>
              <dd class="font-medium text-slate-800">{{ ficha.persona.celulares?.[0]?.numero || '—' }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Nacimiento</dt>
              <dd class="font-medium text-slate-800">{{ fecha(ficha.persona.fechaNacimiento) }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Régimen pensional</dt>
              <dd class="font-medium text-slate-800">{{ ficha.persona.pension || '—' }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">CUSPP</dt>
              <dd class="font-medium text-slate-800">{{ ficha.persona.cuspp || '—' }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Tipo de comisión</dt>
              <dd class="font-medium text-slate-800">{{ ficha.tipoComisionAfp || '—' }}</dd>
            </div>
            <div class="flex justify-between gap-2">
              <dt class="text-slate-500">Estado</dt>
              <dd>
                <Badge :class="ficha.persona.activo ? 'border-emerald-300 bg-emerald-50 text-emerald-800' : 'border-slate-200 bg-slate-50 text-slate-600'">
                  {{ ficha.persona.activo ? 'Activo' : 'Inactivo' }}
                </Badge>
              </dd>
            </div>
          </dl>
        </div>

        <!-- Asistencia del mes y documentos -->
        <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-5">
          <h3 class="text-base font-semibold text-palette-navy">
            Asistencia de {{ mesLargo(ficha.asistenciaMes.mes) }} {{ ficha.asistenciaMes.anio }}
          </h3>
          <dl class="mt-3 grid grid-cols-2 gap-3 text-sm">
            <div class="rounded-md border border-slate-200 bg-slate-50 px-3 py-2">
              <dt class="text-xs text-slate-500">Días computables</dt>
              <dd class="text-lg font-bold text-palette-navy">{{ ficha.asistenciaMes.diasComputables }}</dd>
            </div>
            <div class="rounded-md border border-slate-200 bg-slate-50 px-3 py-2">
              <dt class="text-xs text-slate-500">Faltas</dt>
              <dd class="text-lg font-bold" :class="ficha.asistenciaMes.faltas > 0 ? 'text-rose-700' : 'text-palette-navy'">
                {{ ficha.asistenciaMes.faltas }}
              </dd>
            </div>
            <div class="rounded-md border border-slate-200 bg-slate-50 px-3 py-2">
              <dt class="text-xs text-slate-500">Tardanzas</dt>
              <dd class="text-lg font-bold" :class="ficha.asistenciaMes.tardanzas > 0 ? 'text-amber-700' : 'text-palette-navy'">
                {{ ficha.asistenciaMes.tardanzas }}
              </dd>
            </div>
            <div class="rounded-md border border-slate-200 bg-slate-50 px-3 py-2">
              <dt class="text-xs text-slate-500">Descanso médico</dt>
              <dd class="text-lg font-bold text-palette-navy">{{ ficha.asistenciaMes.diasDescansoMedico }}</dd>
            </div>
          </dl>

          <div class="mt-4 border-t border-slate-100 pt-3">
            <h4 class="text-sm font-semibold text-palette-navy">Documentación</h4>
            <dl class="mt-2 grid grid-cols-1 gap-x-6 gap-y-1.5 text-sm">
              <div class="flex justify-between gap-2">
                <dt class="text-slate-500">EMO vigente hasta</dt>
                <dd class="font-medium" :class="ficha.documentos.emoVencido ? 'text-rose-700' : 'text-slate-800'">
                  {{ fecha(ficha.documentos.fechaVigenciaEmo) }}
                  <span v-if="ficha.documentos.emoVencido" class="ml-1 text-xs font-semibold">(vencido)</span>
                </dd>
              </div>
              <div class="flex justify-between gap-2">
                <dt class="text-slate-500">Aptitud médica</dt>
                <dd class="font-medium text-slate-800">{{ ficha.documentos.aptitudMedica || '—' }}</dd>
              </div>
              <div class="flex justify-between gap-2">
                <dt class="text-slate-500">Documentos conformes</dt>
                <dd class="font-medium text-slate-800">
                  {{ ficha.documentos.documentosConformes }} de {{ ficha.documentos.documentosTotal }}
                </dd>
              </div>
              <div class="flex justify-between gap-2">
                <dt class="text-slate-500">Cuentas bancarias</dt>
                <dd class="font-medium text-slate-800">{{ ficha.documentos.cuentasBancarias }}</dd>
              </div>
            </dl>
          </div>
        </div>
      </div>

      <!-- Contratos -->
      <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-5">
        <div class="flex items-center justify-between gap-2">
          <h3 class="text-base font-semibold text-palette-navy">
            Contratos
            <span class="ml-1 font-normal text-slate-500">({{ contratosVigentes }} vigentes de {{ ficha.contratos.length }})</span>
          </h3>
          <Button
            variant="outline"
            class="h-8 gap-1.5 text-xs"
            type="button"
            @click="router.push({ name: 'gh-contratos' })"
          >
            <FileTextIcon class="size-3.5" />
            Ver contratos
          </Button>
        </div>
        <div class="mt-3 overflow-hidden rounded-lg border border-slate-200">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Contrato</TableHead>
                <TableHead>Régimen</TableHead>
                <TableHead>Vigencia</TableHead>
                <TableHead class="text-right">Sueldo</TableHead>
                <TableHead>Obra</TableHead>
                <TableHead>Estado</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <TableRow v-for="contrato in ficha.contratos" :key="contrato.id">
                <TableCell class="font-medium text-slate-800">
                  {{ contrato.titulo || contrato.tipoContrato || '—' }}
                </TableCell>
                <TableCell class="text-slate-600">{{ contrato.regimen || '—' }}</TableCell>
                <TableCell class="whitespace-nowrap text-slate-600">
                  {{ fecha(contrato.fechaInicio) }} — {{ contrato.fechaFin ? fecha(contrato.fechaFin) : 'indefinido' }}
                </TableCell>
                <TableCell class="text-right font-medium text-slate-800">
                  {{ contrato.sueldo == null ? '—' : money.format(contrato.sueldo) }}
                </TableCell>
                <TableCell class="text-slate-600">{{ contrato.obra || '—' }}</TableCell>
                <TableCell>
                  <Badge :class="contrato.activo ? 'border-emerald-300 bg-emerald-50 text-emerald-800' : 'border-slate-200 bg-slate-50 text-slate-600'">
                    {{ contrato.activo ? 'Activo' : 'Cerrado' }}
                  </Badge>
                </TableCell>
              </TableRow>
              <TableEmpty v-if="!ficha.contratos.length" :colspan="6">
                <span class="text-slate-500">Sin contratos registrados.</span>
              </TableEmpty>
            </TableBody>
          </Table>
        </div>
      </div>

      <div class="grid gap-4 lg:grid-cols-2">
        <!-- Últimas boletas -->
        <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-5">
          <h3 class="text-base font-semibold text-palette-navy">Últimas boletas</h3>
          <div class="mt-3 overflow-hidden rounded-lg border border-slate-200">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Periodo</TableHead>
                  <TableHead class="text-right">Haberes</TableHead>
                  <TableHead class="text-right">Descuentos</TableHead>
                  <TableHead class="text-right">Neto</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                <TableRow v-for="boleta in ficha.boletas" :key="boleta.id">
                  <TableCell class="whitespace-nowrap font-medium text-slate-800">
                    {{ mesLargo(boleta.mes) }} {{ boleta.anio }}
                    <span v-if="boleta.afp" class="block text-xs font-normal text-slate-500">{{ boleta.afp }}</span>
                  </TableCell>
                  <TableCell class="text-right text-slate-700">{{ money.format(boleta.totalHaberes) }}</TableCell>
                  <TableCell class="text-right text-slate-700">{{ money.format(boleta.totalDescuentos) }}</TableCell>
                  <TableCell class="text-right font-semibold text-palette-navy">{{ money.format(boleta.neto) }}</TableCell>
                </TableRow>
                <TableEmpty v-if="!ficha.boletas.length" :colspan="4">
                  <span class="text-slate-500">Sin boletas generadas.</span>
                </TableEmpty>
              </TableBody>
            </Table>
          </div>
        </div>

        <!-- Vacaciones -->
        <div class="rounded-lg border border-palette-cyan/70 bg-white px-4 py-5">
          <h3 class="text-base font-semibold text-palette-navy">Vacaciones</h3>
          <p class="mt-1 text-sm text-slate-500">
            {{ ficha.vacaciones.diasAprobados }} días aprobados
            · {{ ficha.vacaciones.diasSolicitados }} pendientes
          </p>
          <div class="mt-3 overflow-hidden rounded-lg border border-slate-200">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Periodo</TableHead>
                  <TableHead>Fechas</TableHead>
                  <TableHead class="text-center">Días</TableHead>
                  <TableHead>Estado</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                <TableRow v-for="solicitud in ficha.vacaciones.solicitudes" :key="solicitud.id">
                  <TableCell class="whitespace-nowrap text-slate-600">
                    {{ fecha(solicitud.periodoInicio) }} — {{ fecha(solicitud.periodoFin) }}
                  </TableCell>
                  <TableCell class="whitespace-nowrap text-slate-600">
                    {{ fecha(solicitud.fechaInicio) }} — {{ fecha(solicitud.fechaFin) }}
                  </TableCell>
                  <TableCell class="text-center font-medium text-slate-800">{{ solicitud.diasSolicitados }}</TableCell>
                  <TableCell>
                    <Badge class="border" :class="badgeVacacion(solicitud.estado)">
                      {{ estadoVacacion(solicitud.estado) }}
                    </Badge>
                  </TableCell>
                </TableRow>
                <TableEmpty v-if="!ficha.vacaciones.solicitudes.length" :colspan="4">
                  <span class="text-slate-500">Sin solicitudes de vacaciones.</span>
                </TableEmpty>
              </TableBody>
            </Table>
          </div>
        </div>
      </div>
    </template>
  </section>
</template>
