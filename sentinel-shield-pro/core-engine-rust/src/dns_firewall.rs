use std::collections::{HashMap, HashSet};

#[derive(Default)]
struct TrieNode {
    children: HashMap<String, TrieNode>,
    blocked_reason: Option<String>,
}

pub struct DnsFirewall {
    root: TrieNode,
    allow_list: HashSet<String>,
    quarantined_apps: HashSet<String>,
}

impl Default for DnsFirewall {
    fn default() -> Self {
        Self::new()
    }
}

impl DnsFirewall {
    pub fn new() -> Self {
        Self {
            root: TrieNode::default(),
            allow_list: HashSet::new(),
            quarantined_apps: HashSet::new(),
        }
    }

    pub fn add_blocked_domain(&mut self, domain: &str, reason: &str) {
        let clean = domain.trim().trim_end_matches('.').to_ascii_lowercase();
        if clean.is_empty() {
            return;
        }
        let mut cur = &mut self.root;
        for label in clean.split('.').rev() {
            cur = cur.children.entry(label.to_string()).or_default();
        }
        cur.blocked_reason = Some(reason.to_string());
    }

    pub fn add_allowed_domain(&mut self, domain: &str) {
        let clean = domain.trim().trim_end_matches('.').to_ascii_lowercase();
        if !clean.is_empty() {
            self.allow_list.insert(clean);
        }
    }

    pub fn set_app_quarantined(&mut self, app_id: &str, quarantined: bool) {
        let clean = app_id.trim().to_ascii_lowercase();
        if quarantined {
            self.quarantined_apps.insert(clean);
        } else {
            self.quarantined_apps.remove(&clean);
        }
    }

    /// Returns ("BLOCK" | "ALLOW", reason_code)
    pub fn check_domain(&self, domain: &str, source_app_id: Option<&str>) -> (&'static str, String) {
        if let Some(app) = source_app_id {
            if self.quarantined_apps.contains(&app.trim().to_ascii_lowercase()) {
                return ("BLOCK", "APP_QUARANTINED".to_string());
            }
        }
        let clean = domain.trim().trim_end_matches('.').to_ascii_lowercase();
        if self.allow_list.contains(&clean) {
            return ("ALLOW", "ALLOWLISTED".to_string());
        }
        let mut cur = &self.root;
        for label in clean.split('.').rev() {
            match cur.children.get(label) {
                Some(next) => {
                    cur = next;
                    if let Some(reason) = &cur.blocked_reason {
                        return ("BLOCK", reason.clone());
                    }
                }
                None => break,
            }
        }
        ("ALLOW", "CLEAN".to_string())
    }
}
