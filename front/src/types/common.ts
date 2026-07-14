export interface SearchField {
  type: 'input' | 'select' | 'date' | 'custom'
  prop: string
  label?: string
  placeholder?: string
  icon?: any
  options?: Array<{ label: string; value: any }>
}

export interface TableColumn {
  prop: string
  label: string
  width?: number
  type?: 'text' | 'currency' | 'status' | 'datetime' | 'custom'
  fixed?: string
  statusMap?: Record<number, { text: string; type: string }>
}

export interface FormField {
  type: 'input' | 'number' | 'select' | 'select-multiple' | 'textarea' | 'radio' | 'switch' | 'custom' | 'image'
  prop: string
  label: string
  placeholder?: string
  disabled?: boolean
  min?: number
  precision?: number
  rows?: number
  dir?: string
  options?: Array<{ label: string; value: any }>
  activeValue?: any
  inactiveValue?: any
  activeText?: string
  inactiveText?: string
  filterable?: boolean
  clearable?: boolean
}
