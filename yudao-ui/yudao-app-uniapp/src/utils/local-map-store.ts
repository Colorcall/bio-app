import type { SpatialDataset } from './spatial-import';

export interface SavedMapLayer extends SpatialDataset {
  id: string;
  owner: string;
  visible: boolean;
  color: string;
}

async function database(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open('biodiversity-local-map', 1);
    request.onupgradeneeded = () => request.result.createObjectStore('layers', { keyPath: 'id' });
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
    request.onblocked = () => reject(new Error('本地存储被其他窗口占用'));
  });
}

export async function readLocalLayers(owner: string): Promise<SavedMapLayer[]> {
  const db = await database();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('layers', 'readonly');
    const request = tx.objectStore('layers').getAll();
    tx.oncomplete = () => { db.close(); resolve(request.result.filter((layer: SavedMapLayer) => layer.owner === owner)); };
    tx.onabort = tx.onerror = () => { db.close(); reject(tx.error); };
  });
}

export async function writeLocalLayer(layer: SavedMapLayer | string): Promise<void> {
  const db = await database();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('layers', 'readwrite');
    const store = tx.objectStore('layers');
    if (typeof layer === 'string') store.delete(layer);
    else store.put(JSON.parse(JSON.stringify(layer)));
    tx.oncomplete = () => { db.close(); resolve(); };
    tx.onabort = tx.onerror = () => { db.close(); reject(tx.error); };
  });
}
