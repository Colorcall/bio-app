export type PlantMonitorRecordChangeAction = 'create' | 'update' | 'delete' | 'batch-delete'

export interface PlantMonitorRecordChangePayload {
  action: PlantMonitorRecordChangeAction
  ids?: number[]
  type?: number
  siteId?: number
  version: number
  timestamp: number
}

const eventName = 'plant-monitor-record-change'
let changeVersion = 0

export const getPlantMonitorRecordChangeVersion = () => changeVersion

export const notifyPlantMonitorRecordChanged = (
  payload: Omit<PlantMonitorRecordChangePayload, 'version' | 'timestamp'>
) => {
  changeVersion += 1
  const detail: PlantMonitorRecordChangePayload = {
    ...payload,
    version: changeVersion,
    timestamp: Date.now()
  }
  window.dispatchEvent(new CustomEvent<PlantMonitorRecordChangePayload>(eventName, { detail }))
}

export const onPlantMonitorRecordChanged = (
  handler: (payload: PlantMonitorRecordChangePayload) => void
) => {
  const listener = (event: Event) => {
    handler((event as CustomEvent<PlantMonitorRecordChangePayload>).detail)
  }
  window.addEventListener(eventName, listener)
  return () => window.removeEventListener(eventName, listener)
}
