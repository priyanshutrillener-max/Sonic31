# Sonic31

A modern 31-band Android graphic equalizer built with **Kotlin** and **Jetpack Compose**, featuring a dark minimalist UI, system-wide audio processing, and AI-assisted preset generation.

## Highlights
- **31-Band ISO Equalizer:** 20 Hz to 20 kHz sliders (-12.0 dB to +12.0 dB), bass boost, pre-amp/treble gain, and limiter toggle.
- **System-Wide & Background Audio:** `DynamicsProcessing` output mix support with a persistent foreground service.
- **Spatial Audio:** Optional toggle and intensity controls via `Spatializer` / `Virtualizer`.
- **Gemini AI Sound Assistant:** Prompt-based preset tuning returning structured JSON for all 31 bands.
- **Presets & Local Storage:** Built-in profiles plus save, rename, delete, and apply custom presets (Room or SharedPreferences).
