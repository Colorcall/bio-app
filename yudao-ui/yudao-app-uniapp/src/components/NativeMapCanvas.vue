<template>
  <view id="field-map-canvas" class="native-map" :prop="scene" :change:prop="renderer.update"></view>
</template>

<script lang="ts">
import { defineComponent, type PropType } from 'vue';
import type { MapEvent, MapScene } from '@/utils/map-view';
export default defineComponent({
  props: { scene: { type: Object as PropType<MapScene>, required: true } },
  emits: ['event'],
  methods: {
    receiveMapEvent(event: MapEvent) { this.$emit('event', event); }
  }
});
</script>

<script module="renderer" lang="renderjs">
import { createMapView } from '../utils/map-view';

// Only the map webview loads the local assets. No CDN, service token or
// native object crosses the service-to-view boundary.
let assets;
function loadAssets() {
  if (!assets) {
    assets = Promise.all(['leaflet.css', 'leaflet.js'].map(file => new Promise((resolve, reject) => {
      const css = file.endsWith('.css');
      const node = document.createElement(css ? 'link' : 'script');
      node.onload = resolve;
      node.onerror = reject;
      if (css) { node.rel = 'stylesheet'; node.href = './static/leaflet/' + file; }
      else node.src = './static/leaflet/' + file;
      document.head.appendChild(node);
    }))).catch(error => { assets = null; throw error; });
  }
  return assets;
}
const views = new WeakMap();
export default {
  methods: {
    update(scene, previous, owner) {
      if (!scene || !scene.view) return;
      // this.$el can still be Vue's comment placeholder during a prop change.
      this.$nextTick(() => this.drawScene(scene, owner));
    },
    drawScene(scene, owner) {
      const notify = event => owner.callMethod('receiveMapEvent', event);
      const host = document.getElementById('field-map-canvas');
      if (!host) return;
      let state = views.get(host);
      if (!state) {
        state = { latest: scene, instance: null };
        views.set(host, state);
        // An embedded map can be removed while the index webview stays open.
        // Release the Leaflet window listeners when the tab is unmounted as well as on page exit.
        let removal;
        const dispose = () => {
          removal?.disconnect();
          views.delete(host);
          if (state.instance) state.instance.dispose();
          window.removeEventListener('pagehide', dispose);
        };
        window.addEventListener('pagehide', dispose);
        if (typeof MutationObserver !== 'undefined') {
          removal = new MutationObserver(() => {
            if (!document.documentElement.contains(host)) dispose();
          });
          removal.observe(document.documentElement, { childList: true, subtree: true });
        }
        loadAssets().then(() => {
          if (!views.has(host)) return;
          const instance = createMapView(window.L, host, notify);
          state.instance = instance;
          instance.update(state.latest);
          instance.map.invalidateSize();
          notify({ type: 'ready' });
        }).catch(error => {
          console.warn('map-view-init ' + [error?.message || error?.type, host?.nodeName, typeof window.L, error?.stack?.slice(0, 190)].join(' | '));
          dispose();
          notify({ type: 'error', error: '地图加载失败，可重试或返回继续采集。' });
        });
      } else {
        state.latest = scene;
        if (state.instance) {
          try { state.instance.update(scene); }
          catch { notify({ type: 'error', error: '地图绘制失败，请重试。' }); }
        }
      }
    }
  }
};
</script>

<style scoped>
.native-map { position: absolute; top: 0; left: 0; height: 100%; width: 100%; z-index: 1; }
</style>
