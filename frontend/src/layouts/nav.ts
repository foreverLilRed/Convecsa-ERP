import type { Component } from 'vue'
import {
  BadgeCheckIcon,
  BookOpenIcon,
  BookOpenTextIcon,
  BoxesIcon,
  Building2Icon,
  CalendarCheckIcon,
  ChartLineIcon,
  ClipboardListIcon,
  ContactIcon,
  FileSpreadsheetIcon,
  FileTextIcon,
  FilesIcon,
  FolderKanbanIcon,
  GraduationCapIcon,
  HeartPulseIcon,
  LayoutDashboardIcon,
  LifeBuoyIcon,
  PalmtreeIcon,
  PenLineIcon,
  ShieldIcon,
  UserPlusIcon,
  UsersIcon,
  WalletIcon,
} from '@lucide/vue'

import type { RolUsuario } from '@/types/auth'

export type NavChild = {
  name: string
  label: string
  path: string
  icon: Component
}

export type NavGroup = {
  kind: 'group'
  id: string
  label: string
  icon: Component
  children: NavChild[]
  roles?: RolUsuario[]
}

export type NavItem = NavGroup

export const navItems: NavItem[] = [
  {
    kind: 'group',
    id: 'gestion-humana',
    label: 'Gestión Humana',
    icon: UsersIcon,
    children: [
      { name: 'gh-personal', label: 'Personal', path: '/gestion-humana/personal', icon: ContactIcon },
      { name: 'gh-contratos', label: 'Contratos', path: '/gestion-humana/contratos', icon: FileTextIcon },
      { name: 'gh-plantillas-contrato', label: 'Plantillas de Contrato', path: '/gestion-humana/plantillas-contrato', icon: FilesIcon },
      { name: 'gh-onboarding', label: 'Onboarding y Offboarding', path: '/gestion-humana/onboarding', icon: UserPlusIcon },
      { name: 'gh-nominas', label: 'Nóminas', path: '/gestion-humana/nominas', icon: WalletIcon },
      { name: 'gh-declaraciones', label: 'Declaración mensual', path: '/gestion-humana/nominas/declaraciones', icon: ClipboardListIcon },
      { name: 'gh-asistencia', label: 'Asistencia', path: '/gestion-humana/asistencia', icon: CalendarCheckIcon },
      { name: 'gh-kpis', label: 'KPIs y desempeño', path: '/gestion-humana/kpis', icon: ChartLineIcon },
      { name: 'gh-manuales-mof', label: 'Manuales MOF', path: '/gestion-humana/manuales-mof', icon: BookOpenIcon },
      { name: 'gh-vacaciones', label: 'Vacaciones', path: '/gestion-humana/vacaciones', icon: PalmtreeIcon },
      { name: 'gh-constancias-certificados', label: 'Constancias y Certificados', path: '/gestion-humana/constancias-certificados', icon: BadgeCheckIcon },
      { name: 'gh-firmas-digitales', label: 'Firmas Digitales', path: '/gestion-humana/firmas-digitales', icon: PenLineIcon },
    ],
  },
  {
    kind: 'group',
    id: 'proyectos',
    label: 'Proyectos',
    icon: FolderKanbanIcon,
    children: [
      { name: 'proyectos', label: 'Obras', path: '/proyectos', icon: Building2Icon },
      { name: 'proyecto-materiales', label: 'Catálogo de materiales', path: '/proyectos/materiales', icon: BoxesIcon },
    ],
  },
  {
    kind: 'group',
    id: 'soma',
    label: 'SOMA',
    icon: ShieldIcon,
    roles: ['SUPERADMIN', 'ADMIN', 'INGENIERO_SOMA'],
    children: [
      { name: 'soma-dashboard', label: 'Tablero SST', path: '/soma/dashboard', icon: LayoutDashboardIcon },
      { name: 'soma-habilitacion', label: 'Vigilancia médica y SCTR', path: '/soma/habilitacion', icon: HeartPulseIcon },
      { name: 'soma-capacitaciones', label: 'Capacitaciones', path: '/soma/capacitaciones', icon: GraduationCapIcon },
      { name: 'soma-formatos', label: 'Formatos SUNAFIL', path: '/soma/formatos', icon: FileSpreadsheetIcon },
    ],
  },
  {
    kind: 'group',
    id: 'documentacion',
    label: 'Documentación',
    icon: LifeBuoyIcon,
    roles: ['SUPERADMIN', 'ADMIN'],
    children: [
      { name: 'documentacion', label: 'Manual de uso', path: '/documentacion', icon: BookOpenTextIcon },
    ],
  },
]

