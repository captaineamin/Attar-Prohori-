# Windows Native Bridge (WFP & ETW Daemon)

- **Firewall Hook**: Windows Filtering Platform (`FwpmEngineOpen0` / `FwpmFilterAdd0`) intercepts outbound DNS (UDP 53) and blocked IP ranges per process.
- **Telemetry Source**: ETW (Event Tracing for Windows) `Microsoft-Windows-Kernel-Network` feeds real-time bytes uploaded/downloaded to `sentinel-core`'s `BehavioralAiEngine`.
- **Hardening**: Pair with Standard User account, Defender Controlled Folder Access, BitLocker, and Windows Sandbox.
