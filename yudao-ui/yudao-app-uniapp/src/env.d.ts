/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_APP_DEV_API_BASE_URL?: string;
  readonly VITE_APP_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}

declare const __FIELD_BUILD__: Readonly<{
  version: string;
  code: string;
  platform: string;
  revision: string;
}>;
