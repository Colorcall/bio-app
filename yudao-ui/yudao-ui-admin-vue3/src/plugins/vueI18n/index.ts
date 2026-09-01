import type { App } from 'vue'
import { createI18n } from 'vue-i18n'
import { useLocaleStoreWithOut } from '@/store/modules/locale'
import type { I18n, I18nOptions } from 'vue-i18n'
import { setHtmlPageLang } from './helper'

export let i18n: ReturnType<typeof createI18n>

const createI18nOptions = async (): Promise<I18nOptions> => {
  const localeStore = useLocaleStoreWithOut()
  const locale = localeStore.getCurrentLocale
  const localeMap = localeStore.getLocaleMap
  
  // Always ensure we have zh-CN loaded to prevent missing translations
  let zhCNMessage = {}
  let enMessage = {}
  let currentLangMessage = {}
  
  // Always load Chinese (default) translations first
  try {
    console.log('Loading base zh-CN locale')
    // First load zh-CN as baseline
    const zhCNLocal = await import(/* @vite-ignore */ '../../locales/zh-CN')
    zhCNMessage = zhCNLocal.default ?? {}
    
    // Then try to load English as well
    const enLocal = await import(/* @vite-ignore */ '../../locales/en')
    enMessage = enLocal.default ?? {}
  } catch (error) {
    console.error('Failed to load base locales', error)
  }
  
  // Make sure we have a valid locale.lang value before trying to import
  let lang = 'zh-CN'  // Default fallback
  if (locale && typeof locale.lang === 'string') {
    lang = locale.lang
  }
  
  // Try to load the user's preferred language if different from zh-CN
  if (lang !== 'zh-CN' && lang !== 'en') {
    try {
      console.log(`Importing additional locale: ${lang}`)
      const currentLocal = await import(/* @vite-ignore */ `../../locales/${lang}`)
      currentLangMessage = currentLocal.default ?? {}
    } catch (error) {
      console.error(`Failed to load locale: ${lang}`, error)
    }
  } else if (lang === 'en') {
    currentLangMessage = enMessage
  } else {
    currentLangMessage = zhCNMessage
  }

  setHtmlPageLang(locale.lang)

  localeStore.setCurrentLocale({
    lang: locale.lang
    // elLocale: elLocal
  })

  // Create messages object with all loaded languages
  const messages = {
    'zh-CN': zhCNMessage,
    'en': enMessage
  }
  
  // Add current language if it's different
  if (lang !== 'zh-CN' && lang !== 'en') {
    messages[lang] = currentLangMessage
  }

  console.log('i18n initialized with languages:', Object.keys(messages))

  return {
    legacy: false,
    locale: locale.lang,
    fallbackLocale: 'zh-CN', // Always fall back to Chinese
    messages: messages,
    availableLocales: localeMap.map((v) => v.lang),
    sync: true,
    silentTranslationWarn: false, // Show warnings for missing translations during development
    missingWarn: true,            // Show warnings for missing translations during development
    silentFallbackWarn: false     // Show fallback warnings
  }
}

export const setupI18n = async (app: App<Element>) => {
  const options = await createI18nOptions()
  i18n = createI18n(options) as I18n
  app.use(i18n)
}