export function getNavLabelByRouteName(name: string | symbol | null | undefined): string {
  if (!name || typeof name !== 'string') {
    return 'Dashboard'
  }

  if (name === 'gh-nomina-detalle') {
    return 'Nóminas'
  }

  if (name === 'gh-declaracion-detalle') {
    return 'Declaración mensual'
  }

  if (name === 'gh-kpis-detalle') {
    return 'KPIs y desempeño'
  }

  if (name === 'obra-inicio' || name === 'proyecto-ficha') {
    return 'Ficha de obra'
  }

  if (name === 'obra-tareo' || name === 'proyecto-tareo') {
    return 'Tareo'
  }

  if (name === 'obra-planilla' || name === 'proyecto-planilla') {
    return 'Planilla RCC'
  }

  if (name === 'obra-presupuesto' || name === 'proyecto-presupuesto') {
    return 'Presupuesto'
  }

  if (name === 'obra-almacen' || name === 'proyecto-almacen') {
    return 'Almacén'
  }

  if (name === 'obra-personal' || name === 'proyecto-personal') {
    return 'Obreros'
  }

  if (name === 'obra-recursos' || name === 'proyecto-recursos') {
    return 'Recursos'
  }

  if (name === 'obra-avances' || name === 'proyecto-avances') {
    return 'Avances'
  }

  if (name === 'obra-financiamiento' || name === 'proyecto-financiamiento') {
    return 'Financiamiento'
  }

  if (name === 'obra-rentabilidad' || name === 'proyecto-rentabilidad') {
    return 'Rentabilidad'
  }

  if (name === 'obra-documentos' || name === 'proyecto-documentos') {
    return 'Documentos'
  }

  if (name === 'obra-bitacora' || name === 'proyecto-bitacora') {
    return 'Bitácora'
  }

  if (name === 'obra-soma' || name === 'proyecto-soma') {
    return 'SOMA'
  }

  for (const item of navItems) {
    const child = item.children.find((entry) => entry.name === name)
    if (child) {
      return child.label
    }
  }

  return 'Dashboard'
}

export function getGroupIdForRouteName(name: string | symbol | null | undefined): string | null {
  if (!name || typeof name !== 'string') {
    return null
  }

  if (name === 'gh-nomina-detalle' || name === 'gh-declaracion-detalle' || name === 'gh-kpis-detalle') {
    return 'gestion-humana'
  }

  if (
    name === 'proyecto-ficha'
    || name === 'proyecto-tareo'
    || name === 'proyecto-planilla'
    || name === 'proyecto-presupuesto'
    || name === 'proyecto-almacen'
    || name === 'proyecto-recursos'
    || name === 'proyecto-avances'
    || name === 'proyecto-financiamiento'
    || name === 'proyecto-rentabilidad'
    || name === 'proyecto-documentos'
    || name === 'proyecto-bitacora'
    || name === 'proyecto-soma'
    || name === 'obra-inicio'
    || name === 'obra-tareo'
    || name === 'obra-planilla'
    || name === 'obra-presupuesto'
    || name === 'obra-almacen'
    || name === 'obra-personal'
    || name === 'obra-recursos'
    || name === 'obra-avances'
    || name === 'obra-financiamiento'
    || name === 'obra-rentabilidad'
    || name === 'obra-documentos'
    || name === 'obra-bitacora'
    || name === 'obra-soma'
  ) {
    return 'proyectos'
  }

  return navItems.find((item) => item.children.some((child) => child.name === name))?.id ?? null
}
