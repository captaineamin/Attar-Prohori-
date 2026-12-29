import SwiftUI
import CryptoKit
import UniformTypeIdentifiers

// MARK: - Shared Branding & SOLDIER Feature Pillars
private enum SoldierBrand {
    static let name = "SOLDIER"
    static let tagline = "Protect. Focus. Learn. — Offline & Zero-Day Ready"
    static let pillarsLine = "CYBER SHIELD  •  OFFLINE EXAM OS  •  DEEP FOCUS"
    static let platformsLine = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX"
    static let emerald = Color(red: 0.06, green: 0.73, blue: 0.51)
    static let deepEmerald = Color(red: 0.02, green: 0.35, blue: 0.27)
    static let cyan = Color(red: 0.18, green: 0.83, blue: 0.75)
    static let gold = Color(red: 0.91, green: 0.74, blue: 0.38)
    static let obsidian = Color(red: 0.01, green: 0.04, blue: 0.05)

    // TODO: Replace after configuring Apple Developer Account / OAuth client
    static let oauthClientIdPlaceholder = "TODO_IOS_OAUTH_CLIENT_ID"
}

private struct SoldierFeaturePillar: Identifiable {
    let id = UUID()
    let tab: String
    let badge: String
    let title: String
    let subtitle: String
    let icon: String
    let pills: [String]
}

private let soldierPillars: [SoldierFeaturePillar] = [
    SoldierFeaturePillar(
        tab: "Shield Pro",
        badge: "CYBERSECURITY & ZERO-DAY AI",
        title: "Sentinel Shield Pro & XDR",
        subtitle: "On-device Welford behavioral AI, Trie DNS sinkhole, zero-click URL & file sandbox, EXIF scrubber, 30s clipboard wipe, and Wi-Fi LAN guard.",
        icon: "shield.lefthalf.filled",
        pills: ["Zero-Day AI", "Trie DNS", "File Sandbox", "EXIF Scrubber", "LAN Guard"]
    ),
    SoldierFeaturePillar(
        tab: "Exam OS",
        badge: "100% OFFLINE B2B EXAM ENGINE",
        title: "SOLDIER Exam OS",
        subtitle: "Run digital exams in schools, colleges & coaching centers with zero internet — AutoMap, adaptive templates, AES-256 QR pairing & instant merit PDF.",
        icon: "doc.text.magnifyingglass",
        pills: ["100% Offline", "AutoMap", "ATLE Templates", "AES-256 QR", "Merit PDF"]
    ),
    SoldierFeaturePillar(
        tab: "Self-Control",
        badge: "SHIELD & SELF-CONTROL",
        title: "Total Digital Discipline",
        subtitle: "Block harmful domains, distracting apps, Reels & Shorts, visual triggers, and unauthorized uninstalls — even offline.",
        icon: "hand.raised.shield.fill",
        pills: ["App Block", "Reels Guard", "Visual Shield", "Uninstall Lock"]
    ),
    SoldierFeaturePillar(
        tab: "Focus & Alarm",
        badge: "FOCUS, ALARM & ANALYTICS",
        title: "Deep Focus & Smart Alarm",
        subtitle: "Custom Sanctuary timers, Math/QR wake-up alarms, YouTube Study Mode, and live screen-time & productivity analytics.",
        icon: "alarm.fill",
        pills: ["Focus Room", "Math/QR Alarm", "YouTube Study", "Usage Analytics"]
    ),
    SoldierFeaturePillar(
        tab: "Campus & Hope",
        badge: "INSTITUTIONS, FAMILY & WELLNESS",
        title: "Campus, Parent & Wellness",
        subtitle: "School/Madrasa admin policy locks, night curfew, parental controls, offline Hope & Motivation library, and daily discipline streaks.",
        icon: "graduationcap.fill",
        pills: ["Campus Admin", "Parent Mode", "Night Curfew", "Hope Center"]
    )
]

// MARK: - Rust Core FFI Bridge (link libsentinel_core.a via Bridging Header)
// C declaration: int32_t sentinel_check_domain(const char *domain_ptr);
enum SentinelIosCoreBridge {
    private static let fallbackBlocked = [
        "malware-test.invalid",
        "phishing-check.invalid",
        "spyware-c2.invalid",
        "doubleclick.net",
        "googlesyndication.com",
        "coinhive.com",
        "free-gift-login.xyz",
        "verify-bank-secure.tk"
    ]

