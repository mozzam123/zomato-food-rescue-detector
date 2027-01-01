# Zomato Food Rescue Detector

An Android app that watches for Zomato **Food Rescue** deals (cancelled orders resold at a discount) and sends you a notification.

> Unofficial side project. Not affiliated with or endorsed by Zomato.

## Status

Work in progress. Detection has been built against a test screen and still needs validation against real Food Rescue offers.

## How it works

```mermaid
flowchart TD
    A[Zomato app screen] --> B[Accessibility Service]
    B --> C[Food Rescue Detector]
    C --> D[Offer Deduper]
    D --> E[Offer Notifier]
    E --> F[Android notification]
```

| Component | Role |
|---|---|
| `ZomatoAccessibilityService` | Reads the text on screen and coordinates the flow |
| `FoodRescueDetector` | Matches keywords and extracts offer details |
| `OfferDeduper` | Suppresses repeat alerts, with entries that expire |
| `OfferNotifier` | Common interface for alert channels |
| `FoodRescueTestActivity` | Fake offer screen for testing |

## Getting started

**Requirements:** Android Studio and an Android device with USB debugging enabled.

1. Clone the repo and open it in Android Studio.
2. Run the app on your device.
3. Allow notifications when asked.
4. Enable the app under **Settings → Accessibility**. If Android blocks this for a sideloaded app, allow restricted settings from the app's info page.

## Testing without a real offer

```bash
adb shell am start -n com.mozzam.zomatouidetector/.FoodRescueTestActivity
```

## Limitations

- Offers are detected only while Zomato is open and visible on screen.
- Keywords are in English, so a change in Zomato's wording can break detection.
- Seen offers are kept in memory and reset when the service restarts.

## Privacy

The app reads screen text from Zomato and from its own test screen. Avoid sharing logs or screen dumps without removing personal details such as addresses.

## Roadmap

- [ ] Validate against real Food Rescue offers
- [ ] Detect offers from Zomato's push notifications
- [ ] Add Telegram and email alerts

## Disclaimer

For personal and educational use. Check Zomato's terms of service before using it.
