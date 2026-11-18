<script setup lang="ts">
import { CheckIcon, XIcon } from '@lucide/vue'
import { computed, onUnmounted, reactive, ref, watch } from 'vue'
import { toast } from 'vue-sonner'

import UbigeoCombobox from '@/components/gestion-humana/UbigeoCombobox.vue'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Textarea } from '@/components/ui/textarea'
import {
  DEPARTAMENTOS_PERU,
  findDepartamento,
  findProvincia,
} from '@/data/ubigeo-peru'
import { actualizarPersona, actualizarPersonaInvitado, crearPersona } from '@/services/persona/personaService'
import {
  APTITUDES_MEDICAS,
  BANCOS,
  cicloEstadoChecklist,
  createEmptyPersonaForm,
  DOCUMENTO_NUMERO_REGLAS,
  DOCUMENTOS_CHECKLIST,
  documentosDisponibles,
  estadoChecklistLabel,
  ESTADOS_CHECKLIST_VALIDOS,
  GENEROS,
  GRADOS_INSTRUCCION,
  maxLengthNumeroDocumento,
  mensajeNumeroDocumentoInvalido,
  PARENTESCOS_EMERGENCIA,
  sanitizarNumeroDocumento,
  TIPOS_DOCUMENTO,
  TIPOS_IMAGEN,
  toPersonaForm,
  toPersonaRequest,
  vigenciaEmoLabel,
  type PersonaDTO,
  type PersonaForm,
  type TipoDocumentoChecklist,
} from '@/types/persona'

type SeccionPersona = 'identidad' | 'experiencia' | 'banco' | 'salud' | 'documentos'

const SECCIONES: { value: SeccionPersona; label: string }[] = [
  { value: 'identidad', label: 'Identidad' },
  { value: 'experiencia', label: 'Experiencia laboral' },
  { value: 'banco', label: 'Banco y pensiones' },
  { value: 'salud', label: 'Salud y SOMA' },
  { value: 'documentos', label: 'Checklist de documentos' },
]

const props = withDefaults(defineProps<{
  open: boolean
  persona?: PersonaDTO | null
  guestToken?: string
  presentation?: 'modal' | 'page'
}>(), {
  presentation: 'modal',
})

const emit = defineEmits<{
  close: []
  saved: []
}>()

const form = reactive<PersonaForm>(createEmptyPersonaForm())
const error = ref('')
const submitting = ref(false)
const fotoInput = ref<HTMLInputElement | null>(null)
const seccionActiva = ref<SeccionPersona>('identidad')
const isGuest = computed(() => Boolean(props.guestToken))
const isPage = computed(() => props.presentation === 'page')
const isEdit = computed(() => Boolean(props.persona?.id) || isGuest.value)
const tituloModal = computed(() => {
  if (isGuest.value) {
    return 'Completar ficha'
  }
  return isEdit.value ? 'Editar persona' : 'Registrar persona'
})
const vigenciaEmo = computed(() => vigenciaEmoLabel(form.fechaVigenciaEmo))
const checklistDisponibles = computed(() => documentosDisponibles(form.documentosChecklist))
const reglaDocumento = computed(() => DOCUMENTO_NUMERO_REGLAS[form.tipoDocumento])
const maxDocumento = computed(() => maxLengthNumeroDocumento(form.tipoDocumento))

const provinciasDisponibles = computed(() => {
  return findDepartamento(form.departamento)?.provincias.map((provincia) => provincia.nombre) ?? []
})

const distritosDisponibles = computed(() => {
  return findProvincia(form.departamento, form.provincia)?.distritos ?? []
})

const provinciaHabilitada = computed(() => form.departamento.trim().length > 0)
const distritoHabilitado = computed(() => form.provincia.trim().length > 0)

function onDepartamentoInput() {
  form.provincia = ''
  form.distrito = ''
}

function onProvinciaInput() {
  form.distrito = ''
}

const inputClass =
  'mt-1.5 block h-10 w-full rounded-lg border border-slate-200 bg-white px-3 py-0 text-sm leading-normal text-slate-900 placeholder-slate-400 focus:border-sky-600 focus:outline-none focus:ring-2 focus:ring-sky-500/20 disabled:bg-slate-100 disabled:text-slate-500'

function revokeFotoUrl() {
  if (form.fotoUrl?.startsWith('blob:')) {
    URL.revokeObjectURL(form.fotoUrl)
  }
}

function fillForm(source: PersonaForm) {
  revokeFotoUrl()
  Object.assign(form, source)
  error.value = ''
  submitting.value = false
  seccionActiva.value = 'identidad'
  if (fotoInput.value) {
    fotoInput.value.value = ''
  }
}

function resetForm() {
  fillForm(createEmptyPersonaForm())
}

let bodyScrollLocked = false

function lockBodyScroll() {
  const scrollbarWidth = window.innerWidth - document.documentElement.clientWidth
  document.body.style.overflow = 'hidden'
  document.body.style.paddingRight = scrollbarWidth > 0 ? `${scrollbarWidth}px` : ''
  bodyScrollLocked = true
}

function unlockBodyScroll() {
  if (!bodyScrollLocked) {
    return
  }
  document.body.style.overflow = ''
  document.body.style.paddingRight = ''
  bodyScrollLocked = false
}

function onDocumentKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && props.open && !submitting.value && !isGuest.value) {
    emit('close')
  }
}

