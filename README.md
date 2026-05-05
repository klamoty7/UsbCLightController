# USB-C Light Controller

Aplikacja Android do sterowania oświetleniem podłączonym przez port USB-C (OTG). Obsługuje regulację jasności, stroboskop, pulsowanie oraz synchronizację światła z muzyką w czasie rzeczywistym.

## Funkcje

| Funkcja | Opis |
|---|---|
| **Sterowanie zasilaniem** | Włączanie/wyłączanie podłączonego urządzenia przez USB-C |
| **Regulacja jasności** | Płynna regulacja natężenia światła (0–100%) |
| **Stroboskop** | Efekt stroboskopowy z regulacją częstotliwości 1–50 Hz |
| **Pulsowanie** | Płynny efekt oddychania światłem (sinusoidalny) |
| **Synchronizacja z muzyką** | Analiza dźwięku z mikrofonu i sterowanie światłem w rytm muzyki |
| **Wykrywanie beatów** | Automatyczne wykrywanie uderzeń rytmicznych i flash na beat |

## Wymagania systemowe

- Android **7.0 (API 24)** lub nowszy
- Urządzenie z portem **USB-C** i obsługą **OTG (USB Host)**
- Uprawnienie `RECORD_AUDIO` dla funkcji synchronizacji z muzyką

## Architektura

Projekt stosuje wzorzec **MVVM** z Jetpack Compose:

```
app/
├── MainActivity.kt              # Główna aktywność, obsługa USB BroadcastReceiver
├── ConnectionStatus.kt          # Enum statusu połączenia
├── audio/
│   └── AudioAnalyzer.kt         # Analiza dźwięku z mikrofonu, wykrywanie beatów
├── model/
│   ├── Models.kt                # LightControlUiState, LightMode
│   └── UsbDeviceInfo.kt         # Model informacji o urządzeniu USB
├── strobe/
│   ├── StrobeController.kt      # Sterowanie stroboskopem (coroutine-based)
│   └── PulseController.kt       # Efekt pulsowania (sinusoidalny)
├── ui/
│   ├── MainScreen.kt            # Compose UI – główny ekran
│   └── theme/
│       ├── Theme.kt             # Material3 theme
│       └── Typography.kt        # Typografia
├── usb/
│   ├── UsbController.kt         # Komunikacja USB OTG (bulk/control transfer)
│   └── LightCommand.kt          # Sealed class – protokół komend USB
└── viewmodel/
    └── LightControlViewModel.kt # ViewModel, koordynacja logiki
```

## Protokół USB

Każda komenda to 4-bajtowy pakiet:

| Bajt | Zawartość |
|---|---|
| 0 | Kod komendy (CMD) |
| 1 | Wartość (VALUE) |
| 2 | Parametr (PARAM) |
| 3 | Suma kontrolna XOR (CMD ⊕ VALUE ⊕ PARAM) |

### Kody komend

| Kod | Komenda | VALUE | PARAM |
|---|---|---|---|
| `0x01` | SET_BRIGHTNESS | 0–255 | 0 |
| `0x02` | SET_STROBE | 0=off, 1=on | częstotliwość Hz |
| `0x03` | SET_POWER | 0=off, 1=on | 0 |
| `0x04` | SET_MODE | 0–3 | 0 |
| `0x05` | HEARTBEAT | 0 | 0 |

### Tryby (SET_MODE)

| Wartość | Tryb |
|---|---|
| 0 | Stałe światło |
| 1 | Stroboskop |
| 2 | Pulsowanie |
| 3 | Synchronizacja z muzyką |

## Kompilacja

### Wymagania

- **Android Studio Hedgehog** (2023.1.1) lub nowszy
- **JDK 17**
- Android SDK z API 34

### Kroki

```bash
# Klonowanie repozytorium
git clone https://github.com/TWOJ_LOGIN/UsbCLightController.git
cd UsbCLightController

# Kompilacja debug APK
./gradlew assembleDebug

# Uruchomienie testów jednostkowych
./gradlew test

# Uruchomienie testów instrumentalnych (wymaga podłączonego urządzenia/emulatora)
./gradlew connectedAndroidTest

# Instalacja na podłączonym urządzeniu
./gradlew installDebug
```

APK debug znajdziesz w: `app/build/outputs/apk/debug/app-debug.apk`

## Konfiguracja urządzenia USB

Domyślnie aplikacja akceptuje wszystkie urządzenia USB. Aby ograniczyć do konkretnego urządzenia, edytuj `app/src/main/res/xml/device_filter.xml`:

```xml
<resources>
    <!-- Konkretne urządzenie po VID i PID -->
    <usb-device vendor-id="0x1234" product-id="0x5678" />
</resources>
```

VID i PID swojego urządzenia możesz sprawdzić w logach aplikacji po podłączeniu.

## Testy

Projekt zawiera dwa poziomy testów:

**Testy jednostkowe** (`src/test/`) – uruchamiane na JVM:
- `StrobeControllerTest` – testuje timing i zarządzanie stanem stroboskopu
- `LightCommandTest` – testuje serializację komend USB i sumy kontrolne
- `AudioAnalyzerTest` – testuje konwersję dBFS i stany brzegowe
- `UsbDeviceInfoTest` – testuje model danych urządzenia USB
- `PulseControllerTest` – testuje efekt pulsowania

**Testy instrumentalne** (`src/androidTest/`) – uruchamiane na urządzeniu/emulatorze:
- `MainActivityTest` – weryfikuje renderowanie głównego ekranu
- `MainScreenTest` – testuje interakcje UI i callbacki

## Uprawnienia

```xml
<uses-feature android:name="android.hardware.usb.host" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
```

## Licencja

MIT License – szczegóły w pliku [LICENSE](LICENSE).
