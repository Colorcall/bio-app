import { buildAdminApiUrl } from '@/config';
import { webgisApi } from '@/api/webgis/map';
import { useAuthStore } from '@/store/auth';
import type { OverlayDrawing } from './map-view';

export interface ManagedLayer {
  id: number;
  name: string;
  serviceType?: string;
  providerType?: string;
  _visible: boolean;
  _error: string;
  _unsupported: boolean;
  _disconnected?: boolean;
  drawing?: OverlayDrawing;
  dispose?: () => void;
}

// Only the configured, same-API GeoServer proxy receives account credentials.
// Third-party sources never receive the user's bearer or tenant header.
function readGeoJson(url: string, ownProxy = false): Promise<any> {
  const header: Record<string, string> = {};
  if (ownProxy) {
    const auth = useAuthStore();
    if (auth.token) header.Authorization = 'Bearer ' + auth.token;
    if (auth.tenantId) header['tenant-id'] = String(auth.tenantId);
  }
  return new Promise((resolve, reject) => uni.request({
    url, header, timeout: 15000,
    success: ({ statusCode, data }) => {
      if (statusCode >= 200 && statusCode < 300 && (data as any)?.type && !(data as any).code) resolve(data);
      else reject(new Error('空间数据读取失败'));
    },
    fail: reject
  }));
}

export async function prepareOverlay(
  layer: ManagedLayer, info: any, ds: any, nextRevision: () => number
) {
  const id = String(layer.id);
  const service = String(info.serviceType || '').toLowerCase();
  const provider = String(info.providerType || '').toLowerCase();
  const geoserver = provider === 'geoserver' || String(ds?.type || '').toLowerCase() === 'geoserver';
  // A local preview may list configured layers without contacting their remote
  // GeoServer or requesting tile tickets. Normal builds keep the existing behaviour.
  if (geoserver && import.meta.env.VITE_APP_GEOSERVER_ENABLED === 'false') {
    layer._disconnected = true;
    return;
  }
  const name = info.layerName?.includes(':') || !info.workspace ? info.layerName : `${info.workspace}:${info.layerName}`;
  const base = String(info.url || ds?.url || '').replace(/\/$/, '');
  const drawing = (options: Omit<OverlayDrawing, 'id' | 'revision' | 'visible'>): OverlayDrawing =>
    ({ ...options, id, revision: nextRevision(), visible: layer._visible });
  if (geoserver && name && service === 'wms') {
    const credential = () => webgisApi.createTileTicket(info.id, info.datasourceId);
    const first = await credential();
    const url = buildAdminApiUrl('/webgis/geoserver/wms');
    const params = { layers: name, layerId: info.id, ...(info.datasourceId ? { datasourceId: info.datasourceId } : {}),
      format: 'image/png', transparent: true, uppercase: true, version: '1.1.0' };
    let closed = false, timer: ReturnType<typeof setTimeout>;
    const schedule = (seconds: number) => {
      timer = setTimeout(async () => {
        if (closed) return;
        try {
          const token = await credential();
          if (closed) return;
          layer.drawing = drawing({ kind: 'wms', url, params: { ...params, ticket: token.ticket } });
          layer._error = '';
          schedule(token.expiresInSeconds);
        } catch {
          if (!closed) { layer._error = '图层授权已失效，请刷新重试'; schedule(30); }
        }
      }, Math.max(5, Number(seconds || 60) * .8) * 1000);
    };
    layer.dispose = () => { closed = true; clearTimeout(timer); };
    schedule(first.expiresInSeconds);
    return drawing({ kind: 'wms', url, params: { ...params, ticket: first.ticket } });
  }
  const wfs = 'service=WFS&version=1.0.0&request=GetFeature&typeName=' + encodeURIComponent(name || '') + '&outputFormat=application%2Fjson';
  if (geoserver && name && service === 'wfs') {
    const url = buildAdminApiUrl('/webgis/geoserver/wfs') + '?' + wfs + '&srsName=EPSG%3A4326&layerId='
      + encodeURIComponent(id) + (info.datasourceId ? '&datasourceId=' + encodeURIComponent(info.datasourceId) : '');
    return drawing({ kind: 'geojson', data: await readGeoJson(url, true) });
  }
  if (!/^https?:\/\/[^/@\s]+(?:\/|$)/i.test(base) && !/^\/(?!\/)/.test(base)) return;
  if (service === 'wms' && name) {
    return drawing({ kind: 'wms', url: base, params: { layers: name, format: 'image/png', transparent: true, version: '1.1.1' } });
  }
  if (provider.includes('arcgis') && /featureserver/i.test(base)) {
    return drawing({ kind: 'geojson', data: await readGeoJson(base + '/query?where=1%3D1&outFields=*&returnGeometry=true&f=geojson') });
  }
  if (service === 'wmts' && !base.includes('{z}')) return;
  if (['wmts', 'tile', 'rest'].includes(service)) {
    return drawing({ kind: 'tiles', url: base.includes('{z}') ? base : base + '/tile/{z}/{y}/{x}' });
  }
  if (['geojson', 'vector', 'wfs'].includes(service)) {
    const url = service === 'wfs' ? (base.endsWith('/wfs') ? base : base + '/wfs') + '?' + wfs : base;
    return drawing({ kind: 'geojson', data: await readGeoJson(url) });
  }
}
