pub mod anomaly_ai;
pub mod dns_firewall;
pub mod file_scanner;
pub mod rules_db;

use std::ffi::{CStr, CString};
use std::os::raw::c_char;

/// C-compatible FFI check_domain returning 1 for BLOCK, 0 for ALLOW.
#[no_mangle]
pub extern "C" fn sentinel_check_domain(domain_ptr: *const c_char) -> i32 {
    if domain_ptr.is_null() {
        return 0;
    }
    let c_str = unsafe { CStr::from_ptr(domain_ptr) };
    let Ok(domain) = c_str.to_str() else {
        return 0;
    };
    let mut fw = dns_firewall::DnsFirewall::new();
    for rule in rules_db::default_blocked_domains() {
        fw.add_blocked_domain(rule, "THREAT_LIST");
    }
    match fw.check_domain(domain, None).0 {
        "BLOCK" => 1,
        _ => 0,
    }
}

/// C-compatible FFI string version probe.
#[no_mangle]
pub extern "C" fn sentinel_core_version() -> *mut c_char {
    CString::new("sentinel-core/1.0.0").expect("valid cstr").into_raw()
}

/// Releases strings returned by sentinel_core_version().
#[no_mangle]
pub extern "C" fn sentinel_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        unsafe { drop(CString::from_raw(ptr)) };
    }
}
