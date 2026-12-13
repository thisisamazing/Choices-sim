package com.example.config

/**
 * Single configuration object for the Choices Sim AI engine.
 * Only this file needs to change when switching from the free tier to the paid tier.
 */
object EngineConfig {
  // Free-tier default: "gemini-3.8-flash" (no billing required).
  // Paid-tier example: "gemini-4-argon"
  const val model_name: String = "gemini-3.8-flash"

  // Maximum output tokens per model call
  const val max_output_tokens: Int = 900

  // Maximum AI model calls allowed per in-memory session
  const val max_calls_per_session: Int = 20
}
