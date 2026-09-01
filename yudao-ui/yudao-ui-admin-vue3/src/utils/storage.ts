/**
 * Storage utility wrapper
 * This provides a simple storage implementation without external dependencies
 */

// We'll use a simple storage implementation instead of relying on external libraries

// Simple localStorage wrapper with basic functionality 
// (as fallback if WebStorageCache fails to load)
class BasicStorage {
  storage: Storage

  constructor(type = 'localStorage') {
    this.storage = type === 'localStorage' ? localStorage : sessionStorage
  }

  get(key: string) {
    const value = this.storage.getItem(key)
    if (value) {
      try {
        return JSON.parse(value)
      } catch (e) {
        return value
      }
    }
    return null
  }

  set(key: string, value: any, _exp?: number) {
    // exp parameter is unused in basic implementation but kept for API compatibility
    if (typeof value === 'object') {
      this.storage.setItem(key, JSON.stringify(value))
    } else {
      this.storage.setItem(key, value)
    }
  }

  delete(key: string) {
    this.storage.removeItem(key)
  }

  clear() {
    this.storage.clear()
  }
}

/**
 * Create a storage instance
 * @param type 'localStorage' or 'sessionStorage'
 * @returns Storage instance
 */
export function createStorage(type = 'localStorage') {
  // Always use our basic storage implementation for reliability
  return new BasicStorage(type)
}
