export interface PlantSpecies {
  id: number
  name: string
  chineseName?: string
  scientificName?: string
  latinName?: string
  family?: string
  genus?: string
  isCustom?: boolean
}

export interface SpeciesSelectorProps {
  modelValue?: number | number[] | null
  placeholder?: string
  clearable?: boolean
  multiple?: boolean
  allowCreate?: boolean
  readonly?: boolean
  layerType?: 'tree' | 'shrub' | 'herb'
}

export interface SpeciesSelectorEmits {
  (e: 'update:modelValue', value: number | number[] | null): void
  (e: 'change', value: number | number[] | null, species: PlantSpecies | PlantSpecies[] | null): void
}
