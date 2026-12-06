import { createRouter, createWebHistory } from 'vue-router'

import { getSession, isAuthenticated } from '@/services/auth/authService'
import { esAlmacen } from '@/types/auth'
import type { RolUsuario } from '@/types/auth'
import AppLayout from '@/layouts/AppLayout.vue'
import ObraLayout from '@/layouts/ObraLayout.vue'
import DashboardPage from '@/pages/DashboardPage.vue'
import AsistenciaPage from '@/pages/gestion-humana/AsistenciaPage.vue'
import AsistenciaPlanillaPage from '@/pages/gestion-humana/AsistenciaPlanillaPage.vue'
import ContratosPage from '@/pages/gestion-humana/ContratosPage.vue'
import FirmasDigitalesPage from '@/pages/gestion-humana/FirmasDigitalesPage.vue'
import KpisDesempenoDetallePage from '@/pages/gestion-humana/KpisDesempenoDetallePage.vue'
import KpisDesempenoPage from '@/pages/gestion-humana/KpisDesempenoPage.vue'
import DeclaracionDetallePage from '@/pages/gestion-humana/DeclaracionDetallePage.vue'
import DeclaracionesPage from '@/pages/gestion-humana/DeclaracionesPage.vue'
import NominasPage from '@/pages/gestion-humana/NominasPage.vue'
import OnboardingPage from '@/pages/gestion-humana/OnboardingPage.vue'
import PeriodoNominaPage from '@/pages/gestion-humana/PeriodoNominaPage.vue'
import PersonalPage from '@/pages/gestion-humana/PersonalPage.vue'
import PersonaFicha360Page from '@/pages/gestion-humana/PersonaFicha360Page.vue'
import PlantillasContratoPage from '@/pages/gestion-humana/PlantillasContratoPage.vue'
import PlantillaContratoEditorPage from '@/pages/gestion-humana/PlantillaContratoEditorPage.vue'
import ManualesMofPage from '@/pages/gestion-humana/ManualesMofPage.vue'
import LoginPage from '@/pages/LoginPage.vue'
import PersonaInvitadoPage from '@/pages/PersonaInvitadoPage.vue'
import UsuariosPage from '@/pages/UsuariosPage.vue'
import VacacionesPage from '@/pages/gestion-humana/VacacionesPage.vue'
import ConstanciasCertificadosPage from '@/pages/gestion-humana/ConstanciasCertificadosPage.vue'
import ProyectosPage from '@/pages/proyectos/ProyectosPage.vue'
import ProyectoFichaPage from '@/pages/proyectos/ProyectoFichaPage.vue'
import ProyectoTareoPage from '@/pages/proyectos/ProyectoTareoPage.vue'
import ProyectoPlanillaPage from '@/pages/proyectos/ProyectoPlanillaPage.vue'
import ProyectoPresupuestoPage from '@/pages/proyectos/ProyectoPresupuestoPage.vue'
import ProyectoAlmacenPage from '@/pages/proyectos/ProyectoAlmacenPage.vue'
import ProyectoAvancesPage from '@/pages/proyectos/ProyectoAvancesPage.vue'
import ProyectoFinanciamientoPage from '@/pages/proyectos/ProyectoFinanciamientoPage.vue'
import ProyectoRentabilidadPage from '@/pages/proyectos/ProyectoRentabilidadPage.vue'
import ProyectoRecursosPage from '@/pages/proyectos/ProyectoRecursosPage.vue'
import ProyectoPersonalPage from '@/pages/proyectos/ProyectoPersonalPage.vue'
import ProyectoDocumentosPage from '@/pages/proyectos/ProyectoDocumentosPage.vue'
import ProyectoBitacoraPage from '@/pages/proyectos/ProyectoBitacoraPage.vue'
import ProyectoMaterialesPage from '@/pages/proyectos/ProyectoMaterialesPage.vue'
import ProyectoSomaPage from '@/pages/proyectos/ProyectoSomaPage.vue'
import SomaCapacitacionesPage from '@/pages/soma/SomaCapacitacionesPage.vue'
import SomaDashboardPage from '@/pages/soma/SomaDashboardPage.vue'
import SomaFormatosPage from '@/pages/soma/SomaFormatosPage.vue'
import SomaHabilitacionPage from '@/pages/soma/SomaHabilitacionPage.vue'
import DocumentacionPage from '@/pages/documentacion/DocumentacionPage.vue'

const ROLES_SOMA_CORPORATIVO: RolUsuario[] = ['SUPERADMIN', 'ADMIN', 'INGENIERO_SOMA']
const ROLES_MANUAL: RolUsuario[] = ['SUPERADMIN', 'ADMIN']

