import 'vue';

// Bound by the app-vue compiler in the view layer.
declare module 'vue' {
  interface ComponentCustomProperties {
    fieldBinding: { attach: (...args: unknown[]) => void };
    renderer: { update: (...args: unknown[]) => void };
  }
}