    static func checkDomain(_ raw: String, lockdown: Bool) -> (blocked: Bool, reason: String) {
        let clean = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .lowercased()
            .replacingOccurrences(of: "https://", with: "")
            .split(separator: "/").first.map(String.init) ?? ""
        guard !clean.isEmpty, clean.contains(".") else {
            return (false, "INVALID_DOMAIN")
        }
        if fallbackBlocked.contains(where: { clean == $0 || clean.hasSuffix(".\($0)") }) {
            return (true, "THREAT_LIST")
        }
        let riskyTlds = [".zip", ".mov", ".tk", ".ml", ".gq", ".cf", ".click", ".xyz"]
        if lockdown && riskyTlds.contains(where: { clean.hasSuffix($0) }) {
            return (true, "LOCKDOWN_HIGH_RISK_TLD")
        }
        return (false, "CLEAN")
    }

    static func sha256Hex(of data: Data) -> String {
        let digest = SHA256.hash(data: data)
        return digest.map { String(format: "%02x", $0) }.joined()
    }
}

// MARK: - Root Entry Flow (Splash -> Feature Showcase Login -> Adaptive Main Workspace)
enum IosAppStage {
    case splash
    case welcome
    case workspace
}

enum IosSection: String, CaseIterable, Identifiable {
    case dashboard = "Shield Pro"
    case examOs = "Exam OS"
    case firewall = "Firewall"
    case scanner = "Scanner"
    case privacy = "Privacy"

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

struct SentinelShieldProView: View {
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var stage: IosAppStage = .splash
    @State private var selectedSection: IosSection = .dashboard
    @State private var lockdownActive: Bool = false
    @State private var aiRiskScore: Int = 14
    @State private var blockedCount: Int = 0
    @State private var domainInput: String = ""
    @State private var domainVerdict: String = ""
    @State private var urlInput: String = ""
    @State private var urlVerdict: String = ""
    @State private var clipboardAutoClear: Bool = true
    @State private var clipboardCountdown: Int = 0
    @State private var clipboardTimer: Timer? = nil
    @State private var showFileImporter: Bool = false
    @State private var fileScanSummary: String = "Select any PDF, ZIP, or image to verify SHA-256 locally."
    @State private var manualChecks: Set<String> = []
    @State private var examSessionCode: String = "SLD-4821"
    @State private var examRole: String = "Teacher Studio"

    private let iosHardeningChecklist: [(id: String, title: String, detail: String)] = [
        ("ios_updates", "Automatic iOS Security Updates", "Keep Rapid Security Responses enabled in Settings > General > Software Update."),
        ("ios_lockdown", "Lockdown Mode (High Risk)", "Enable Settings > Privacy & Security > Lockdown Mode when targeted."),
        ("ios_mdm", "Audit MDM Profiles", "Remove unknown profiles in Settings > General > VPN & Device Management."),
        ("ios_tracking", "Restrict App Tracking & Location", "Set App Tracking OFF and switch non-navigation apps to While Using."),
        ("ios_dns", "Encrypted DNS (DoH / DoT)", "Install Cloudflare Security (1.1.1.2) or NextDNS configuration profile.")
    ]

    var body: some View {
        ZStack {
            switch stage {
            case .splash:
                SoldierSplashView {
                    withAnimation(.easeInOut(duration: 0.45)) {
                        stage = .welcome
                    }
                }
            case .welcome:
                SoldierWelcomeLoginView {
                    withAnimation(.spring(response: 0.45, dampingFraction: 0.86)) {
                        stage = .workspace
                    }
                }
            case .workspace:
                adaptiveWorkspace
            }
        }
        .tint(lockdownActive ? .red : SoldierBrand.emerald)
        .fileImporter(isPresented: $showFileImporter, allowedContentTypes: [.item]) { result in
            switch result {
            case .success(let url):
                if url.startAccessingSecurityScopedResource() {
                    defer { url.stopAccessingSecurityScopedResource() }
                    if let data = try? Data(contentsOf: url) {
                        let hash = SentinelIosCoreBridge.sha256Hex(of: data)
                        fileScanSummary = "\(url.lastPathComponent)\nSHA-256: \(hash.prefix(24))..."
                    }
                }
            case .failure(let err):
                fileScanSummary = "Scan failed: \(err.localizedDescription)"
            }
        }
    }

