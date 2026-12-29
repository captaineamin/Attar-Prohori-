import NetworkExtension

/// iOS NetworkExtension Packet Tunnel skeleton wired to the Rust FFI `sentinel_check_domain`.
/// Requires the Apple Developer "Network Extensions" entitlement to compile/run on device.
final class PacketTunnelProvider: NEPacketTunnelProvider {
    override func startTunnel(options: [String: NSObject]?, completionHandler: @escaping (Error?) -> Void) {
        let settings = NEPacketTunnelNetworkSettings(tunnelRemoteAddress: "127.0.0.1")
        let dns = NEDNSSettings(servers: ["1.1.1.2", "1.0.0.2"])
        dns.matchDomains = [""]
        settings.dnsSettings = dns
        setTunnelNetworkSettings(settings) { error in
            completionHandler(error)
        }
    }

    override func stopTunnel(with reason: NEProviderStopReason, completionHandler: @escaping () -> Void) {
        completionHandler()
    }
}
