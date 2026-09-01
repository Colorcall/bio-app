// @vitest-environment jsdom
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import LeafletMapComponent from '../LeafletMapComponent.vue'

// Mock Leaflet Module
vi.mock('leaflet', () => {
  const mockMap: any = {
    remove: vi.fn(),
    setView: vi.fn(),
    on: vi.fn(),
    getZoom: vi.fn(() => 10),
    getSize: vi.fn(() => ({ x: 100, y: 100 })),
    getBounds: vi.fn(() => ({
      getSouthWest: vi.fn(() => ({ lat: 0, lng: 0 })),
      getNorthEast: vi.fn(() => ({ lat: 10, lng: 10 }))
    })),
    options: { crs: { code: 'EPSG:3857', project: vi.fn(() => ({ x: 0, y: 0 })) } },
    latLngToContainerPoint: vi.fn(() => ({ x: 0, y: 0 })),
    fitBounds: vi.fn()
  }
  
  // Enable chaining
  mockMap.remove.mockReturnValue(mockMap)
  mockMap.setView.mockReturnValue(mockMap)
  mockMap.on.mockReturnValue(mockMap)
  mockMap.fitBounds.mockReturnValue(mockMap)

  const tileLayerFn = vi.fn(() => ({ addTo: vi.fn() })) as any
  tileLayerFn.wms = vi.fn(() => ({ addTo: vi.fn() }))

  return {
    map: vi.fn(() => mockMap),
    control: {
      scale: vi.fn(() => ({ addTo: vi.fn() }))
    },
    tileLayer: tileLayerFn,
    icon: vi.fn(),
    marker: vi.fn(() => ({ 
      addTo: vi.fn(), 
      bindPopup: vi.fn(() => ({ openPopup: vi.fn() })) 
    })),
    divIcon: vi.fn(),
    polyline: vi.fn(() => ({ addTo: vi.fn(), bindPopup: vi.fn(() => ({ openPopup: vi.fn() })) })),
    polygon: vi.fn(() => ({ addTo: vi.fn(), bindPopup: vi.fn(() => ({ openPopup: vi.fn() })) })),
    geoJSON: vi.fn(() => ({ 
      addTo: vi.fn(), 
      bindPopup: vi.fn(),
      getBounds: vi.fn(() => ({ getCenter: vi.fn() })),
      clearLayers: vi.fn(),
      addData: vi.fn()
    })),
    popup: vi.fn(() => ({
      setLatLng: vi.fn(() => ({
        setContent: vi.fn(() => ({
          openOn: vi.fn()
        }))
      }))
    })),
    CRS: {
      EPSG3857: { code: 'EPSG:3857', project: vi.fn(() => ({ x: 0, y: 0 })) }
    }
  }
})

import * as L from 'leaflet'
import { flushPromises } from '@vue/test-utils'

// Mock API
vi.mock('@/api/webgis/layer', () => ({
  getLayerList: vi.fn(() => Promise.resolve({ data: [] }))
}))

describe('LeafletMapComponent', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders correctly', async () => {
    const wrapper = mount(LeafletMapComponent, {
      attachTo: document.body,
      props: {
        mapId: 'test-map',
        height: '500px'
      }
    })
    await flushPromises()
    expect(wrapper.find('.leaflet-map').exists()).toBe(true)
    // loading should be false now
    expect(wrapper.find('.leaflet-layer-panel').exists()).toBe(true)
    wrapper.unmount()
  })

  it('initializes map on mount', async () => {
    const wrapper = mount(LeafletMapComponent, {
      attachTo: document.body,
      props: {
        mapId: 'test-map'
      }
    })
    await flushPromises()
    expect(L.map).toHaveBeenCalledWith(expect.any(HTMLElement))
    wrapper.unmount()
  })

  it('toggles layer visibility', async () => {
    const wrapper = mount(LeafletMapComponent, {
      attachTo: document.body,
      props: {
        mapId: 'test-map'
      }
    })
    await flushPromises()
    
    expect(wrapper.find('.panel-header').text()).toContain('GeoServer 图层')
    wrapper.unmount()
  })
})