watch(
  () => form.tipoDocumento,
  () => {
    form.numeroDocumento = sanitizarNumeroDocumento(form.tipoDocumento, form.numeroDocumento)
  },
)

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      if (props.persona) {
        fillForm(toPersonaForm(props.persona))
      } else {
        resetForm()
      }
      if (!isPage.value) {
        lockBodyScroll()
        document.addEventListener('keydown', onDocumentKeydown)
      }
    } else {
      document.removeEventListener('keydown', onDocumentKeydown)
    }
  },
  { immediate: true },
)

onUnmounted(() => {
  document.removeEventListener('keydown', onDocumentKeydown)
  revokeFotoUrl()
  unlockBodyScroll()
})

function onFotoChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }

  if (!TIPOS_IMAGEN.includes(file.type as (typeof TIPOS_IMAGEN)[number])) {
    error.value = 'Solo se admiten imágenes (JPG, PNG, WEBP o GIF).'
    input.value = ''
    return
  }

  revokeFotoUrl()
  form.fotoUrl = URL.createObjectURL(file)
  error.value = ''
}

function clearFoto() {
  revokeFotoUrl()
  form.fotoUrl = null
  if (fotoInput.value) {
    fotoInput.value.value = ''
  }
}

function removeCelular(index: number) {
  if (form.celulares.length === 1) {
    return
  }
  form.celulares.splice(index, 1)
}

function addCuenta() {
  form.cuentasBancarias.push({
    banco: '',
    numeroCuenta: '',
    cci: '',
    principal: form.cuentasBancarias.length === 0,
  })
}

function removeCuenta(index: number) {
  const cuenta = form.cuentasBancarias[index]
  if (!cuenta) {
    return
  }
  const wasPrincipal = cuenta.principal
  form.cuentasBancarias.splice(index, 1)
  if (wasPrincipal && form.cuentasBancarias[0]) {
    form.cuentasBancarias[0].principal = true
  }
}

function setCuentaPrincipal(index: number) {
  form.cuentasBancarias.forEach((cuenta, cuentaIndex) => {
    cuenta.principal = cuentaIndex === index
  })
}

function addExperiencia() {
  form.experienciasLaborales.push({
    organizacion: '',
    cargo: '',
    fechaInicioLaboral: '',
    fechaFin: '',
  })
}

function removeExperiencia(index: number) {
  form.experienciasLaborales.splice(index, 1)
}

function cicloDocumento(index: number) {
  const item = form.documentosChecklist[index]
  if (!item) {
    return
  }
  item.estado = cicloEstadoChecklist(item.tipo, item.estado)
}

function marcarTodosConformes() {
  form.documentosChecklist.forEach((item) => {
    item.estado = 'CONFORME'
  })
}

function agregarDocumento(tipo: TipoDocumentoChecklist) {
  if (form.documentosChecklist.some((item) => item.tipo === tipo)) {
    return
  }
  const catalogo = DOCUMENTOS_CHECKLIST.find((documento) => documento.tipo === tipo)
  if (!catalogo) {
    return
  }
  form.documentosChecklist.push({
    tipo: catalogo.tipo,
    criticidad: catalogo.criticidad,
    estado: 'PENDIENTE',
  })
}

function quitarDocumento(tipo: TipoDocumentoChecklist) {
  const index = form.documentosChecklist.findIndex((item) => item.tipo === tipo)
  if (index >= 0) {
    form.documentosChecklist.splice(index, 1)
  }
}

function onChecklistDragStart(event: DragEvent, tipo: TipoDocumentoChecklist) {
  if (!event.dataTransfer) {
    return
  }
  event.dataTransfer.setData('text/plain', tipo)
  event.dataTransfer.effectAllowed = 'move'
}

function onChecklistDragOver(event: DragEvent) {
  event.preventDefault()
  if (event.dataTransfer) {
    event.dataTransfer.dropEffect = 'move'
  }
}

function tipoDesdeDrag(event: DragEvent): TipoDocumentoChecklist | null {
  const tipo = event.dataTransfer?.getData('text/plain')
  if (!tipo || !DOCUMENTOS_CHECKLIST.some((documento) => documento.tipo === tipo)) {
    return null
  }
  return tipo as TipoDocumentoChecklist
}

function onDropEnAgregados(event: DragEvent) {
  event.preventDefault()
  const tipo = tipoDesdeDrag(event)
  if (tipo) {
    agregarDocumento(tipo)
  }
}

function onDropEnDisponibles(event: DragEvent) {
  event.preventDefault()
  const tipo = tipoDesdeDrag(event)
  if (tipo) {
    quitarDocumento(tipo)
  }
}

function documentoLabel(tipo: string): string {
  return DOCUMENTOS_CHECKLIST.find((documento) => documento.tipo === tipo)?.label ?? tipo
}

function estadoBadgeClass(estado: string): string {
  if (estado === 'CONFORME') {
    return 'bg-emerald-50 text-emerald-700 ring-emerald-200'
  }
  if (estado === 'OBSERVADO') {
    return 'bg-amber-50 text-amber-800 ring-amber-200'
  }
  if (estado === 'NO_APLICA') {
    return 'bg-slate-100 text-slate-600 ring-slate-200'
  }
  return 'bg-sky-50 text-sky-800 ring-sky-200'
}

function onlyDigits(value: string): string {
  return value.replace(/\D/g, '')
}

function isAllowedDigitKey(event: KeyboardEvent): boolean {
  if (event.ctrlKey || event.metaKey || event.altKey) {
    return true
  }
  if (event.key.length !== 1) {
    return true
  }
  return /\d/.test(event.key)
}

function onDigitKeydown(event: KeyboardEvent) {
  if (!isAllowedDigitKey(event)) {
    event.preventDefault()
  }
}

