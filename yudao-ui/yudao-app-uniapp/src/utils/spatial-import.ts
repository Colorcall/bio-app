import { unzipSync, strFromU8 } from 'fflate';
import { kml } from '@tmcw/togeojson';
import shp from 'shpjs';
import proj4 from 'proj4';
import type { Feature, FeatureCollection, Geometry } from 'geojson';

export interface SpatialDataset {
  name: string;
  format: 'SHP' | 'KML';
  sourceCrs: string;
  sourceWkt?: string;
  data: FeatureCollection;
  count: number;
  types: string;
  fields: string[];
  bounds: [number, number, number, number];
  warning: string;
}

export const MAX_FILE_SIZE = 20 * 1024 * 1024;
const MAX_EXPANDED_SIZE = 60 * 1024 * 1024;
const MAX_FEATURES = 10000;
const MAX_VERTICES = 200000;

function describe(data: FeatureCollection<Geometry | null>, metadata: Omit<SpatialDataset, 'data' | 'count' | 'types' | 'fields' | 'bounds'>): SpatialDataset {
  if (!Array.isArray(data.features)) throw new Error('文件中未找到有效的空间要素。');
  if (data.features.length > MAX_FEATURES) throw new Error('单个图层最多支持 10000 个要素，请拆分文件后导入。');
  const types = new Set<string>();
  const fields = new Set<string>();
  const bounds: SpatialDataset['bounds'] = [Infinity, Infinity, -Infinity, -Infinity];
  let vertices = 0;
  const position = (value: number[]) => {
    if (!Array.isArray(value) || !Number.isFinite(value[0]) || !Number.isFinite(value[1]) || Math.abs(value[0]) > 180 || Math.abs(value[1]) > 90) {
      throw new Error('坐标转换后超出经纬度范围，请检查文件的原始坐标系。');
    }
    if (++vertices > MAX_VERTICES) throw new Error('图层顶点超过 200000 个，请简化数据后导入。');
    bounds[0] = Math.min(bounds[0], value[0]); bounds[1] = Math.min(bounds[1], value[1]);
    bounds[2] = Math.max(bounds[2], value[0]); bounds[3] = Math.max(bounds[3], value[1]);
  };
  const line = (values: number[][], ring = false) => {
    if (values.length < (ring ? 4 : 2)) throw new Error('文件包含不完整的线或多边形。');
    values.forEach(position);
    if (ring && (values[0][0] !== values[values.length - 1][0] || values[0][1] !== values[values.length - 1][1])) throw new Error('文件包含未闭合的多边形，请修复后导入。');
  };
  const geometry = (item: Geometry) => {
    switch (item.type) {
      case 'Point': types.add('点'); position(item.coordinates); break;
      case 'MultiPoint': types.add('点'); item.coordinates.forEach(position); break;
      case 'LineString': types.add('线'); line(item.coordinates); break;
      case 'MultiLineString': types.add('线'); item.coordinates.forEach(points => line(points)); break;
      case 'Polygon': types.add('面'); item.coordinates.forEach(points => line(points, true)); break;
      case 'MultiPolygon': types.add('面'); item.coordinates.forEach(rings => rings.forEach(points => line(points, true))); break;
      case 'GeometryCollection': item.geometries.forEach(geometry); break;
      default: throw new Error('文件包含暂不支持的空间类型。');
    }
  };
  const valid = data.features.filter((feature): feature is Feature<Geometry> => feature.geometry !== null);
  for (const feature of valid) {
    geometry(feature.geometry!);
    Object.keys(feature.properties || {}).forEach(key => fields.add(key));
  }
  if (!valid.length || !vertices) throw new Error('文件中没有可显示的点、线或面。');
  const skipped = data.features.length - valid.length;
  return {
    ...metadata, data: { type: 'FeatureCollection', features: valid }, count: valid.length,
    types: [...types].join('、'), fields: [...fields], bounds,
    warning: [metadata.warning, skipped ? `已忽略 ${skipped} 条无几何记录。` : ''].filter(Boolean).join(' ')
  };
}

