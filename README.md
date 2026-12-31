# Route Tracker

A small Android app that records your route on Google Maps while you walk, with live distance, time and steps.

I made it as a teaching sample for Android sessions on maps and location.

## Features

- Live location tracking, with the route drawn on the map
- Distance, elapsed time and step count
- Long press to drop a pin with its coordinates
- Normal, hybrid, satellite and terrain maps, plus a custom map style

## How it works

| Class | Job |
|---|---|
| `MapsActivity` | Shows the map and the numbers, and asks for permissions |
| `LocationProvider` | Gets updates from the fused location provider every 5 seconds and skips weak GPS fixes |
| `RouteTracker` | Keeps the route and adds up the distance, with no Android UI code, so it's easy to test |
| `StepsCounter` | Reads the phone's step sensor and counts from the start of each route |

**Built with:** Kotlin, Google Maps SDK, fused location provider, Maps SDK Utils, LiveData and view binding.

## Run it

1. Create a Google Maps API key and [restrict it](https://developers.google.com/maps/api-security-best-practices) to this app's package name and signing certificate.
2. Add it to `local.properties`, which is not in git:

   ```properties
   MAPS_API_KEY=your_key
   ```

3. Build and run the app on a device or emulator with Google Play services. Steps need a real phone.

The project also builds without a key, but the map stays blank.

## Tests

```bash
./gradlew testDebugUnitTest
```

The tests cover the route and distance logic in `RouteTracker`.

## Known limits

- It tracks while the app is open. Tracking with the screen closed would need a foreground service.
- Rotating the screen ends the current route.