function onDigitBeforeInput(event: InputEvent) {
  if (event.data && /\D/.test(event.data)) {
    event.preventDefault()
  }
}

function applyDigits(target: HTMLInputElement, value: string, max?: number): string {
  let digits = onlyDigits(value)
  if (max !== undefined) {
    digits = digits.slice(0, max)
  }
  target.value = digits
  return digits
}

function applyNumeroDocumento(target: HTMLInputElement, value: string): string {
  const sanitizado = sanitizarNumeroDocumento(form.tipoDocumento, value)
  target.value = sanitizado
  form.numeroDocumento = sanitizado
  return sanitizado
}

function onNumeroDocumentoBeforeInput(event: InputEvent) {
  if (!event.data) {
    return
  }
  const permitido = reglaDocumento.value.digitsOnly ? /^\d+$/ : /^[A-Za-z0-9]+$/
  if (!permitido.test(event.data)) {
    event.preventDefault()
  }
}

function onNumeroDocumentoInput(event: Event) {
  applyNumeroDocumento(event.target as HTMLInputElement, (event.target as HTMLInputElement).value)
}

function onNumeroDocumentoPaste(event: ClipboardEvent) {
  event.preventDefault()
  const target = event.target as HTMLInputElement
  const pasted = event.clipboardData?.getData('text') ?? ''
  applyNumeroDocumento(target, `${target.value}${pasted}`)
}

function onNumeroCuentaInput(index: number, event: Event) {
  const cuenta = form.cuentasBancarias[index]
  if (!cuenta) {
    return
  }
  const target = event.target as HTMLInputElement
  cuenta.numeroCuenta = applyDigits(target, target.value)
}

function onCciInput(index: number, event: Event) {
  const cuenta = form.cuentasBancarias[index]
  if (!cuenta) {
    return
  }
  const target = event.target as HTMLInputElement
  cuenta.cci = applyDigits(target, target.value, 20)
}

function onNumeroCuentaPaste(index: number, event: ClipboardEvent) {
  const cuenta = form.cuentasBancarias[index]
  if (!cuenta) {
    return
  }
  event.preventDefault()
  const target = event.target as HTMLInputElement
  const pasted = event.clipboardData?.getData('text') ?? ''
  cuenta.numeroCuenta = applyDigits(target, `${target.value}${pasted}`)
}

function onCciPaste(index: number, event: ClipboardEvent) {
  const cuenta = form.cuentasBancarias[index]
  if (!cuenta) {
    return
  }
  event.preventDefault()
  const target = event.target as HTMLInputElement
  const pasted = event.clipboardData?.getData('text') ?? ''
  cuenta.cci = applyDigits(target, `${target.value}${pasted}`, 20)
}

function validarSeccion(seccion: SeccionPersona): string | null {
  if (seccion === 'identidad') {
    if (!form.apellidos.trim()) return 'Ingrese los apellidos.'
    if (!form.nombres.trim()) return 'Ingrese los nombres.'
    const documentoInvalido = mensajeNumeroDocumentoInvalido(form.tipoDocumento, form.numeroDocumento)
    if (documentoInvalido) return documentoInvalido
    if (!form.fechaNacimiento) return 'Ingrese la fecha de nacimiento.'
    if (form.tipoDocumento === 'DNI' && !form.fechaEmisionDni) {
      return 'Ingrese la fecha de emisión del DNI.'
    }
    if (form.tipoDocumento === 'DNI' && !form.fechaCaducidadDni) {
      return 'Ingrese la fecha de caducidad del DNI.'
    }
    if (!form.celulares.some((celular) => celular.trim())) {
      return 'Ingrese al menos un celular.'
    }
    if (!form.correo.trim()) return 'Ingrese el correo electrónico.'
    if (!form.genero) return 'Seleccione el género.'
    if (!form.contactoEmergenciaNombre.trim()) {
      return 'Ingrese el nombre del contacto de emergencia.'
    }
    if (!form.contactoEmergenciaTelefono.trim()) {
      return 'Ingrese el teléfono del contacto de emergencia.'
    }
    if (!form.gradoInstruccion) return 'Seleccione el grado de instrucción.'
    if (!form.direccion.trim()) return 'Ingrese la dirección completa.'
    if (!form.departamento.trim()) return 'Ingrese el departamento.'
    if (!form.provincia.trim()) return 'Ingrese la provincia.'
    if (!form.distrito.trim()) return 'Ingrese el distrito.'
    return null
  }

  if (seccion === 'experiencia') {
    for (const [index, experiencia] of form.experienciasLaborales.entries()) {
      if (!experiencia.organizacion.trim() || !experiencia.cargo.trim() || !experiencia.fechaInicioLaboral) {
        return `Complete organización, cargo e inicio laboral en la fila ${index + 1}.`
      }
      if (experiencia.fechaFin && experiencia.fechaFin < experiencia.fechaInicioLaboral) {
        return `La fecha de fin de la fila ${index + 1} no puede ser menor que la de inicio.`
      }
    }
    return null
  }

  if (seccion === 'banco') {
    for (const [index, cuenta] of form.cuentasBancarias.entries()) {
      if (!cuenta.banco || !cuenta.numeroCuenta.trim()) {
        return `Complete banco y número de cuenta en la fila ${index + 1}.`
      }
      if (!/^\d+$/.test(cuenta.numeroCuenta)) {
        return `El número de cuenta de la fila ${index + 1} solo admite números.`
      }
      if (cuenta.cci.length !== 20) {
        return `El CCI de la fila ${index + 1} debe tener exactamente 20 dígitos.`
      }
    }
    if (
      form.cuentasBancarias.length > 0 &&
      form.cuentasBancarias.filter((cuenta) => cuenta.principal).length !== 1
    ) {
      return 'Marque una sola cuenta como principal.'
    }
    return null
  }

  if (seccion === 'salud') {
    if (!form.fechaVigenciaEmo) return 'Ingrese la fecha de vigencia de EMO.'
    if (!form.aptitudMedica) return 'Seleccione la aptitud médica ocupacional.'
    return null
  }

  for (const item of form.documentosChecklist) {
    if (!ESTADOS_CHECKLIST_VALIDOS.includes(item.estado)) {
      return `El documento ${documentoLabel(item.tipo)} no tiene un estado válido.`
    }
    if (item.estado === 'NO_APLICA' && item.tipo !== 'CARNET_RETCC') {
      return 'No aplica solo está permitido en Carnet RETCC.'
    }
  }
  return null
}

