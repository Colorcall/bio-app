declare module 'shpjs' {
  import type { FeatureCollection } from 'geojson';
  export default function shp(input: { shp: Uint8Array; dbf: Uint8Array; prj: string; cpg?: Uint8Array }): Promise<FeatureCollection>;
}
