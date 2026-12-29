import SwiftUI
import AppKit

private enum MacBrand {
    static let name = "SOLDIER"
    static let tagline = "Protect. Focus. Learn. — Offline & Zero-Day Ready"
    static let platformsLine = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX"
    static let emerald = Color(red: 0.06, green: 0.73, blue: 0.51)
    static let deepEmerald = Color(red: 0.02, green: 0.35, blue: 0.27)
    static let gold = Color(red: 0.91, green: 0.74, blue: 0.38)
}

enum MacSidebarItem: String, CaseIterable, Identifiable {
    case dashboard = "Shield Pro Dashboard"
    case examOs = "SOLDIER Exam OS"
    case firewall = "DNS & pfctl Firewall"
    case scanner = "File & URL Sandbox"
    case privacy = "Privacy & Hardening"

    var id: String { rawValue }
    var icon: String {
        switch self {
        case .dashboard: return "shield.lefthalf.filled"
        case .examOs: return "doc.text.fill"
        case .firewall: return "network.badge.shield.half.filled"
        case .scanner: return "doc.text.magnifyingglass"
        case .privacy: return "lock.shield"
        }
    }
}

private struct MacFeatureCardInfo: Identifiable {
    let id = UUID()
    let title: String
    let badge: String
    let desc: String
    let icon: String
    let pills: [String]
}

private let macFeaturePillars: [MacFeatureCardInfo] = [
    MacFeatureCardInfo(title: "Sentinel Shield Pro & XDR", badge: "CYBERSECURITY", desc: "7-day Welford AI, Trie DNS sinkhole, file sandbox, EXIF scrubber, clipboard wipe & LAN guard.", icon: "shield.lefthalf.filled", pills: ["Zero-Day AI", "Trie DNS", "LAN Guard"]),
    MacFeatureCardInfo(title: "SOLDIER Exam OS", badge: "OFFLINE B2B", desc: "Run school, college & coaching exams offline with AutoMap, ATLE, AES-256 QR & Merit PDF.", icon: "doc.text.fill", pills: ["100% Offline", "AutoMap", "Merit PDF"]),
    MacFeatureCardInfo(title: "Shield & Self-Control", badge: "DISCIPLINE", desc: "Distraction & domain blocking, Reels guard, Visual Shield & anti-uninstall protection.", icon: "hand.raised.shield.fill", pills: ["App Block", "Reels Guard", "Lock"]),
    MacFeatureCardInfo(title: "Deep Focus & Smart Alarm", badge: "PRODUCTIVITY", desc: "Sanctuary timers, Math/QR wake-up alarms, YouTube Study Mode & screen-time analytics.", icon: "alarm.fill", pills: ["Focus Room", "Smart Alarm", "Analytics"]),
    MacFeatureCardInfo(title: "Campus, Family & Wellness", badge: "INSTITUTIONS", desc: "Campus admin policies, parental lock, night curfew, offline Hope & Motivation library.", icon: "graduationcap.fill", pills: ["Campus", "Parent Mode", "Hope Center"])
]

/// Native macOS SOLDIER + Sentinel Shield Pro UI/UX using NavigationSplitView & vibrancy materials.
/// Compile on macOS with Xcode 15+ alongside `sentinel-core` Rust static library.
struct SentinelMacAppView: View {
    enum Stage { case splash, welcome, workspace }

    @State private var stage: Stage = .splash
    @State private var selection: MacSidebarItem? = .dashboard
    @State private var lockdownActive: Bool = false
    @State private var aiRiskScore: Int = 11
    @State private var blockedDomainsCount: Int = 0
    @State private var domainQuery: String = ""
    @State private var domainResult: String = ""
    @State private var clipboardClearSeconds: Int = 0
    @State private var macChecks: Set<String> = []
    @State private var examMode: String = "Teacher Studio"