export async function parseSpatialFile(file: File): Promise<SpatialDataset[]> {
  if (!file.size) throw new Error('文件为空，请重新选择。');
  if (file.size > MAX_FILE_SIZE) throw new Error('文件不能超过 20 MB，请拆分后导入。');
  if (/\.kml$/i.test(file.name)) {
    const text = await file.text();
    if (/<!DOCTYPE|<!ENTITY/i.test(text)) throw new Error('不支持含外部实体声明的 KML，请重新导出标准 KML。');
    const xml = new DOMParser().parseFromString(text, 'application/xml');
    if (xml.querySelector('parsererror') || xml.documentElement.localName !== 'kml') throw new Error('KML 格式错误，无法读取。');
    const unsupported = xml.getElementsByTagNameNS('*', 'NetworkLink').length + xml.getElementsByTagNameNS('*', 'GroundOverlay').length;
    return [describe(kml(xml), {
      name: file.name.replace(/\.kml$/i, ''), format: 'KML', sourceCrs: 'WGS84（EPSG:4326）',
      warning: unsupported ? '仅显示文件内的点、线、面；网络链接和影像叠加不导入。' : ''
    })];
  }
  if (!/\.zip$/i.test(file.name)) throw new Error('请选择 SHP 的 ZIP 压缩包或 .kml 文件。');
  let expanded = 0;
  const files = unzipSync(new Uint8Array(await file.arrayBuffer()), {
    filter: entry => {
      if (entry.name.startsWith('__MACOSX/') || !/\.(shp|shx|dbf|prj|cpg)$/i.test(entry.name)) return false;
      expanded += entry.originalSize;
      if (expanded > MAX_EXPANDED_SIZE) throw new Error('解压后的空间数据超过 60 MB，请拆分压缩包。');
      return true;
    }
  });
  const entries: Record<string, Uint8Array> = Object.create(null);
  for (const [name, content] of Object.entries(files)) {
    const key = name.toLowerCase();
    if (entries[key]) throw new Error('压缩包存在重名文件，请整理后重新导入。');
    entries[key] = content;
  }
  const names = Object.keys(entries).filter(name => name.endsWith('.shp'));
  if (!names.length) throw new Error('ZIP 中未找到 .shp 文件。');
  if (names.length > 10) throw new Error('每个 ZIP 最多支持 10 组 SHP 文件，请拆分后导入。');
  const result: SpatialDataset[] = [];
  for (const filename of names) {
    const base = filename.slice(0, -4);
    const name = base.split('/').pop()!;
    const missing = ['shx', 'dbf', 'prj'].filter(ext => !entries[`${base}.${ext}`]?.length);
    if (missing.length) throw new Error(`${name} 缺少 ${missing.map(ext => '.' + ext).join('、')}，请将同名配套文件一起压缩。`);
    if (entries[filename].length < 100 || entries[`${base}.shx`].length < 100) throw new Error(`${name} 的 SHP/SHX 文件不完整。`);
    const wkt = strFromU8(entries[`${base}.prj`]).replace(/^\uFEFF/, '').trim();
    // shpjs 会吞掉无法解析的投影并按经纬度处理；先校验，防止静默错位。
    try { proj4(wkt); } catch { throw new Error(`${name} 的 PRJ 坐标系无法识别，请重新导出完整投影定义。`); }
    const data = await shp({ shp: entries[filename], dbf: entries[`${base}.dbf`], prj: wkt, cpg: entries[`${base}.cpg`] });
    const crsName = wkt.match(/(?:PROJCS|GEOGCS|PROJCRS|GEOGCRS)\s*\[\s*"([^"]+)"/i)?.[1] || 'PRJ 定义坐标系';
    result.push(describe(data, { name, format: 'SHP', sourceCrs: crsName, sourceWkt: wkt, warning: '' }));
  }
  if (result.reduce((sum, dataset) => sum + dataset.count, 0) > MAX_FEATURES) throw new Error('压缩包的总要素超过 10000 个，请拆分后导入。');
  return result;
}
