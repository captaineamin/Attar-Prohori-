# macOS Native Bridge (Endpoint Security & pfctl)

- **Network Filter**: `NEFilterDataProvider` / `pfctl` routes DNS queries through `sentinel_check_domain`.
- **Process Telemetry**: Endpoint Security Framework (`es_new_client`) monitors suspicious shell spawns and background uploads.
- **Hardening**: Keep Gatekeeper, FileVault full-disk encryption, and XProtect active.
