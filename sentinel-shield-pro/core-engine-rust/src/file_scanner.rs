use sha2::{Digest, Sha256};

#[derive(Debug, Clone)]
pub struct FileScanSummary {
    pub sha256_hex: String,
    pub detected_magic: &'static str,
    pub risk_score: u8,
    pub flagged: bool,
}

pub fn scan_bytes(file_name: &str, bytes: &[u8]) -> FileScanSummary {
    let mut hasher = Sha256::new();
    hasher.update(bytes);
    let sha256_hex = hex::encode(hasher.finalize());

    let magic = detect_magic(bytes);
    let lower = file_name.to_ascii_lowercase();
    let is_doc = lower.ends_with(".pdf") || lower.ends_with(".jpg") || lower.ends_with(".png");
    let is_exec = matches!(magic, "WINDOWS_PE_EXE" | "LINUX_ELF" | "MACHO_BIN" | "ANDROID_DEX");

    let mut score: u16 = 0;
    if is_doc && is_exec {
        score += 70;
    }
    if lower.ends_with(".apk") || lower.ends_with(".exe") || lower.ends_with(".dmg") {
        score += 25;
    }
    let risk_score = score.min(100) as u8;
    FileScanSummary {
        sha256_hex,
        detected_magic: magic,
        risk_score,
        flagged: risk_score >= 55,
    }
}

fn detect_magic(b: &[u8]) -> &'static str {
    if b.len() < 4 {
        return "UNKNOWN";
    }
    match (b[0], b[1], b[2], b[3]) {
        (0x4D, 0x5A, _, _) => "WINDOWS_PE_EXE",
        (0x7F, 0x45, 0x4C, 0x46) => "LINUX_ELF",
        (0x64, 0x65, 0x78, 0x0A) => "ANDROID_DEX",
        (0x25, 0x50, 0x44, 0x46) => "PDF_DOC",
        (0x50, 0x4B, 0x03, 0x04) => "ZIP_OR_APK",
        (0xFE, 0xED, 0xFA, 0xCE) | (0xFE, 0xED, 0xFA, 0xCF) | (0xCF, 0xFA, 0xED, 0xFE) => "MACHO_BIN",
        _ => "OTHER",
    }
}
