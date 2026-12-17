// This module runs only in H5 or inside the App webview. Keep imports
// type-only so no part of Leaflet can be evaluated by the native JS service.
import type * as Leaflet from 'leaflet';

type Pair = [number, number];
export interface SurveyDrawing {
  id: string;
  points: Pair[];
  labels: string[];
  color: string;
}

export interface OverlayDrawing {
  id: string;
  revision: number;
  visible: boolean;
  kind: 'tiles' | 'wms' | 'geojson';
  url?: string;
  params?: Record<string, string | number | boolean>;
  data?: any;
}

export interface MapScene {
  base: { type: string; version: number };
  view: { points: Pair[]; zoom?: number; version: number };
  user: { lat: number; lng: number; accuracy?: number } | null;
  overlays: OverlayDrawing[];
  surveys: { items: SurveyDrawing[]; visible: boolean; version: number };
}
export interface MapEvent {
  type: 'ready' | 'error' | 'tiles' | 'overlay' | 'select';
  id?: string;
  error?: string;
  loading?: boolean;
  reduced?: boolean;
}

function baseSource(type: string) {
  if (type === 'satellite' || type === 'terrain') {
    const service = type === 'satellite' ? 'World_Imagery' : 'World_Topo_Map';
    return { url: `https://server.arcgisonline.com/ArcGIS/rest/services/${service}/MapServer/tile/{z}/{y}/{x}?blankTile=false`, attribution: 'Tiles © Esri' };
  }
  return { url: 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', attribution: '© OpenStreetMap contributors' };
}

export function createMapView(L: typeof Leaflet, host: HTMLElement, emit: (event: MapEvent) => void) {
  const map = L.map(host, { zoomAnimation: false, zoomControl: true, attributionControl: true });
  map.zoomControl.setPosition('bottomleft');
  L.control.scale({ imperial: false, position: 'bottomleft' }).addTo(map);
  const managed = new Map<string, { revision: number; layer: Leaflet.Layer }>();
  const survey = L.featureGroup().addTo(map);
  const location = L.featureGroup().addTo(map);
  let base: Leaflet.TileLayer | undefined, timer: ReturnType<typeof setTimeout> | undefined;
  let viewVersion = -1, baseVersion = -1, surveyVersion = -1, lastLocation = '', closed = false;

  function setBase(type: string, nativeLimit = 19) {
    if (base) { base.remove(); base.off(); }
    clearTimeout(timer);
    const source = baseSource(type);
    const tiles = L.tileLayer(source.url, { maxZoom: 19, maxNativeZoom: nativeLimit, attribution: source.attribution });
    let loaded = 0, failed = 0;
    tiles.on('loading', () => {
      loaded = failed = 0;
      emit({ type: 'tiles', loading: true });
      clearTimeout(timer);
      timer = setTimeout(() => {
        if (!closed && base === tiles) emit({ type: 'tiles', error: '底图加载超时，请检查网络或切换底图。' });
      }, 15000);
    });
    tiles.on('tileload', () => { loaded++; });
    tiles.on('tileerror', () => { failed++; });
    tiles.on('load', () => {
      clearTimeout(timer);
      if (closed || base !== tiles) return;
      // Some regions advertise high zoom levels but serve a placeholder image.
      // Retry a single coarser level without changing map scale or marker positions.
      if (failed && !loaded && (type === 'satellite' || type === 'terrain') && map.getZoom() > 14 && nativeLimit > 14) {
        Promise.resolve().then(() => { if (!closed && base === tiles) setBase(type, 14); });
        return;
      }
      emit({ type: 'tiles', reduced: nativeLimit < 19 && map.getZoom() > nativeLimit, error: failed ? (loaded ? '部分地图未能加载，请重试或切换底图。' : '底图加载失败，请检查网络或切换底图。') : '' });
    });
    base = tiles;
    tiles.addTo(map);
    tiles.bringToBack();
  }

  function makeLayer(d: OverlayDrawing) {
    if (d.kind === 'geojson') {
      return L.geoJSON(d.data, { pointToLayer: (_feature, point) => L.circleMarker(point, { radius: 6 }) });
    }
    const layer = d.kind === 'wms'
      ? L.tileLayer.wms(d.url!, { crs: L.CRS.EPSG3857, ...d.params })
      : L.tileLayer(d.url!, { maxZoom: 19 });
    layer.on('tileerror', () => emit({ type: 'overlay', id: d.id, error: '图层读取失败，请刷新重试' }));
    layer.on('tileload', () => emit({ type: 'overlay', id: d.id }));
    return layer;
  }

  function updateOverlays(list: OverlayDrawing[]) {
    const wanted = new Set(list.map(row => row.id));
    managed.forEach(({ layer }, id) => {
      if (!wanted.has(id)) { layer.remove(); layer.off(); managed.delete(id); }
    });
    list.forEach(row => {
      try {
        let current = managed.get(row.id);
        if (!current || current.revision !== row.revision) {
          const layer = makeLayer(row);
          current?.layer.remove();
          current?.layer.off();
          current = { layer, revision: row.revision };
          managed.set(row.id, current);
        }
        if (row.visible && !map.hasLayer(current.layer)) current.layer.addTo(map);
        if (!row.visible && map.hasLayer(current.layer)) current.layer.remove();
      } catch {
        emit({ type: 'overlay', id: row.id, error: '图层内容无效，请检查数据源' });
      }
    });
  }

  function update(scene: MapScene) {
    if (closed) return;
    const { view, user, surveys } = scene;
    if (viewVersion !== view.version) {
      viewVersion = view.version;
      if (view.zoom && view.points.length) map.setView(view.points[0], view.zoom, { animate: false });
      else if (view.points.length) map.fitBounds(L.latLngBounds(view.points), { padding: [35, 110], maxZoom: 16, animate: false });
    }
    if (baseVersion !== scene.base.version) {
      baseVersion = scene.base.version;
      setBase(scene.base.type);
    }
    updateOverlays(scene.overlays);
    if (surveyVersion !== surveys.version) {
      surveyVersion = surveys.version;
      survey.clearLayers();
      for (const item of surveys.items) {
        const pick = () => emit({ type: 'select', id: item.id });
        item.points.forEach((point, i) => {
          const label = document.createElement('span');
          label.textContent = item.labels[i];
          L.circleMarker(point, { className: 'survey-point', radius: 8, color: '#fff', weight: 2,
            fillColor: item.color, fillOpacity: .95 }).bindTooltip(label, { direction: 'top' }).on('click', pick).addTo(survey);
        });
        if (item.points.length > 1) L.polyline(item.points, { className: 'survey-line', color: item.color, weight: 3 }).on('click', pick).addTo(survey);
      }
    }
    if (surveys.visible && !map.hasLayer(survey)) survey.addTo(map);
    if (!surveys.visible && map.hasLayer(survey)) survey.remove();
    if (lastLocation !== JSON.stringify(user)) {
      lastLocation = JSON.stringify(user);
      location.clearLayers();
      if (user) {
        const point: Pair = [user.lat, user.lng];
        if (user.accuracy) L.circle(point, { radius: user.accuracy, color: '#4285f4', weight: 1, fillOpacity: .12 }).addTo(location);
        L.circleMarker(point, { radius: 9, color: '#fff', weight: 3, fillColor: '#2878ed', fillOpacity: 1 })
          .bindPopup('我的位置 ' + user.lat.toFixed(6) + ', ' + user.lng.toFixed(6)).addTo(location);
      }
    }
  }

  function dispose() {
    if (closed) return;
    closed = true;
    clearTimeout(timer);
    map.remove();
    managed.clear();
  }
  return { map, update, dispose };
}
