# Raitha-Bharosa Hub

Compose-first Android starter for an agriculture assistant app using MVVM, Room, and mockable weather data.

## Included

- Room entities for `FarmerProfile` and `SoilDataLog`
- `DataGenerator` simulation for soil moisture and N-P-K values
- MVVM repositories and view models
- Jetpack Compose onboarding, dashboard, input center, action plan, and history screens
- English and Kannada string resources
- Retrofit-based OpenWeather service with automatic mock fallback when no API key is set

## Weather API key

Add this to your global or project Gradle properties when you are ready to use live weather:

```properties
OPEN_WEATHER_API_KEY=your_api_key_here
```

If the key is missing, the dashboard keeps working with local mock weather data.

## Suggested next phases

- Add Firebase Phone Auth and Firestore repositories beside the Room layer
- Add Fused Location support and reverse geocoding for live field location
- Add a Gemini-backed Krishi AI screen and connect it from a dashboard FAB

## Note

This workspace started empty, so the project scaffold was created from scratch here. Gradle wrapper files were not present in the original workspace, so you may want Android Studio to generate or re-sync wrapper metadata on first open.