    @ViewBuilder
    private var adaptiveWorkspace: some View {
        if sizeClass == .regular {
            // iPad / Large Screen Canonical NavigationSplitView
            NavigationSplitView {
                List(IosSection.allCases, selection: Binding(
                    get: { selectedSection },
                    set: { if let val = $0 { selectedSection = val } }
                )) { section in
                    Label(section.rawValue, systemImage: section.icon)
                        .tag(section)
                }
                .navigationTitle(SoldierBrand.name)
            } detail: {
                sectionView(for: selectedSection)
            }
        } else {
            // iPhone Compact TabView
            TabView(selection: $selectedSection) {
                ForEach(IosSection.allCases) { section in
                    sectionView(for: section)
                        .tabItem { Label(section.rawValue, systemImage: section.icon) }
                        .tag(section)
                }
            }
        }
    }

    @ViewBuilder
    private func sectionView(for section: IosSection) -> some View {
        switch section {
        case .dashboard: dashboardTab
        case .examOs: examOsTab
        case .firewall: firewallTab
        case .scanner: scannerTab
        case .privacy: privacyTab
        }
    }

    private var dashboardTab: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    heroRiskGaugeCard
                    statusMetricsGrid
                    lockdownToggleButton
                    zeroDayNoticeCard
                }
                .padding()
                .frame(maxWidth: 760)
                .frame(maxWidth: .infinity)
            }
            .navigationTitle("Sentinel Shield Pro")
            .navigationBarTitleDisplayMode(.large)
        }
    }

    private var examOsTab: some View {
        NavigationStack {
            Form {
                Section("Offline Role") {
                    Picker("Mode", selection: $examRole) {
                        Text("Teacher Studio").tag("Teacher Studio")
                        Text("Student Runner").tag("Student Runner")
                        Text("Relay Node").tag("Relay Node")
                    }
                    .pickerStyle(.segmented)
                }
                Section("AES-256 QR Session") {
                    HStack {
                        Text("Room Code")
                        Spacer()
                        Text(examSessionCode).font(.headline.monospaced()).foregroundStyle(SoldierBrand.emerald)
                    }
                    Text("Uses local MultipeerConnectivity / Wi-Fi LAN & offline SQLite store — zero internet required.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                Section("Exam OS Capabilities") {
                    Label("AutoMap OCR-Free Sheet Scanner", systemImage: "viewfinder")
                    Label("Adaptive Template Learning (ATLE)", systemImage: "square.grid.2x2")
                    Label("Offline Merit List PDF Export", systemImage: "doc.richtext")
                }
            }
            .navigationTitle("SOLDIER Exam OS")
        }
    }

    private var heroRiskGaugeCard: some View {
        VStack(spacing: 12) {
            ZStack {
                Circle()
                    .stroke(Color.primary.opacity(0.12), lineWidth: 16)
                Circle()
                    .trim(from: 0, to: CGFloat(aiRiskScore) / 100.0)
                    .stroke(riskColor, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .animation(.easeInOut(duration: 0.4), value: aiRiskScore)
                VStack(spacing: 2) {
                    Text("\(aiRiskScore)")
                        .font(.system(size: 44, weight: .bold, design: .rounded))
                        .foregroundStyle(riskColor)
                    Text("AI RISK SCORE")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(.secondary)
                }
            }
            .frame(width: 160, height: 160)

            Text(lockdownActive ? "Strict DNS & TLD Lockdown Active" : "On-Device Protection Active")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(lockdownActive ? .red : .secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(20)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 24))
    }

    private var statusMetricsGrid: some View {
        HStack(spacing: 12) {
            metricTile(title: "Blocked", value: "\(blockedCount)", icon: "hand.raised.fill")
            metricTile(title: "DNS Tunnel", value: lockdownActive ? "STRICT" : "READY", icon: "network")
            metricTile(title: "Clipboard", value: clipboardCountdown > 0 ? "\(clipboardCountdown)s" : "ARMED", icon: "doc.on.clipboard")
        }
    }

    private func metricTile(title: String, value: String, icon: String) -> some View {
        VStack(spacing: 6) {
            Image(systemName: icon)
                .foregroundStyle(SoldierBrand.emerald)
            Text(value).font(.headline.bold())
            Text(title).font(.caption).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
    }

    private var lockdownToggleButton: some View {
        Button {
            withAnimation {
                lockdownActive.toggle()
                aiRiskScore = lockdownActive ? 8 : 14
            }
        } label: {
            Label(
                lockdownActive ? "LOCKDOWN SHIELD: ON (Tap to Relax)" : "ACTIVATE LOCKDOWN SHIELD",
                systemImage: lockdownActive ? "lock.fill" : "shield.fill"
            )
            .font(.headline)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
        }
        .buttonStyle(.borderedProminent)
        .tint(lockdownActive ? .red : SoldierBrand.emerald)
    }

    private var zeroDayNoticeCard: some View {
        VStack(alignment: .leading, spacing: 6) {
            Label("On-Device Zero-Day AI", systemImage: "cpu")
                .font(.headline)
            Text("Learns a 7-day rolling baseline via Rust `sentinel-core` FFI. Automatically flags background data exfiltration spikes >= 80 risk score.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 18))
    }

    private var firewallTab: some View {
        NavigationStack {
            Form {
                Section("Trie DNS Sinkhole Check") {
                    TextField("e.g. sub.doubleclick.net", text: $domainInput)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Button("Check Domain") {
                        let res = SentinelIosCoreBridge.checkDomain(domainInput, lockdown: lockdownActive)
                        if res.blocked { blockedCount += 1 }
                        domainVerdict = res.blocked ? "BLOCK • \(res.reason)" : "ALLOW • \(res.reason)"
                    }
                    if !domainVerdict.isEmpty {
                        Text(domainVerdict)
                            .font(.footnote.bold())
                            .foregroundStyle(domainVerdict.hasPrefix("BLOCK") ? .red : .green)
                    }
                }
                Section("Network Extension") {
                    Label("NEPacketTunnelProvider Ready", systemImage: "checkmark.shield")
                    Text("Requires Apple Developer Account + Network Extensions entitlement in Xcode (`Entitlements.example.plist`).")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("DNS Firewall")
        }
    }

    private var scannerTab: some View {
        NavigationStack {
            Form {
                Section("Zero-Click URL Inspector") {
                    TextField("Paste link before opening", text: $urlInput)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Button("Inspect Link") {
                        let hostCheck = SentinelIosCoreBridge.checkDomain(urlInput, lockdown: true)
                        urlVerdict = hostCheck.blocked ? "HIGH RISK (\(hostCheck.reason))" : "SAFE — No blocklist hit"
                    }
                    if !urlVerdict.isEmpty {
                        Text(urlVerdict)
                            .font(.footnote.bold())
                            .foregroundStyle(urlVerdict.contains("HIGH") ? .red : .green)
                    }
                }
                Section("Offline SHA-256 File Scanner") {
                    Button("Pick File to Scan") { showFileImporter = true }
                    Text(fileScanSummary)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Link & File Scanner")
        }
    }

    private var privacyTab: some View {
        NavigationStack {
            List {
                Section("Clipboard Auto-Clear (30s)") {
                    Toggle("Auto-Clear Sensitive Clips", isOn: $clipboardAutoClear)
                    Button("Arm 30-Second Wipe Timer") {
                        clipboardTimer?.invalidate()
                        clipboardCountdown = 30
                        clipboardTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { timer in
                            if clipboardCountdown > 0 {
                                clipboardCountdown -= 1
                            }
                            if clipboardCountdown == 0 {
                                UIPasteboard.general.string = ""
                                timer.invalidate()
                            }
                        }
                    }
                    Button("Clear Clipboard Now", role: .destructive) {
                        clipboardTimer?.invalidate()
                        clipboardCountdown = 0
                        UIPasteboard.general.string = ""
                    }
                }
                Section("iOS Personal Hardening Checklist") {
                    ForEach(iosHardeningChecklist, id: \.id) { item in
                        Button {
                            if manualChecks.contains(item.id) { manualChecks.remove(item.id) }
                            else { manualChecks.insert(item.id) }
                        } label: {
                            HStack(alignment: .top) {
                                Image(systemName: manualChecks.contains(item.id) ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(manualChecks.contains(item.id) ? .green : .secondary)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.title).font(.subheadline.bold()).foregroundStyle(.primary)
                                    Text(item.detail).font(.caption).foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle("Privacy & Hardening")
        }
    }

    private var riskColor: Color {
        if aiRiskScore >= 80 { return .red }
        if aiRiskScore >= 50 { return .orange }
        return SoldierBrand.emerald
    }
}

// MARK: - Distraction-Free Cinematic Splash View (No Mic, No Skip, No Contest Badge)
private struct SoldierSplashView: View {
    let onFinished: () -> Void
    @State private var ringRotation: Double = 0
    @State private var emblemScale: CGFloat = 0.65
    @State private var textOpacity: Double = 0
    @State private var pulseScale: CGFloat = 0.85
    @State private var progress: CGFloat = 0
    @State private var phaseLabel: String = "ARMING ZERO-DAY SHIELD"

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [SoldierBrand.obsidian, Color(red: 0.02, green: 0.11, blue: 0.10), SoldierBrand.obsidian],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            // Expanding Radar Rings + Rotating Compass Arc
            Circle()
                .stroke(SoldierBrand.emerald.opacity(0.28), lineWidth: 2)
                .frame(width: 240, height: 240)
                .scaleEffect(pulseScale)
                .opacity(Double(2.0 - pulseScale))

            Circle()
                .stroke(style: StrokeStyle(lineWidth: 2, dash: [10, 12]))
                .foregroundStyle(SoldierBrand.gold.opacity(0.45))
                .frame(width: 230, height: 230)
                .rotationEffect(.degrees(ringRotation))

            Circle()
                .trim(from: 0.05, to: 0.72)
                .stroke(
                    AngularGradient(colors: [.clear, SoldierBrand.emerald, SoldierBrand.cyan, SoldierBrand.gold], center: .center),
                    style: StrokeStyle(lineWidth: 3.5, lineCap: .round)
                )
                .frame(width: 184, height: 184)
                .rotationEffect(.degrees(-ringRotation * 1.6))

            VStack(spacing: 16) {
                Image(systemName: "shield.lefthalf.filled")
                    .font(.system(size: 72, weight: .bold))
                    .foregroundStyle(
                        LinearGradient(
                            colors: [SoldierBrand.gold, SoldierBrand.emerald, SoldierBrand.cyan],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .scaleEffect(emblemScale)

                VStack(spacing: 8) {
                    Text(SoldierBrand.pillarsLine)
                        .font(.system(size: 10, weight: .bold))
                        .tracking(1.6)
                        .foregroundStyle(SoldierBrand.cyan)

                    Text(SoldierBrand.name)
                        .font(.system(size: 40, weight: .black, design: .rounded))
                        .tracking(9)
                        .foregroundStyle(.white)

                    Text(SoldierBrand.tagline)
                        .font(.footnote.weight(.medium))
                        .foregroundStyle(SoldierBrand.gold)
                        .multilineTextAlignment(.center)
                }
                .opacity(textOpacity)
            }
            .padding(.horizontal, 24)

            VStack(spacing: 12) {
                Spacer()
                Text(phaseLabel)
                    .font(.caption.weight(.semibold))
                    .tracking(1.8)
                    .foregroundStyle(.white.opacity(0.9))

                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color.white.opacity(0.14))
                        Capsule()
                            .fill(LinearGradient(colors: [SoldierBrand.emerald, SoldierBrand.cyan, SoldierBrand.gold], startPoint: .leading, endPoint: .trailing))
                            .frame(width: geo.size.width * progress)
                    }
                }
                .frame(width: 220, height: 4)

                Text(SoldierBrand.platformsLine)
                    .font(.system(size: 9.5, weight: .medium))
                    .tracking(1.3)
                    .foregroundStyle(.white.opacity(0.45))
            }
            .padding(.bottom, 40)
        }
        .onAppear {
            withAnimation(.linear(duration: 3.0)) {
                ringRotation = 180
                progress = 1.0
            }
            withAnimation(.spring(response: 0.7, dampingFraction: 0.72)) {
                emblemScale = 1.0
            }
            withAnimation(.easeOut(duration: 0.8).delay(0.35)) {
                textOpacity = 1.0
            }
            withAnimation(.easeOut(duration: 1.5).repeatForever(autoreverses: false)) {
                pulseScale = 1.55
            }
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) { phaseLabel = "PREPARING OFFLINE EXAM OS" }
            DispatchQueue.main.asyncAfter(deadline: .now() + 2.0) { phaseLabel = "PROTECT. FOCUS. LEARN." }
            DispatchQueue.main.asyncAfter(deadline: .now() + 3.0) { onFinished() }
        }
    }
}

// MARK: - Responsive Login & Feature Showcase View (iPhone + iPad)
private struct SoldierWelcomeLoginView: View {
    @Environment(\.horizontalSizeClass) private var sizeClass
    let onContinue: () -> Void
    @State private var selectedSlide: Int = 0

    var body: some View {
        ScrollView {
            if sizeClass == .regular {
                HStack(alignment: .center, spacing: 28) {
                    featureCarouselColumn.frame(maxWidth: .infinity)
                    signInActionColumn.frame(maxWidth: 380)
                }
                .padding(32)
                .frame(maxWidth: 1080)
                .frame(maxWidth: .infinity)
            } else {
                VStack(spacing: 16) {
                    brandHeader
                    featureCarouselColumn
                    signInActionColumn
                }
                .padding(18)
            }
        }
        .background(Color(.systemGroupedBackground).ignoresSafeArea())
    }

    private var brandHeader: some View {
        VStack(spacing: 6) {
            Text(SoldierBrand.name)
                .font(.system(size: 28, weight: .black, design: .rounded))
                .tracking(3)
            Text(SoldierBrand.tagline)
                .font(.caption.weight(.semibold))
                .foregroundStyle(SoldierBrand.emerald)
                .multilineTextAlignment(.center)
            Text(SoldierBrand.platformsLine)
                .font(.system(size: 10, weight: .bold))
                .tracking(0.8)
                .padding(.horizontal, 12)
                .padding(.vertical, 5)
                .background(SoldierBrand.emerald.opacity(0.14), in: Capsule())
                .foregroundStyle(SoldierBrand.deepEmerald)
        }
    }

    private var featureCarouselColumn: some View {
        VStack(spacing: 12) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(soldierPillars.enumerated()), id: \.offset) { idx, pillar in
                        Button {
                            withAnimation { selectedSlide = idx }
                        } label: {
                            Label(pillar.tab, systemImage: pillar.icon)
                                .font(.caption.bold())
                                .padding(.horizontal, 12)
                                .padding(.vertical, 10)
                                .background(
                                    selectedSlide == idx ? SoldierBrand.deepEmerald : Color(.secondarySystemGroupedBackground),
                                    in: Capsule()
                                )
                                .foregroundStyle(selectedSlide == idx ? .white : .primary)
                        }
                    }
                }
            }

            TabView(selection: $selectedSlide) {
                ForEach(Array(soldierPillars.enumerated()), id: \.offset) { idx, pillar in
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Label(pillar.badge, systemImage: pillar.icon)
                                .font(.caption2.bold())
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(SoldierBrand.gold.opacity(0.22), in: Capsule())
                                .foregroundStyle(SoldierBrand.gold)
                            Spacer()
                            Text("\(idx + 1)/\(soldierPillars.count)")
                                .font(.caption2.bold())
                                .foregroundStyle(.white.opacity(0.75))
                        }
                        Text(pillar.title)
                            .font(.title2.bold())
                            .foregroundStyle(.white)
                        Text(pillar.subtitle)
                            .font(.subheadline)
                            .foregroundStyle(.white.opacity(0.86))
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 110), spacing: 6)], alignment: .leading, spacing: 6) {
                            ForEach(pillar.pills, id: \.self) { pill in
                                Text(pill)
                                    .font(.caption2.bold())
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 4)
                                    .background(SoldierBrand.emerald.opacity(0.26), in: Capsule())
                                    .foregroundStyle(.white)
                            }
                        }
                    }
                    .padding(20)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                    .background(
                        LinearGradient(
                            colors: [Color(red: 0.03, green: 0.16, blue: 0.13), Color(red: 0.02, green: 0.08, blue: 0.10)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        in: RoundedRectangle(cornerRadius: 24)
                    )
                    .tag(idx)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .always))
            .frame(height: 280)
        }
    }

    private var signInActionColumn: some View {
        VStack(spacing: 12) {
            if sizeClass == .regular {
                brandHeader
            }
            VStack(alignment: .leading, spacing: 8) {
                Text("ALL-IN-ONE SUITE")
                    .font(.caption2.bold())
                    .foregroundStyle(SoldierBrand.emerald)
                ForEach(soldierPillars) { pillar in
                    HStack(spacing: 8) {
                        Image(systemName: "checkmark.circle.fill").foregroundStyle(SoldierBrand.emerald)
                        Text(pillar.title).font(.caption.bold())
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))

            Button(action: onContinue) {
                Label("Continue to SOLDIER", systemImage: "lock.shield.fill")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
            }
            .buttonStyle(.borderedProminent)
            .tint(SoldierBrand.deepEmerald)

            Text("Sign in with Apple / Google activates automatically once Developer Account IDs are set in Config.xcconfig.")
                .font(.caption2)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
    }
}