function validate(): { message: string; seccion: SeccionPersona } | null {
  for (const { value } of SECCIONES) {
    const message = validarSeccion(value)
    if (message) return { message, seccion: value }
  }
  return null
}

const seccionesCompletas = computed(
  () => SECCIONES.filter((seccion) => !validarSeccion(seccion.value)).length,
)
const porcentajeAvance = computed(() =>
  Math.round((seccionesCompletas.value / SECCIONES.length) * 100),
)
const indiceSeccionActiva = computed(() =>
  Math.max(0, SECCIONES.findIndex((seccion) => seccion.value === seccionActiva.value)) + 1,
)
const seccionCompleta = computed(() => {
  return Object.fromEntries(
    SECCIONES.map((seccion) => [seccion.value, !validarSeccion(seccion.value)]),
  ) as Record<SeccionPersona, boolean>
})

async function onSubmit() {
  error.value = ''
  const invalid = validate()
  if (invalid) {
    seccionActiva.value = invalid.seccion
    error.value = invalid.message
    toast.error(invalid.message)
    return
  }

  submitting.value = true
  try {
    const request = toPersonaRequest(form)
    const save = props.guestToken
      ? actualizarPersonaInvitado(props.guestToken, request)
      : props.persona?.id != null
        ? actualizarPersona(props.persona.id, request)
        : crearPersona(request)
    await toast.promise(save, {
      loading: isEdit.value ? 'Guardando cambios…' : 'Guardando persona…',
      success: isGuest.value
        ? 'Ficha actualizada'
        : isEdit.value
          ? 'Persona actualizada'
          : 'Persona registrada',
      error: (err: unknown) =>
        err instanceof Error
          ? err.message
          : isEdit.value
            ? 'No se pudo actualizar la persona.'
            : 'No se pudo registrar la persona.',
    })?.unwrap()
    emit('saved')
  } catch (err) {
    error.value = err instanceof Error
      ? err.message
      : isEdit.value
        ? 'No se pudo actualizar la persona.'
        : 'No se pudo registrar la persona.'
  } finally {
    submitting.value = false
  }
}

function onOverlayClick() {
  if (submitting.value || isGuest.value) {
    return
  }
  emit('close')
}
</script>

