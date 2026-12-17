<template>
  <!-- #ifdef APP-PLUS -->
  <textarea v-if="multiline" :id="fieldId" :value="editing ? initialValue : modelValue" @focus="focusField" @blur="blurField" :prop="fieldId" :change:prop="fieldBinding.attach" @input="input" />
  <input v-else :id="fieldId" :value="editing ? initialValue : modelValue" @focus="focusField" @blur="blurField" :prop="fieldId" :change:prop="fieldBinding.attach" @input="input" />
  <!-- #endif -->
  <!-- #ifndef APP-PLUS -->
  <textarea v-if="multiline" :value="modelValue" @input="input" />
  <input v-else :value="modelValue" @input="input" />
  <!-- #endif -->
</template>

<script lang="ts">
import { defineComponent } from 'vue';
let sequence = 0;
export default defineComponent({
  props: {
    modelValue: { type: [String, Number], default: '' },
    multiline: Boolean
  },
  emits: ['update:modelValue'],
  data: () => ({
    fieldId: 'survey-field-' + ++sequence,
    editing: false,
    initialValue: '' as string | number,
    direct: false
  }),
  methods: {
    // Keep a stable value prop while the native editor has focus. Echoing
    // an earlier character from the logic layer can rewind a fast keyboard.
    focusField() {
      this.initialValue = this.modelValue;
      this.editing = true;
    },
    blurField(event: FocusEvent | { detail?: { value?: string } }) {
      const text = typeof event.detail === 'object' ? event.detail?.value : undefined;
      if (typeof text === 'string') this.acceptInput(text);
      this.editing = false;
    },
    committed(value: string) {
      this.direct = true;
      this.acceptInput(value);
    },
    input(event: Event | { detail: { value: string } }) {
      if (!this.direct && 'detail' in event) {
        this.acceptInput(event.detail.value);
      }
    },
    acceptInput(value: string) {
      if (typeof value === 'string' && value !== this.modelValue) this.$emit('update:modelValue', value);
    }
  }
});
</script>

<!-- #ifdef APP-PLUS -->
<script module="fieldBinding" lang="renderjs">
// App-vue coalesces normal input callbacks for about 100 ms. Forward the
// committed text of this field only, before the page can be terminated.
// Keep the platform listener as a fallback for alternative native controls.
export default {
  methods: {
    attach(id, _old, owner) {
      this.$nextTick(() => {
        const root = document.getElementById(id);
        if (!root || this._fieldRoot === root) return;
        if (this._dispose) this._dispose();
        this._fieldRoot = root;
        const notify = event => {
          const el = event.target;
          if (!el || event.isComposing || el.disabled || el.readOnly) return;
          Promise.resolve().then(() => {
            if (this._fieldRoot === root && root.contains(el)) owner.callMethod('committed', el.value);
          });
        };
        root.addEventListener('input', notify, true);
        root.addEventListener('compositionend', notify, true);
        this._dispose = () => {
          root.removeEventListener('input', notify, true);
          root.removeEventListener('compositionend', notify, true);
        };
      });
    }
  },
  beforeUnmount() {
    this._fieldRoot = undefined;
    if (this._dispose) this._dispose();
  }
};
</script>
<!-- #endif -->
