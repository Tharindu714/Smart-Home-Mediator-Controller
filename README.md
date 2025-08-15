# 🏠 Smart Home — Mediator Controller

<p align="center">
  <img width="1366" height="728" alt="image" src="https://github.com/user-attachments/assets/f52151d0-3bfb-4b8a-b1ea-afc4e618fef3" />
</p>

**Repository:** `https://github.com/Tharindu714/Smart-Home-Mediator-Controller.git`

> A colourful Java Swing demo that demonstrates the **Mediator** design pattern (Central Hub) for smart home devices. Devices (lights, thermostat, cameras, notifiers) never talk to each other directly — they communicate through a central Hub which coordinates events like `MOTION_DETECTED`, `NIGHT_MODE`, `AWAY_MODE`, and system commands (`ALL_OFF`).

---

## ✨ Highlights

* 🧩 **Mediator pattern**: `CentralHub` brokers all interactions and subscriptions between devices.
* 🔌 **Plug & play devices**: Add/remove devices (Light, Thermostat, Camera, Notifier) at runtime without changing device-to-device code.
* 🎛️ **Interactive GUI**: register devices, simulate motion, toggle modes, view live device states and event logs.
* 🛡️ **Anti-patterns considered**: avoids direct device coupling, enforces single coordination point, keeps shared state safe (devices expose immutable view of their state), and favors event subscription model.

---

## 🚀 Features

* Register/unregister devices dynamically from the UI.
* Devices subscribe to event types (e.g., `MOTION_DETECTED`) — Hub dispatches events only to subscribers.
* Simulate camera motion; hub tells lights, thermostat and notifier to react.
* Live device state panel and event log.

---

## 🛠️ Build & Run

Requires **Java 8+**.

```bash
# from repo root
javac SmartHome_Mediator_GUI.java
java SmartHome_Mediator_GUI
```

The app opens a colourful Smart Home dashboard GUI. The console also prints hub & device logs for debugging.

---

## 🧭 Design Overview

**Core components**

* `Hub` (interface) — mediator contract (register, subscribe, publishEvent).
* `CentralHub` — concrete mediator that manages subscribers and routes events.
* `Device` (interface) — device contract (`onEvent`, `sendEvent`, `getState`).
* `AbstractDevice` — base class for concrete devices.
* `LightDevice`, `ThermostatDevice`, `CameraDevice`, `NotificationDevice` — concrete devices that react to events via the Hub.
* `SmartHomeFrame` — Swing UI that ties devices and hub together.
* `Header` — attractive header component (used in UI).

**Event flow**

1. A device (e.g., `CameraDevice`) calls `sendEvent("MOTION_DETECTED", data)` on the hub.
2. `CentralHub` looks up subscribers for `MOTION_DETECTED` and calls `onEvent(...)` on them (except the source by default).
3. Each subscriber updates its internal state (e.g., `LightDevice.turnOn()`), and the UI refreshes to show the new state.

---

## ✅ Anti-patterns avoided (rules applied)

* ❌ **No direct device-to-device calls** — all communication via `CentralHub`.
* ✅ **Single responsibility** — hub coordinates; devices implement behavior only.
* ✅ **Immutable-ish state exposure** — `getState()` returns unmodifiable maps to prevent external mutation.
* ⚠️ **Cache & concurrency caution** — `CentralHub` uses simple synchronized methods in demo; in production consider thread-safe, non-blocking patterns and proper logging.

---

## 📐 UML (PlantUML)

Paste this into [https://www.plantuml.com/plantuml](https://www.plantuml.com/plantuml) to render diagrams.

### Class Diagram

<p align="center">
  <img width="505" height="603" alt="image" src="https://github.com/user-attachments/assets/3cfc2f8d-e9ed-4945-bc2e-93ba657cb7d7" />
</p>

### Sequence Diagram (Motion Event)

<p align="center">
  <img width="1270" height="509" alt="image" src="https://github.com/user-attachments/assets/d96ee2d4-9553-4f48-9920-30d18ec876f5" />
</p>


---

## 📸 Scenario Screenshot

<p align="center">
  <img width="973" height="310" alt="image" src="https://github.com/user-attachments/assets/a65bf7ad-6ece-4881-9623-38449d817731" />
</p>

---

## 🧪 Quick demo steps

1. Launch the app.
2. The default UI registers a Living Room Light, Main Thermostat, Front Door Camera and Phone Notifier.
3. Click **Simulate Motion (Camera)**: watch lights turn on, thermostat adjust and notification appear in log.
4. Add more devices using the left panel and subscribe them to events as desired.

---

## 🔧 Production Notes & Extensions

* Use `ConcurrentHashMap` and non-blocking queues for large-scale deployments.
* Add persistence for device configurations and subscription lists.
* Add authentication & secure channels (MQTT/TLS) for real devices.
* Consider event filtering, priority, throttling and retries in the Hub to avoid event storms.

---

## 📮 Contribution

Fork, add devices or features (scheduling, rules engine, remote devices), and open PRs. Include tests and brief memory/perf notes for larger loads.

---

## 📝 License

MIT — reuse and adapt freely.

---

Made with ❤️ — Tharindu's Smart Home Mediator Controller demo.