<template>
  <Teleport to="body" :disabled="isPage">
    <Transition name="modal" :duration="{ enter: 240, leave: 220 }" @after-leave="unlockBodyScroll">
      <div
        v-if="open"
        :class="isPage ? 'w-full' : 'modal-root fixed inset-0 z-50 overflow-y-auto'"
      >
        <div
          v-if="!isPage"
          class="modal-backdrop fixed inset-0 bg-palette-navy/40"
          @click="onOverlayClick"
        />

        <div :class="isPage ? 'w-full' : 'relative flex min-h-full items-center justify-center p-4 sm:p-6'">
      <section
        :class="isPage
          ? 'relative flex w-full flex-col overflow-hidden rounded-2xl border border-palette-cyan/70 bg-white shadow-sm'
          : 'modal-panel relative z-10 flex h-[min(92vh,52rem)] w-full max-w-[96vw] flex-col overflow-hidden rounded-xl border border-palette-cyan/70 bg-white shadow-lg'"
        :role="isPage ? 'region' : 'dialog'"
        :aria-modal="isPage ? undefined : 'true'"
        aria-labelledby="persona-modal-title"
      >
        <header class="flex shrink-0 flex-col gap-3 border-b border-palette-cyan/70 px-4 py-4 sm:px-6 lg:px-8">
          <div class="flex items-center justify-between gap-3">
            <div>
              <p class="text-[11px] font-semibold uppercase tracking-widest text-palette-royal">
                Gestión Humana / Personal
              </p>
              <h2 id="persona-modal-title" class="mt-1 text-lg font-bold text-palette-navy">
                {{ tituloModal }}
              </h2>
            </div>
            <Button
              v-if="!isGuest"
              variant="ghost"
              size="icon"
              class="shrink-0"
              type="button"
              aria-label="Cerrar"
              :disabled="submitting"
              @click="emit('close')"
            >
              <XIcon />
            </Button>
          </div>
          <div class="space-y-1.5">
            <div class="flex items-center justify-between gap-3 text-xs text-slate-500">
              <span>Sección {{ indiceSeccionActiva }} de {{ SECCIONES.length }}</span>
              <span>{{ porcentajeAvance }} % completado</span>
            </div>
            <Progress
              :model-value="porcentajeAvance"
              class="h-2 bg-palette-ice [&_[data-slot=progress-indicator]]:bg-palette-navy"
            />
          </div>
        </header>

        <form
          :class="isPage ? 'px-4 py-5 sm:px-6 sm:py-6 lg:px-8' : 'flex min-h-0 flex-1 flex-col px-5 py-5'"
          @submit.prevent="onSubmit"
        >
          <Tabs v-model="seccionActiva" :class="isPage ? 'w-full gap-6' : 'min-h-0 flex-1 gap-6'">
            <div :class="isPage ? 'w-full shrink-0 overflow-x-auto pb-2' : 'w-full shrink-0 overflow-x-auto pb-2 pr-1'">
            <TabsList
              class="grid h-12! w-full min-w-[42rem] grid-cols-5 gap-1 rounded-xl border border-slate-200 bg-slate-100/85 p-1.5 md:min-w-0"
            >
              <TabsTrigger
                v-for="seccion in SECCIONES"
                :key="seccion.value"
                :value="seccion.value"
                class="h-9 w-full min-w-0 rounded-lg px-3 text-sm text-slate-500 data-active:bg-white data-active:text-palette-navy data-active:shadow-sm"
              >
                <span class="flex min-w-0 items-center justify-center gap-1.5">
                  <CheckIcon
                    v-if="seccionCompleta[seccion.value]"
                    class="size-3.5 shrink-0 text-emerald-600"
                    aria-hidden="true"
                  />
                  <span
                    v-else
                    class="size-1.5 shrink-0 rounded-full bg-slate-300"
                    aria-hidden="true"
                  />
                  <span class="truncate">{{ seccion.label }}</span>
                </span>
              </TabsTrigger>
            </TabsList>
            </div>

            <div :class="isPage ? 'mt-1' : 'min-h-0 flex-1 overflow-y-auto pr-1'">
            <TabsContent value="identidad" class="space-y-8">
              <div class="flex min-w-0 flex-col gap-4 rounded-xl border border-slate-200 bg-slate-50/50 p-4 sm:flex-row sm:items-center sm:p-5">
                <div
                  class="flex h-24 w-24 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-palette-cyan/70 bg-palette-soft"
                >
                  <img
                    v-if="form.fotoUrl"
                    :src="form.fotoUrl"
                    alt="Foto de la persona"
                    class="h-full w-full object-cover"
                  />
                  <span v-else class="px-2 text-center text-[10px] font-medium text-slate-400">Sin foto</span>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs font-semibold uppercase tracking-wide text-slate-700">Foto</p>
                  <input
                    ref="fotoInput"
                    class="mt-1.5 block max-w-full text-sm text-slate-600 file:mr-3 file:rounded-md file:border-0 file:bg-palette-ice file:px-3 file:py-1.5 file:text-xs file:font-semibold file:text-palette-navy hover:file:bg-palette-cyan/40"
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    @change="onFotoChange"
                  />
                  <p class="mt-1 text-[11px] text-slate-400">JPG, PNG, WEBP o GIF</p>
                  <button
                    v-if="form.fotoUrl"
                    class="mt-1 text-xs font-medium text-slate-500 hover:text-palette-navy"
                    type="button"
                    @click="clearFoto"
                  >
                    Quitar foto
                  </button>
                </div>
              </div>

              <div class="grid min-w-0 items-start gap-6 xl:grid-cols-2">
                <fieldset class="min-w-0 rounded-xl border border-slate-200 p-4 sm:p-5">
                  <legend class="text-sm font-semibold text-palette-navy">Datos personales</legend>
                  <div class="aligned-fields mt-4 grid gap-x-4 gap-y-4 sm:grid-cols-2">
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Apellidos
                      <input
                        v-model="form.apellidos"
                        :class="inputClass"
                        type="text"
                        autocomplete="family-name"
                        :disabled="isGuest"
                      />
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Nombres
                      <input
                        v-model="form.nombres"
                        :class="inputClass"
                        type="text"
                        autocomplete="given-name"
                        :disabled="isGuest"
                      />
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Tipo de documento
                      <select v-model="form.tipoDocumento" :class="inputClass" :disabled="isGuest">
                        <option v-for="tipo in TIPOS_DOCUMENTO" :key="tipo" :value="tipo">{{ tipo }}</option>
                      </select>
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Número de documento
                      <input
                        :value="form.numeroDocumento"
                        :class="inputClass"
                        type="text"
                        :inputmode="reglaDocumento.digitsOnly ? 'numeric' : 'text'"
                        :maxlength="maxDocumento"
                        :placeholder="reglaDocumento.hint"
                        autocomplete="off"
                        :disabled="isGuest"
                        @beforeinput="onNumeroDocumentoBeforeInput"
                        @input="onNumeroDocumentoInput"
                        @paste="onNumeroDocumentoPaste"
                      />
                      <span class="mt-1 block text-[11px] font-normal normal-case tracking-normal text-slate-400">
                        {{ reglaDocumento.hint }}
                      </span>
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Fecha de nacimiento
                      <input v-model="form.fechaNacimiento" :class="inputClass" type="date" />
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Fecha de emisión del DNI
                      <input v-model="form.fechaEmisionDni" :class="inputClass" type="date" />
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Fecha de caducidad del DNI
                      <input v-model="form.fechaCaducidadDni" :class="inputClass" type="date" />
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Grado de instrucción
                      <select v-model="form.gradoInstruccion" :class="inputClass">
                        <option value="" disabled>Seleccione</option>
                        <option v-for="grado in GRADOS_INSTRUCCION" :key="grado.value" :value="grado.value">
                          {{ grado.label }}
                        </option>
                      </select>
                    </label>
                    <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                      Género
                      <select v-model="form.genero" :class="inputClass">
                        <option value="" disabled>Seleccione</option>
                        <option v-for="item in GENEROS" :key="item.value" :value="item.value">
                          {{ item.label }}
                        </option>
                      </select>
                    </label>
                    <div class="sm:col-span-2 space-y-3 rounded-lg border border-slate-200 bg-slate-50/70 p-3">
                      <p class="text-xs font-semibold uppercase tracking-wide text-slate-700">
                        Contacto de emergencia
                      </p>
                      <div class="aligned-fields grid gap-x-3 gap-y-3 sm:grid-cols-3">
                        <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                          Nombre y apellidos
                          <input
                            v-model="form.contactoEmergenciaNombre"
                            :class="inputClass"
                            type="text"
                            placeholder="Ej. María Gómez"
                          />
                        </label>
                        <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                          Teléfono
                          <input
                            v-model="form.contactoEmergenciaTelefono"
                            :class="inputClass"
                            type="tel"
                            placeholder="Ej. 991 234 567"
                          />
                        </label>
                        <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                          Parentesco
                          <input
                            v-model="form.contactoEmergenciaParentesco"
                            :class="inputClass"
                            type="text"
                            list="parentesco-emergencia"
                            placeholder="Ej. Madre"
                          />
                          <datalist id="parentesco-emergencia">
                            <option v-for="item in PARENTESCOS_EMERGENCIA" :key="item" :value="item" />
                          </datalist>
                        </label>
                      </div>
                    </div>
                  </div>
                </fieldset>

                <div class="grid min-w-0 gap-6">
                  <fieldset class="min-w-0 rounded-xl border border-slate-200 p-4 sm:p-5">
                    <legend class="text-sm font-semibold text-palette-navy">Contacto</legend>
                    <div class="aligned-fields mt-4 grid gap-x-4 gap-y-4 sm:grid-cols-2">
                      <div class="grid min-w-0 grid-rows-[2rem_auto] items-start">
                        <p class="text-xs font-semibold uppercase tracking-wide text-slate-700">Celulares</p>
                        <div>
                          <div
                            v-for="(_, index) in form.celulares"
                            :key="index"
                            class="flex items-center gap-2"
                            :class="index === 0 ? '' : 'mt-2'"
                          >
                            <input
                              v-model="form.celulares[index]"
                              :class="inputClass"
                              class="mt-0!"
                              type="tel"
                              :placeholder="`Celular ${index + 1}`"
                            />
                            <Button
                              v-if="form.celulares.length > 1"
                              variant="ghost"
                              size="sm"
                              class="h-9 shrink-0 px-3"
                              type="button"
                              @click="removeCelular(index)"
                            >
                              Quitar
                            </Button>
                          </div>
                        </div>
                      </div>

                      <label class="block min-w-0 text-xs font-semibold uppercase tracking-wide text-slate-700">
                        Correo electrónico
                        <input v-model="form.correo" :class="inputClass" type="email" autocomplete="email" />
                      </label>
                    </div>
                  </fieldset>

                  <fieldset class="min-w-0 rounded-xl border border-slate-200 p-4 sm:p-5">
                    <legend class="text-sm font-semibold text-palette-navy">Domicilio</legend>
                    <div class="aligned-fields mt-4 grid gap-x-4 gap-y-4 sm:grid-cols-2">
                      <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                        Departamento
                        <UbigeoCombobox
                          v-model="form.departamento"
                          :options="DEPARTAMENTOS_PERU"
                          placeholder="Seleccione o escriba"
                          @update:model-value="onDepartamentoInput"
                        />
                      </label>
                      <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                        Provincia
                        <UbigeoCombobox
                          v-model="form.provincia"
                          :options="provinciasDisponibles"
                          placeholder="Seleccione o escriba"
                          :disabled="!provinciaHabilitada"
                          @update:model-value="onProvinciaInput"
                        />
                      </label>
                      <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                        Distrito
                        <UbigeoCombobox
                          v-model="form.distrito"
                          :options="distritosDisponibles"
                          placeholder="Seleccione o escriba"
                          :disabled="!distritoHabilitado"
                        />
                      </label>
                      <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700 sm:col-span-2">
                        Dirección completa
                        <input v-model="form.direccion" :class="inputClass" type="text" />
                      </label>
                    </div>
                  </fieldset>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="experiencia">
              <fieldset>
                <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <legend class="text-sm font-semibold text-palette-navy">Experiencia laboral</legend>
                    <p class="mt-1 text-xs text-slate-500">
                      Puede registrar varios trabajos. La fecha de fin es opcional si sigue laborando.
                    </p>
                  </div>
                  <Button variant="outline" class="h-9 shrink-0 px-3" type="button" @click="addExperiencia">
                    Agregar experiencia
                  </Button>
                </div>

                <div v-if="form.experienciasLaborales.length === 0" class="mt-4 text-sm text-slate-400">
                  Sin experiencias registradas.
                </div>

                <div
                  v-for="(experiencia, index) in form.experienciasLaborales"
                  :key="index"
                  class="mt-3 grid gap-3 rounded-lg border border-palette-cyan/60 bg-palette-soft/60 p-3 sm:grid-cols-2"
                >
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Organización
                    <input v-model="experiencia.organizacion" :class="inputClass" type="text" />
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Cargo
                    <input v-model="experiencia.cargo" :class="inputClass" type="text" />
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Inicio laboral
                    <input v-model="experiencia.fechaInicioLaboral" :class="inputClass" type="date" />
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Fecha fin
                    <input v-model="experiencia.fechaFin" :class="inputClass" type="date" />
                  </label>
                  <div class="flex justify-end sm:col-span-2">
                    <Button variant="ghost" size="sm" class="h-8 px-3" type="button" @click="removeExperiencia(index)">
                      Quitar
                    </Button>
                  </div>
                </div>
              </fieldset>
            </TabsContent>

            <TabsContent value="banco">
              <fieldset>
                <legend class="text-sm font-semibold text-palette-navy">Sistema de pensiones</legend>
                <div class="mt-4 grid gap-4 sm:grid-cols-2">
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Pensión
                    <input
                      v-model="form.pension"
                      :class="inputClass"
                      type="text"
                      maxlength="120"
                      placeholder="AFP Integra, ONP, etc."
                    />
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    CUSPP
                    <input
                      v-model="form.cuspp"
                      :class="inputClass"
                      type="text"
                      maxlength="30"
                      placeholder="Código Único del SPP"
                    />
                  </label>
                </div>
              </fieldset>

              <fieldset class="mt-7">
                <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <legend class="text-sm font-semibold text-palette-navy">Cuentas bancarias</legend>
                    <p class="mt-1 text-xs text-slate-500">
                      Puede asociar varios bancos. El DNI de la persona se usa para entidades como BCP.
                    </p>
                  </div>
                  <Button variant="outline" class="h-9 shrink-0 px-3" type="button" @click="addCuenta">
                    Agregar cuenta
                  </Button>
                </div>

                <div v-if="form.cuentasBancarias.length === 0" class="mt-4 text-sm text-slate-400">
                  Sin cuentas asociadas.
                </div>

                <div
                  v-for="(cuenta, index) in form.cuentasBancarias"
                  :key="index"
                  class="mt-3 grid gap-3 rounded-lg border border-palette-cyan/60 bg-palette-soft/60 p-3 sm:grid-cols-2"
                >
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Banco
                    <select v-model="cuenta.banco" :class="inputClass">
                      <option value="" disabled>Seleccione</option>
                      <option v-for="banco in BANCOS" :key="banco.value" :value="banco.value">
                        {{ banco.label }}
                      </option>
                    </select>
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Número de cuenta
                    <input
                      :value="cuenta.numeroCuenta"
                      :class="inputClass"
                      type="text"
                      inputmode="numeric"
                      pattern="[0-9]*"
                      autocomplete="off"
                      @keydown="onDigitKeydown"
                      @beforeinput="onDigitBeforeInput"
                      @paste="onNumeroCuentaPaste(index, $event)"
                      @input="onNumeroCuentaInput(index, $event)"
                    />
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    CCI
                    <input
                      :value="cuenta.cci"
                      :class="inputClass"
                      type="text"
                      inputmode="numeric"
                      pattern="[0-9]{20}"
                      maxlength="20"
                      minlength="20"
                      autocomplete="off"
                      @keydown="onDigitKeydown"
                      @beforeinput="onDigitBeforeInput"
                      @paste="onCciPaste(index, $event)"
                      @input="onCciInput(index, $event)"
                    />
                    <span class="mt-1 block text-[11px] font-normal normal-case tracking-normal text-slate-400">
                      {{ cuenta.cci.length }}/20 dígitos
                    </span>
                  </label>
                  <div class="flex items-center justify-between gap-3 sm:col-span-2">
                    <label class="flex cursor-pointer items-center text-sm text-slate-600">
                      <input
                        class="h-4 w-4 rounded border-slate-300 text-palette-navy focus:ring-palette-royal focus:ring-offset-0"
                        type="checkbox"
                        :checked="cuenta.principal"
                        @change="setCuentaPrincipal(index)"
                      />
                      <span class="ml-2 text-xs font-semibold uppercase tracking-wide">
                        Cuenta principal
                      </span>
                    </label>
                    <Button variant="ghost" size="sm" class="h-8 px-3" type="button" @click="removeCuenta(index)">
                      Quitar cuenta
                    </Button>
                  </div>
                </div>
              </fieldset>
            </TabsContent>

            <TabsContent value="salud">
              <fieldset>
                <legend class="text-sm font-semibold text-palette-navy">Salud y SOMA</legend>
                <p class="mt-1 text-xs text-slate-500">
                  La vigencia se calcula automáticamente a partir de la fecha de EMO.
                </p>
                <div class="mt-4 grid gap-4 sm:grid-cols-2">
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Fecha de vigencia de EMO
                    <input v-model="form.fechaVigenciaEmo" :class="inputClass" type="date" />
                  </label>
                  <div class="block text-xs font-semibold uppercase tracking-wide text-slate-700">
                    Vigencia
                    <p class="mt-1.5 rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-sm font-medium normal-case tracking-normal text-slate-800">
                      {{ vigenciaEmo }}
                    </p>
                  </div>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700 sm:col-span-2">
                    Aptitud médica ocupacional
                    <select v-model="form.aptitudMedica" :class="inputClass">
                      <option value="" disabled>Seleccione</option>
                      <option v-for="aptitud in APTITUDES_MEDICAS" :key="aptitud.value" :value="aptitud.value">
                        {{ aptitud.label }}
                      </option>
                    </select>
                  </label>
                  <label class="block text-xs font-semibold uppercase tracking-wide text-slate-700 sm:col-span-2">
                    Restricciones médicas / observaciones
                    <Textarea
                      v-model="form.restriccionesMedicas"
                      class="mt-1.5 min-h-24"
                      placeholder="Opcional"
                    />
                  </label>
                </div>
              </fieldset>
            </TabsContent>

            <TabsContent value="documentos">
              <fieldset>
                <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <legend class="text-sm font-semibold text-palette-navy">Checklist de documentos</legend>
                    <p class="mt-1 text-xs text-slate-500">
                      Arrastra para agregar. Clic en un agregado para cambiar su estado.
                    </p>
                  </div>
                  <Button
                    variant="outline"
                    class="h-9 shrink-0 px-3"
                    type="button"
                    :disabled="form.documentosChecklist.length === 0"
                    @click="marcarTodosConformes"
                  >
                    Marcar todos conformes
                  </Button>
                </div>

                <div class="mt-4 grid gap-4 lg:grid-cols-2">
                  <section
                    class="rounded-lg border border-dashed border-slate-300 bg-slate-50/80 p-3"
                    @dragover="onChecklistDragOver"
                    @drop="onDropEnDisponibles"
                  >
                    <h3 class="text-xs font-semibold uppercase tracking-wide text-slate-600">
                      Disponibles
                    </h3>
                    <p v-if="checklistDisponibles.length === 0" class="mt-3 text-sm text-slate-400">
                      Todos los documentos están agregados.
                    </p>
                    <ul class="mt-3 space-y-2">
                      <li
                        v-for="documento in checklistDisponibles"
                        :key="documento.tipo"
                        class="cursor-grab rounded-lg border border-slate-200 bg-white px-3 py-2.5 active:cursor-grabbing"
                        draggable="true"
                        @dragstart="onChecklistDragStart($event, documento.tipo)"
                      >
                        <span class="block text-sm font-medium text-palette-navy">
                          {{ documento.label }}
                        </span>
                        <span
                          v-if="documento.criticidad === 'CRITICO'"
                          class="mt-1 inline-flex rounded-full bg-rose-50 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-rose-700 ring-1 ring-rose-200"
                        >
                          Crítico
                        </span>
                      </li>
                    </ul>
                  </section>

                  <section
                    class="rounded-lg border border-palette-cyan/70 bg-white p-3"
                    @dragover="onChecklistDragOver"
                    @drop="onDropEnAgregados"
                  >
                    <h3 class="text-xs font-semibold uppercase tracking-wide text-slate-600">
                      Agregados
                    </h3>
                    <p v-if="form.documentosChecklist.length === 0" class="mt-3 text-sm text-slate-400">
                      Arrastra aquí los documentos de la persona.
                    </p>
                    <ul class="mt-3 space-y-2">
                      <li
                        v-for="(item, index) in form.documentosChecklist"
                        :key="item.tipo"
                        class="flex items-start justify-between gap-2 rounded-lg border border-palette-cyan/60 bg-palette-soft/40 px-3 py-2.5"
                        draggable="true"
                        @dragstart="onChecklistDragStart($event, item.tipo)"
                      >
                        <button
                          class="min-w-0 flex-1 text-left"
                          type="button"
                          @click="cicloDocumento(index)"
                        >
                          <span class="block text-sm font-medium text-palette-navy">
                            {{ documentoLabel(item.tipo) }}
                          </span>
                          <span
                            v-if="item.criticidad === 'CRITICO'"
                            class="mt-1 mr-1 inline-flex rounded-full bg-rose-50 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-rose-700 ring-1 ring-rose-200"
                          >
                            Crítico
                          </span>
                          <span
                            class="mt-1 inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1"
                            :class="estadoBadgeClass(item.estado)"
                          >
                            {{ estadoChecklistLabel(item.estado) }}
                          </span>
                        </button>
                        <Button
                          variant="ghost"
                          size="sm"
                          class="h-8 shrink-0 px-2"
                          type="button"
                          @click="quitarDocumento(item.tipo)"
                        >
                          Quitar
                        </Button>
                      </li>
                    </ul>
                  </section>
                </div>
              </fieldset>
            </TabsContent>
            </div>
          </Tabs>

          <p v-if="error" id="persona-form-error" class="mt-4 shrink-0 text-sm font-medium text-red-600" role="alert">
            {{ error }}
          </p>

          <footer
            :class="isPage
              ? 'sticky bottom-0 z-20 -mx-4 -mb-5 mt-6 flex flex-col-reverse gap-3 border-t border-palette-cyan/70 bg-white/95 px-4 py-4 backdrop-blur sm:-mx-6 sm:-mb-6 sm:flex-row sm:justify-end sm:px-6 lg:-mx-8 lg:px-8'
              : 'mt-4 flex shrink-0 flex-col-reverse gap-3 border-t border-palette-cyan/70 pt-4 sm:flex-row sm:justify-end'"
          >
            <Button
              variant="outline"
              class="h-10 px-4"
              type="button"
              v-if="!isGuest"
              :disabled="submitting"
              @click="emit('close')"
            >
              Cancelar
            </Button>
            <Button
              class="h-11 w-full bg-palette-navy px-5 text-white hover:bg-palette-royal sm:h-10 sm:w-auto"
              type="submit"
              :disabled="submitting"
              :aria-describedby="error ? 'persona-form-error' : undefined"
            >
              {{ submitting ? 'Guardando…' : isEdit ? 'Guardar cambios' : 'Guardar' }}
            </Button>
          </footer>
        </form>
      </section>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.aligned-fields > label {
  display: grid;
  min-width: 0;
  grid-template-rows: 2rem 2.5rem;
  align-items: start;
}

.aligned-fields > label > input,
.aligned-fields > label > select {
  margin-top: 0;
}
</style>
