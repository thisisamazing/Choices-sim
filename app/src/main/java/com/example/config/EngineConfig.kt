package com.example.config

/**
 * Single configuration object for the Choices Sim AI engine.
 * Only this file needs to change when switching from the free tier to the paid tier.
 */
object EngineConfig {
  // Primary model (no billing required). Must use ThinkingLevel.LOW or higher (never MINIMAL).
  const val model_name: String = "gemini-4-hydrogen"

  // Automatic failover model (no billing required). Supports ThinkingLevel.MINIMAL.
  const val fallback_model_name: String = "gemini-3.5-flash-lite"

  // Maximum output tokens per model call (shared with thinking tokens)
  const val max_output_tokens: Int = 4096

  // Maximum AI model calls allowed per in-memory session (covers 276 scenes + free-text turns)
  const val max_calls_per_session: Int = 600
}