    private let macHardening: [(id: String, title: String, detail: String)] = [
        ("mac_gatekeeper", "Gatekeeper Enabled", "Allow only App Store and identified developers in Privacy & Security."),
        ("mac_filevault", "FileVault Full-Disk Encryption", "Encrypt internal SSD to protect data if the Mac is stolen."),
        ("mac_xprotect", "XProtect & Background Updates", "Keep Apple malware definitions automatically updated."),
        ("mac_esf", "Endpoint Security Daemon", "Grant Full Disk / System Extension approval for real-time process checks."),
        ("mac_pfctl", "pfctl / NEFilter Firewall", "Block outbound C2 and suspicious TLDs during Lockdown Shield.")
    ]

    var body: some View {
        ZStack {
            switch stage {
            case .splash:
                macSplashView
            case .welcome:
                macWelcomeLoginView
            case .workspace:
                macWorkspaceView
            }
        }
        .frame(minWidth: 860, minHeight: 580)
    }

    // Distraction-free splash (no mic/sound toggle, no skip, no contest badge)
    private var macSplashView: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.01, green: 0.04, blue: 0.05), Color(red: 0.03, green: 0.14, blue: 0.12)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            VStack(spacing: 16) {
                Image(systemName: "shield.lefthalf.filled")
                    .font(.system(size: 78, weight: .bold))
                    .foregroundStyle(LinearGradient(colors: [MacBrand.gold, MacBrand.emerald], startPoint: .top, endPoint: .bottom))
                Text(MacBrand.name)
                    .font(.system(size: 46, weight: .black, design: .rounded))
                    .tracking(10)
                    .foregroundStyle(.white)
                Text(MacBrand.tagline)
                    .font(.title3.weight(.medium))
                    .foregroundStyle(MacBrand.gold)
                Text(MacBrand.platformsLine)
                    .font(.caption.weight(.semibold))
                    .tracking(1.6)
                    .foregroundStyle(.white.opacity(0.55))
                    .padding(.top, 12)
            }
        }
        .onAppear {
            DispatchQueue.main.asyncAfter(deadline: .now() + 2.8) {
                withAnimation(.easeInOut(duration: 0.45)) { stage = .welcome }
            }
        }
    }

    // Responsive Two-Column Desktop Welcome / Login Feature Gallery
    private var macWelcomeLoginView: some View {
        ScrollView {
            HStack(alignment: .top, spacing: 28) {
                VStack(alignment: .leading, spacing: 14) {
                    Text(MacBrand.name)
                        .font(.system(size: 32, weight: .black, design: .rounded))
                        .tracking(4)
                    Text(MacBrand.tagline)
                        .font(.headline)
                        .foregroundStyle(MacBrand.emerald)
                    Text(MacBrand.platformsLine)
                        .font(.caption2.bold())
                        .padding(.horizontal, 12)
                        .padding(.vertical, 5)
                        .background(MacBrand.emerald.opacity(0.14), in: Capsule())
                        .foregroundStyle(MacBrand.deepEmerald)

                    Divider()

                    Text("Desktop sign-in & cloud sync activates once Developer ID & OAuth client IDs are configured.")
                        .font(.callout)
                        .foregroundStyle(.secondary)

                    Button {
                        withAnimation(.spring()) { stage = .workspace }
                    } label: {
                        Label("Enter SOLDIER Workspace", systemImage: "lock.shield.fill")
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(MacBrand.deepEmerald)
                }
                .frame(width: 300)
                .padding(24)
                .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 20))

                LazyVGrid(columns: [GridItem(.adaptive(minimum: 220), spacing: 14)], spacing: 14) {
                    ForEach(macFeaturePillars) { card in
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Image(systemName: card.icon).font(.title3).foregroundStyle(MacBrand.emerald)
                                Spacer()
                                Text(card.badge).font(.caption2.bold()).foregroundStyle(MacBrand.gold)
                            }
                            Text(card.title).font(.headline)
                            Text(card.desc).font(.caption).foregroundStyle(.secondary)
                            HStack {
                                ForEach(card.pills, id: \.self) { pill in
                                    Text(pill)
                                        .font(.caption2.bold())
                                        .padding(.horizontal, 7)
                                        .padding(.vertical, 3)
                                        .background(MacBrand.emerald.opacity(0.14), in: Capsule())
                                }
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))
                    }
                }
            }
            .padding(28)
        }
    }

    private var macWorkspaceView: some View {
        NavigationSplitView {
            List(MacSidebarItem.allCases, selection: $selection) { item in
                Label(item.rawValue, systemImage: item.icon)
                    .tag(item)
            }
            .navigationSplitViewColumnWidth(min: 210, ideal: 240)
            .listStyle(.sidebar)
        } detail: {
            Group {
                switch selection ?? .dashboard {
                case .dashboard: macDashboardView
                case .examOs: macExamOsView
                case .firewall: macFirewallView
                case .scanner: macScannerView
                case .privacy: macPrivacyView
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(nsColor: .windowBackgroundColor))
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Toggle(isOn: $lockdownActive) {
                        Label(lockdownActive ? "Lockdown ON" : "Lockdown", systemImage: lockdownActive ? "lock.fill" : "shield")
                    }
                    .toggleStyle(.button)
                    .tint(lockdownActive ? .red : .green)
                }
            }
        }
    }

    private var macDashboardView: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HStack(spacing: 24) {
                    ZStack {
                        Circle()
                            .stroke(Color.primary.opacity(0.12), lineWidth: 14)
                        Circle()
                            .trim(from: 0, to: CGFloat(aiRiskScore) / 100.0)
                            .stroke(aiRiskScore >= 80 ? .red : MacBrand.emerald, style: StrokeStyle(lineWidth: 14, lineCap: .round))
                            .rotationEffect(.degrees(-90))
                        VStack {
                            Text("\(aiRiskScore)")
                                .font(.system(size: 38, weight: .bold, design: .rounded))
                            Text("AI RISK")
                                .font(.caption2.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                    }
                    .frame(width: 136, height: 136)

                    VStack(alignment: .leading, spacing: 8) {
                        Text("Sentinel Shield Pro for macOS")
                            .font(.title2.bold())
                        Text(lockdownActive ? "Strict pfctl + DoH DNS Lockdown Active" : "Endpoint Security & Local Trie DNS Ready")
                            .foregroundStyle(.secondary)
                        HStack(spacing: 12) {
                            statBadge("Blocked", "\(blockedDomainsCount)")
                            statBadge("Mode", lockdownActive ? "LOCKDOWN" : "AUTOPILOT")
                            statBadge("Core", "Rust FFI")
                        }
                    }
                    Spacer()
                }
                .padding(22)
                .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 20))

                LazyVGrid(columns: [GridItem(.adaptive(minimum: 260), spacing: 16)], spacing: 16) {
                    featureCard(title: "Zero-Day Behavioral AI", desc: "7-day rolling Welford baseline monitors unexpected upload spikes and shell spawns.", icon: "cpu")
                    featureCard(title: "EXIF & Clipboard Shield", desc: "30s clipboard wipe via NSPasteboard + metadata cleanup before sharing files.", icon: "lock.shield")
                    featureCard(title: "SOLDIER Exam OS Desktop", desc: "Create exam banks, print sheets, scan batches, and export Merit PDFs offline.", icon: "doc.text.fill")
                }
            }
            .padding(24)
        }
    }

    private var macExamOsView: some View {
        Form {
            Section("Offline Exam OS Mode") {
                Picker("Role", selection: $examMode) {
                    Text("Teacher Studio").tag("Teacher Studio")
                    Text("OMR / AutoMap Station").tag("OMR / AutoMap Station")
                    Text("Campus LAN Relay").tag("Campus LAN Relay")
                }
                .pickerStyle(.segmented)
            }
            Section("Desktop Capabilities") {
                Label("AutoMap OCR-Free Answer Sheet Mapper", systemImage: "viewfinder")
                Label("Adaptive Template Learning Engine (ATLE)", systemImage: "square.grid.2x2")
                Label("AES-256-GCM Encrypted Exam Packages & QR Pairing", systemImage: "qrcode")
                Label("Instant Class Merit List PDF Generator", systemImage: "doc.richtext")
            }
        }
        .formStyle(.grouped)
        .padding()
    }

    private var macFirewallView: some View {
        Form {
            Section("Trie DNS Sinkhole Check") {
                HStack {
                    TextField("Enter domain (e.g. tracking.example.invalid)", text: $domainQuery)
                    Button("Check") {
                        let clean = domainQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
                        let hit = clean.contains("doubleclick") || clean.contains("phishing") || clean.contains("malware") ||
                            (lockdownActive && (clean.hasSuffix(".tk") || clean.hasSuffix(".zip")))
                        if hit { blockedDomainsCount += 1 }
                        domainResult = hit ? "BLOCK • Matched DNS sinkhole rule" : "ALLOW • Domain appears clean"
                    }
                }
                if !domainResult.isEmpty {
                    Text(domainResult)
                        .fontWeight(.semibold)
                        .foregroundStyle(domainResult.hasPrefix("BLOCK") ? .red : .green)
                }
            }
            Section("macOS Native Hook") {
                Text("Routes queries through `NEFilterDataProvider` / `pfctl` when installed with Developer ID System Extension approval.")
                    .font(.callout)
                    .foregroundStyle(.secondary)
            }
        }
        .formStyle(.grouped)
        .padding()
    }

    private var macScannerView: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("DMG / Binary / PDF Heuristic Scanner")
                .font(.title3.bold())
            Text("Drop suspicious `.dmg`, `.pkg`, `.pdf`, or script files to verify SHA-256, Mach-O/ELF/PE magic headers, and entropy before launching.")
                .foregroundStyle(.secondary)
            RoundedRectangle(cornerRadius: 18)
                .strokeBorder(style: StrokeStyle(lineWidth: 2, dash: [8]))
                .foregroundStyle(Color.secondary.opacity(0.45))
                .frame(height: 160)
                .overlay(
                    VStack(spacing: 8) {
                        Image(systemName: "arrow.down.doc")
                            .font(.largeTitle)
                        Text("Drag & drop file here in Xcode macOS app build")
                            .font(.callout)
                            .foregroundStyle(.secondary)
                    }
                )
            Spacer()
        }
        .padding(24)
    }

    private var macPrivacyView: some View {
        List {
            Section("Clipboard Protection") {
                HStack {
                    Text("NSPasteboard Auto-Clear")
                    Spacer()
                    if clipboardClearSeconds > 0 {
                        Text("\(clipboardClearSeconds)s remaining").foregroundStyle(.red)
                    }
                    Button("Clear Now") {
                        NSPasteboard.general.clearContents()
                        clipboardClearSeconds = 0
                    }
                }
            }
            Section("macOS Security Hardening") {
                ForEach(macHardening, id: \.id) { item in
                    Toggle(isOn: Binding(
                        get: { macChecks.contains(item.id) },
                        set: { on in if on { macChecks.insert(item.id) } else { macChecks.remove(item.id) } }
                    )) {
                        VStack(alignment: .leading) {
                            Text(item.title).fontWeight(.semibold)
                            Text(item.detail).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                }
            }
        }
        .padding()
    }

    private func statBadge(_ label: String, _ val: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label).font(.caption2).foregroundStyle(.secondary)
            Text(val).font(.headline.bold())
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(Color.primary.opacity(0.06), in: RoundedRectangle(cornerRadius: 10))
    }

    private func featureCard(title: String, desc: String, icon: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Image(systemName: icon).font(.title2).foregroundStyle(MacBrand.emerald)
            Text(title).font(.headline)
            Text(desc).font(.callout).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))
    }
}
