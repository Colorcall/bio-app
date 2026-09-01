import { useCssVar } from '@vueuse/core'
import { nextTick, unref } from 'vue'
import type { NProgressOptions } from 'nprogress'

// Declare global extensions for TypeScript
declare global {
  interface Window {
    NProgressLib?: any;
    WebStorageCacheLib?: any;
  }
}

// Wait for the global NProgress library to be available
let NProgress: any
let activeCount = 0

// Get NProgress from global scope or fallback to a simple implementation
const getNProgress = () => {
  // If we already have a reference, use it
  if (NProgress) return NProgress
  
  // Try to get the global instance
  if (window.NProgressLib) {
    NProgress = window.NProgressLib
    return NProgress
  }
  
  // Fallback to a simple implementation if library isn't available
  NProgress = {
    start: () => console.log('NProgress start'),
    done: () => console.log('NProgress done'),
    configure: () => console.log('NProgress configure')
  }
  return NProgress
}

// Type for element reference
type ElRef = HTMLElement & {
  style: CSSStyleDeclaration
}

const primaryColor = useCssVar('--el-color-primary', document.documentElement)

export const useNProgress = () => {
  // Safely configure NProgress
  try {
    // Get NProgress instance and ensure it's properly loaded before using it
    const np = getNProgress()
    if (np && typeof np.configure === 'function') {
      np.configure({ showSpinner: false } as NProgressOptions)
    }
  } catch (error) {
    console.error('Failed to configure NProgress:', error)
  }

  const initColor = async () => {
    await nextTick()
    // Wait to ensure DOM is ready
    setTimeout(() => {
      try {
        const bar = document.getElementById('nprogress')?.getElementsByClassName('bar')[0] as ElRef
        if (bar) {
          bar.style.background = unref(primaryColor.value)
        }
      } catch (error) {
        console.error('Failed to set NProgress color:', error)
      }
    }, 100)
  }

  // Initialize after DOM is mounted
  nextTick(() => {
    initColor()
  })

  const start = () => {
    const np = getNProgress()
    // Only start when transitioning from idle to active
    if (activeCount === 0) {
      np.start()
    }
    activeCount++
  }

  const done = () => {
    const np = getNProgress()
    // Decrement and only finish when last operation completes
    if (activeCount > 0) activeCount--
    if (activeCount === 0) {
      np.done()
    }
  }

  return {
    start,
    done
  }
}