const RUTAS_FICHA_NO_ALMACEN = new Set([
  'proyecto-ficha',
  'proyecto-tareo',
  'proyecto-planilla',
  'proyecto-presupuesto',
  'proyecto-recursos',
  'proyecto-personal',
  'proyecto-avances',
  'proyecto-financiamiento',
  'proyecto-rentabilidad',
  'proyecto-documentos',
  'proyecto-bitacora',
  'proyecto-soma',
  'obra-inicio',
  'obra-tareo',
  'obra-planilla',
  'obra-presupuesto',
  'obra-personal',
  'obra-recursos',
  'obra-avances',
  'obra-financiamiento',
  'obra-rentabilidad',
  'obra-documentos',
  'obra-bitacora',
  'obra-soma',
])

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: LoginPage,
      meta: { guestOnly: true },
    },
    {
      path: '/invitar/persona/:token',
      name: 'persona-invitado',
      component: PersonaInvitadoPage,
    },
    {
      path: '/gestion-humana/asistencia/planilla',
      name: 'gh-asistencia-planilla',
      component: AsistenciaPlanillaPage,
      meta: { requiresAuth: true },
    },
    {
      path: '/obra/:id(\\d+)',
      component: ObraLayout,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'obra-inicio',
          component: ProyectoFichaPage,
          props: { embedded: true },
        },
        {
          path: 'tareo',
          name: 'obra-tareo',
          component: ProyectoTareoPage,
        },
        {
          path: 'planilla',
          name: 'obra-planilla',
          component: ProyectoPlanillaPage,
        },
        {
          path: 'presupuesto',
          name: 'obra-presupuesto',
          component: ProyectoPresupuestoPage,
        },
        {
          path: 'almacen',
          name: 'obra-almacen',
          component: ProyectoAlmacenPage,
        },
        {
          path: 'personal',
          name: 'obra-personal',
          component: ProyectoPersonalPage,
        },
        {
          path: 'recursos',
          name: 'obra-recursos',
          component: ProyectoRecursosPage,
        },
        {
          path: 'avances',
          name: 'obra-avances',
          component: ProyectoAvancesPage,
        },
        {
          path: 'financiamiento',
          name: 'obra-financiamiento',
          component: ProyectoFinanciamientoPage,
        },
        {
          path: 'rentabilidad',
          name: 'obra-rentabilidad',
          component: ProyectoRentabilidadPage,
        },
        {
          path: 'documentos',
          name: 'obra-documentos',
          component: ProyectoDocumentosPage,
        },
        {
          path: 'bitacora',
          name: 'obra-bitacora',
          component: ProyectoBitacoraPage,
        },
        {
          path: 'soma',
          name: 'obra-soma',
          component: ProyectoSomaPage,
        },
      ],
    },
    {
      path: '/',
      component: AppLayout,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'dashboard',
          component: DashboardPage,
        },
        {
          path: 'usuarios',
          name: 'usuarios',
          component: UsuariosPage,
        },
        {
          path: 'gestion-humana/personal',
          name: 'gh-personal',
          component: PersonalPage,
        },
        {
          path: 'gestion-humana/contratos',
          name: 'gh-contratos',
          component: ContratosPage,
        },
        {
          path: 'gestion-humana/plantillas-contrato',
          name: 'gh-plantillas-contrato',
          component: PlantillasContratoPage,
        },
        {
          path: 'gestion-humana/plantillas-contrato/nueva',
          name: 'gh-plantilla-contrato-nueva',
          component: PlantillaContratoEditorPage,
        },
        {
          path: 'gestion-humana/plantillas-contrato/:id(\\d+)/editar',
          name: 'gh-plantilla-contrato-editar',
          component: PlantillaContratoEditorPage,
        },
        {
          path: 'gestion-humana/onboarding',
          name: 'gh-onboarding',
          component: OnboardingPage,
        },
        {
          path: 'gestion-humana/firmas-digitales',
          name: 'gh-firmas-digitales',
          component: FirmasDigitalesPage,
        },
        {
          path: 'gestion-humana/nominas',
          name: 'gh-nominas',
          component: NominasPage,
        },
        {
          path: 'gestion-humana/nominas/declaraciones',
          name: 'gh-declaraciones',
          component: DeclaracionesPage,
        },
        {
          path: 'gestion-humana/nominas/declaraciones/:id(\\d+)',
          name: 'gh-declaracion-detalle',
          component: DeclaracionDetallePage,
          props: true,
        },
        {
          path: 'gestion-humana/nominas/:id(\\d+)',
          name: 'gh-nomina-detalle',
          component: PeriodoNominaPage,
          props: true,
        },
        {
          path: 'gestion-humana/personal/:id(\\d+)',
          name: 'gh-persona-ficha',
          component: PersonaFicha360Page,
          props: true,
        },
        {
          path: 'gestion-humana/asistencia',
          name: 'gh-asistencia',
          component: AsistenciaPage,
        },
        {
          path: 'gestion-humana/vacaciones',
          name: 'gh-vacaciones',
          component: VacacionesPage,
        },
        {
          path: 'gestion-humana/constancias-certificados',
          name: 'gh-constancias-certificados',
          component: ConstanciasCertificadosPage,
        },
        {
          path: 'gestion-humana/kpis',
          name: 'gh-kpis',
          component: KpisDesempenoPage,
        },
        {
          path: 'gestion-humana/kpis/:personaId(\\d+)',
          name: 'gh-kpis-detalle',
          component: KpisDesempenoDetallePage,
        },
        {
          path: 'gestion-humana/manuales-mof',
          name: 'gh-manuales-mof',
          component: ManualesMofPage,
        },
        {
          path: 'personal/:legacy(.*)*',
          redirect: { name: 'gh-personal' },
        },
        {
          path: 'proyectos',
          name: 'proyectos',
          component: ProyectosPage,
        },
        {
          path: 'proyectos/materiales',
          name: 'proyecto-materiales',
          component: ProyectoMaterialesPage,
        },
        {
          path: 'proyectos/:id(\\d+)',
          name: 'proyecto-ficha',
          redirect: (to) => ({ name: 'obra-inicio', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/tareo',
          redirect: (to) => ({ name: 'obra-tareo', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/planilla',
          redirect: (to) => ({ name: 'obra-planilla', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/presupuesto',
          redirect: (to) => ({ name: 'obra-presupuesto', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/almacen',
          redirect: (to) => ({ name: 'obra-almacen', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/recursos',
          redirect: (to) => ({ name: 'obra-recursos', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/personal',
          redirect: (to) => ({ name: 'obra-personal', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/avances',
          redirect: (to) => ({ name: 'obra-avances', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/financiamiento',
          redirect: (to) => ({ name: 'obra-financiamiento', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/rentabilidad',
          redirect: (to) => ({ name: 'obra-rentabilidad', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/documentos',
          redirect: (to) => ({ name: 'obra-documentos', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/bitacora',
          redirect: (to) => ({ name: 'obra-bitacora', params: { id: String(to.params.id) } }),
        },
        {
          path: 'proyectos/:id(\\d+)/soma',
          redirect: (to) => ({ name: 'obra-soma', params: { id: String(to.params.id) } }),
        },
        {
          path: 'soma/dashboard',
          name: 'soma-dashboard',
          component: SomaDashboardPage,
          meta: { roles: ROLES_SOMA_CORPORATIVO },
        },
        {
          path: 'soma/habilitacion',
          name: 'soma-habilitacion',
          component: SomaHabilitacionPage,
          meta: { roles: ROLES_SOMA_CORPORATIVO },
        },
        {
          path: 'soma/capacitaciones',
          name: 'soma-capacitaciones',
          component: SomaCapacitacionesPage,
          meta: { roles: ROLES_SOMA_CORPORATIVO },
        },
        {
          path: 'soma/formatos',
          name: 'soma-formatos',
          component: SomaFormatosPage,
          meta: { roles: ROLES_SOMA_CORPORATIVO },
        },
        {
          path: 'documentacion',
          name: 'documentacion',
          component: DocumentacionPage,
          meta: { roles: ROLES_MANUAL },
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const authenticated = isAuthenticated()

  if (to.meta.requiresAuth && !authenticated) {
    return { name: 'login' }
  }

  if (to.meta.guestOnly && authenticated) {
    return { name: 'dashboard' }
  }

  const session = getSession()
  const nombre = typeof to.name === 'string' ? to.name : ''
  if (esAlmacen(session?.rol) && RUTAS_FICHA_NO_ALMACEN.has(nombre) && to.params.id) {
    return { name: 'obra-almacen', params: { id: to.params.id } }
  }

  const roles = to.matched
    .flatMap((record) => record.meta.roles ?? [])
  if (roles.length > 0 && (session?.rol == null || !roles.includes(session.rol))) {
    return { name: 'dashboard' }
  }

  return true
})

export default router
