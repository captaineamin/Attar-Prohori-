use std::collections::HashMap;

#[derive(Debug, Clone)]
pub struct TelemetryEvent {
    pub app_id: String,
    pub timestamp_ms: u64,
    pub bytes_uploaded: u64,
    pub bytes_downloaded: u64,
    pub destination_ip_entropy: f64,
    pub is_background: bool,
    pub sensitive_api_flag: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AnomalyAction {
    Allow,
    Monitor,
    WarnUser,
    QuarantineNetwork,
}

#[derive(Debug, Clone)]
pub struct BaselineStats {
    pub count: u64,
    pub mean_up: f64,
    pub m2_up: f64,
    pub mean_entropy: f64,
    pub m2_entropy: f64,
}

impl BaselineStats {
    fn std_up(&self) -> f64 {
        if self.count < 2 {
            (self.mean_up * 0.5).max(50_000.0)
        } else {
            (self.m2_up / (self.count - 1) as f64).sqrt().max(25_000.0)
        }
    }

    fn std_entropy(&self) -> f64 {
        if self.count < 2 {
            0.8
        } else {
            (self.m2_entropy / (self.count - 1) as f64).sqrt().max(0.35)
        }
    }
}

pub struct BehavioralAiEngine {
    baselines: HashMap<String, BaselineStats>,
    pub quarantine_threshold: u8,
}

impl Default for BehavioralAiEngine {
    fn default() -> Self {
        Self {
            baselines: HashMap::new(),
            quarantine_threshold: 80,
        }
    }
}

impl BehavioralAiEngine {
    pub fn evaluate_and_learn(&mut self, ev: &TelemetryEvent) -> (u8, AnomalyAction) {
        let base = self.baselines.entry(ev.app_id.clone()).or_insert(BaselineStats {
            count: 0,
            mean_up: 0.0,
            m2_up: 0.0,
            mean_entropy: 1.5,
            m2_entropy: 0.0,
        });

        let up = ev.bytes_uploaded as f64;
        let down = ev.bytes_downloaded as f64;
        let up_z = if base.count >= 3 {
            ((up - base.mean_up) / base.std_up()).max(0.0)
        } else if ev.is_background && up >= 1_500_000.0 {
            4.5
        } else {
            up / 1_000_000.0
        };
        let ent_z = if base.count >= 3 {
            ((ev.destination_ip_entropy - base.mean_entropy) / base.std_entropy()).max(0.0)
        } else {
            ((ev.destination_ip_entropy - 2.2) / 0.8).max(0.0)
        };

        let mut score = (up_z * 9.5).min(42.0) + (ent_z * 5.5).min(20.0);
        if ev.is_background && up >= 500_000.0 {
            score += 22.0;
        }
        let api_bits = ev.sensitive_api_flag.count_ones();
        if api_bits > 0 {
            score += if ev.is_background && (ev.sensitive_api_flag & 8 != 0) {
                28.0
            } else if ev.is_background {
                16.0
            } else {
                6.0
            };
        }
        if up > 250_000.0 && up > down * 4.0 {
            score += 14.0;
        }

        let risk = score.clamp(0.0, 100.0) as u8;
        let action = if risk >= self.quarantine_threshold {
            AnomalyAction::QuarantineNetwork
        } else if risk >= 55 {
            AnomalyAction::WarnUser
        } else if risk >= 30 {
            AnomalyAction::Monitor
        } else {
            AnomalyAction::Allow
        };

        if action != AnomalyAction::QuarantineNetwork {
            base.count += 1;
            let n = base.count as f64;
            let du = up - base.mean_up;
            base.mean_up += du / n;
            base.m2_up += du * (up - base.mean_up);

            let de = ev.destination_ip_entropy - base.mean_entropy;
            base.mean_entropy += de / n;
            base.m2_entropy += de * (ev.destination_ip_entropy - base.mean_entropy);
        }

        (risk, action)
    }
}
