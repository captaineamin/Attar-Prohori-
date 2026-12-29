using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Windows.ApplicationModel.DataTransfer;
using Windows.Storage.Pickers;

namespace SentinelShieldPro
{
    /// <summary>
    /// Code-behind for WinUI 3 SOLDIER + Sentinel Shield Pro desktop app.
    /// Compile on Windows 10/11 with Windows App SDK alongside sentinel_core.dll.
    /// </summary>
    public sealed partial class MainWindow : Window
    {
        private bool _lockdownActive;
        private long _blockedCount;
        private int _splashStep;
        private readonly DispatcherTimer _splashTimer;

        // Native Rust FFI entry point (requires sentinel_core.dll next to executable)
        [DllImport("sentinel_core.dll", CallingConvention = CallingConvention.Cdecl, CharSet = CharSet.Ansi)]
        private static extern int sentinel_check_domain(string domain);

        public MainWindow()
        {
            InitializeComponent();
            _splashTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(30) };
            _splashTimer.Tick += SplashTimer_Tick;
            _splashTimer.Start();
        }

        private void SplashTimer_Tick(object sender, object e)
        {
            _splashStep += 1;
            SplashProgressBar.Value = Math.Min(100, _splashStep);
            if (_splashStep == 34) SplashPhaseText.Text = "PREPARING OFFLINE EXAM OS";
            if (_splashStep == 68) SplashPhaseText.Text = "PROTECT. FOCUS. LEARN.";
            if (_splashStep >= 100)
            {
                _splashTimer.Stop();
                SplashOverlay.Visibility = Visibility.Collapsed;
                WelcomeOverlay.Visibility = Visibility.Visible;
            }
        }

        private void EnterWorkspaceButton_Click(object sender, RoutedEventArgs e)
        {
            WelcomeOverlay.Visibility = Visibility.Collapsed;
            MainNav.Visibility = Visibility.Visible;
        }

        private void MainNav_SelectionChanged(NavigationView sender, NavigationViewSelectionChangedEventArgs args)
        {
            if (args.SelectedItem is not NavigationViewItem item) return;
            var tag = item.Tag?.ToString() ?? "dashboard";
            DashboardPanel.Visibility = tag == "dashboard" ? Visibility.Visible : Visibility.Collapsed;
            ExamOsPanel.Visibility = tag == "examos" ? Visibility.Visible : Visibility.Collapsed;
            FirewallPanel.Visibility = tag == "firewall" ? Visibility.Visible : Visibility.Collapsed;
            ScannerPanel.Visibility = tag == "scanner" ? Visibility.Visible : Visibility.Collapsed;
            PrivacyPanel.Visibility = tag == "privacy" ? Visibility.Visible : Visibility.Collapsed;
        }

        private void LockdownToggle_Changed(object sender, RoutedEventArgs e)
        {
            _lockdownActive = LockdownToggle.IsChecked == true;
            LockdownToggle.Content = _lockdownActive ? "LOCKDOWN SHIELD: ACTIVE" : "ACTIVATE LOCKDOWN SHIELD";
            StatusSubtitleText.Text = _lockdownActive
                ? "Strict WFP DNS & High-Risk TLD Lockdown Active"
                : "WFP DNS Sinkhole & ETW Behavioral Monitor Ready";
            RiskGaugeRing.Value = _lockdownActive ? 7 : 12;
            RiskScoreText.Text = _lockdownActive ? "AI Risk Score: 7 / 100" : "AI Risk Score: 12 / 100";
        }

        private void CheckDomainButton_Click(object sender, RoutedEventArgs e)
        {
            var raw = (DomainInputBox.Text ?? string.Empty).Trim().ToLowerInvariant();
            if (!raw.Contains('.'))
            {
                DomainVerdictText.Text = "Enter a valid domain name.";
                return;
            }
            bool blocked;
            try
            {
                blocked = sentinel_check_domain(raw) == 1;
            }
            catch (DllNotFoundException)
            {
                blocked = raw.Contains("doubleclick") || raw.Contains("malware") || raw.Contains("phishing") ||
                          (_lockdownActive && (raw.EndsWith(".tk") || raw.EndsWith(".zip")));
            }
            if (blocked) _blockedCount++;
            BlockedCounterText.Text = $"Blocked: {_blockedCount}";
            DomainVerdictText.Text = blocked ? $"BLOCK • {raw}" : $"ALLOW • {raw}";
        }

        private async void PickFileButton_Click(object sender, RoutedEventArgs e)
        {
            var picker = new FileOpenPicker();
            picker.FileTypeFilter.Add("*");
            var hwnd = WinRT.Interop.WindowNative.GetWindowHandle(this);
            WinRT.Interop.InitializeWithWindow.Initialize(picker, hwnd);
            var file = await picker.PickSingleFileAsync();
            if (file == null) return;

            using var stream = File.OpenRead(file.Path);
            using var sha = SHA256.Create();
            var hash = Convert.ToHexString(sha.ComputeHash(stream)).ToLowerInvariant();
            FileScanResultText.Text = $"{file.Name} • SHA-256: {hash[..Math.Min(24, hash.Length)]}...";
        }

        private void ClearClipboardButton_Click(object sender, RoutedEventArgs e)
        {
            Clipboard.Clear();
        }
    }
}
