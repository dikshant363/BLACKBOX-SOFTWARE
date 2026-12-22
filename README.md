# BLACKBOX-WORKSPACE

Separate, organized workspace keeping the **Mac developer tool** and the **native Android application** completely decoupled.

```text
BLACKBOX-WORKSPACE/
├── blackbox-dev-studio/        # Local macOS developer tool (Node 22, 127.0.0.1 only)
├── blackbox-android/           # Genuine native Kotlin + Jetpack Compose Android app (Phase 3+)
├── blackbox-device-firmware/   # ESP32-S3 firmware workspace (future real Phase 5)
├── docs/
│   ├── architecture/
│   ├── ble-protocol/
│   └── development/
└── README.md
```

- **GitHub Remote:** `https://github.com/dikshant363/BLACKBOX-SOFTWARE` *(private; currently empty — nothing pushed automatically!)*
- **Start Dev Studio (Phase 2):**
  ```sh
  cd blackbox-dev-studio && npm start
  ```
  Then open `http://127.0.0.1:4310`.
- **Run Dev Studio Tests:**
  ```sh
  cd blackbox-dev-studio && npm test
  ```
