/**
 * RAG (Retrieval-Augmented Generation) Constants
 *
 * Centralized configuration for RAG search and processing
 */

export const RAG_CONSTANTS = {
  // Search configuration
  SEARCH: {
    DEFAULT_TOP_K: 5,
    DEFAULT_SCORE_THRESHOLD: 0.3,
    MAX_CONTENT_LENGTH: 10000,
    MIN_QUERY_LENGTH: 1,
    MAX_QUERY_LENGTH: 2000,
  },

  // Display configuration
  DISPLAY: {
    MAX_PREVIEW_LENGTH: 200,
    RESULTS_PER_PAGE: 50,
    CHUNK_TRUNCATE_SUFFIX: '...',
  },

  // Score display precision
  SCORE: {
    HIGH_PRECISION_THRESHOLD: 0.01,
    DEFAULT_DECIMAL_PLACES: 2,
    HIGH_PRECISION_DECIMAL_PLACES: 3,
  },

  // Validation
  VALIDATION: {
    MAX_KB_NAME_LENGTH: 200,
    MAX_SOURCE_LENGTH: 500,
    MIN_SCORE: 0.0,
    MAX_SCORE: 1.0,
  }
} as const

export type RagConstants = typeof RAG_CONSTANTS
