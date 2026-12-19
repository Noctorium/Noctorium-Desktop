//! Noctorium Remote (Remote control v2): Noctorium's controls in a window of their own.
//!
//! Built into Noctorium and started by it from Settings › Remote control, with the address of the player it serves on
//! this computer, key and all, in NOCTORIUM_ADDRESS. The window shows that server's remote.html (the page is in
//! noctorium-web-player's src/remote/), so Noctorium -- the Kotlin app -- is the whole of the backend: this is a window.
//! It reaches nothing but this computer; links out go to the browser.

#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use std::sync::Mutex;
use tauri::webview::NewWindowResponse;
use tauri::{Url, WebviewUrl, WebviewWindowBuilder};

/// remote.html on the server at [given], with its key: only an address on this computer, the only kind Noctorium hands out.
fn remote_page(given: Option<String>) -> Option<Url> {
    let given = given?.trim().to_string();
    let local = ["http://127.0.0.1:", "http://localhost:", "http://[::1]:"].iter().any(|start| {
        // The port, and nothing else, up to the path: "http://127.0.0.1:80@elsewhere/" is not this computer.
        given.strip_prefix(start).is_some_and(|rest| {
            let port = rest.split(['/', '?']).next().unwrap_or("");
            !port.is_empty() && port.chars().all(|c| c.is_ascii_digit())
        })
    });
    if !local {
        return None;
    }
    let mut url = Url::parse(&given).ok()?;
    url.set_path("/remote.html");
    Some(url)
}

fn ours(url: &Url) -> bool {
    matches!(url.host_str(), Some("127.0.0.1" | "localhost" | "[::1]" | "tauri.localhost")) || matches!(url.scheme(), "tauri" | "about" | "data")
}

fn open_in_browser(url: &str) {
    let mut command = if cfg!(windows) {
        let mut c = std::process::Command::new("rundll32");
        c.args(["url.dll,FileProtocolHandler", url]);
        c
    } else if cfg!(target_os = "macos") {
        let mut c = std::process::Command::new("open");
        c.arg(url);
        c
    } else {
        let mut c = std::process::Command::new("xdg-open");
        c.arg(url);
        c
    };
    let _ = command.spawn();
}

/// Where and how big the window was before the mini player, to go back to.
static FULL_PLACE: Mutex<Option<(tauri::PhysicalPosition<i32>, tauri::PhysicalSize<u32>)>> = Mutex::new(None);

/// The mini player: small and above every window, or back to where and how big the window was.
fn mini(window: &tauri::WebviewWindow, on: bool, keep_on_top: bool) {
    let mut full = FULL_PLACE.lock().unwrap();
    if on == full.is_some() {
        return;
    }
    if on {
        if let (Ok(at), Ok(size)) = (window.outer_position(), window.inner_size()) {
            *full = Some((at, size));
        }
        let _ = window.set_min_size(Some(tauri::LogicalSize::new(320.0, 120.0)));
        let _ = window.set_size(tauri::LogicalSize::new(420.0, 130.0));
        let _ = window.set_always_on_top(true);
    } else if let Some((at, size)) = full.take() {
        let _ = window.set_always_on_top(keep_on_top);
        let _ = window.set_min_size(Some(tauri::LogicalSize::new(360.0, 420.0)));
        let _ = window.set_size(size);
        let _ = window.set_position(at);
    }
}

fn main() {
    let page = remote_page(std::env::var("NOCTORIUM_ADDRESS").ok());
    let keep_on_top = std::env::var("NOCTORIUM_REMOTE_ON_TOP").is_ok_and(|v| v == "1");
    tauri::Builder::default()
        .setup(move |app| {
            let shown = page.clone().map(WebviewUrl::External).unwrap_or_else(|| WebviewUrl::App("index.html".into()));
            WebviewWindowBuilder::new(app, "main", shown)
                .title("Noctorium Remote")
                .inner_size(980.0, 720.0)
                .min_inner_size(360.0, 420.0)
                .always_on_top(keep_on_top)
                .background_color(tauri::window::Color(11, 9, 16, 255))
                // The page's title starts with "Mini · " while its mini player is on: the window goes small and on top.
                .on_document_title_changed(move |window, title| mini(&window, title.starts_with("Mini · "), keep_on_top))
                .on_navigation(|url| {
                    let stays = ours(url);
                    if !stays && matches!(url.scheme(), "http" | "https") {
                        open_in_browser(url.as_str());
                    }
                    stays
                })
                .on_new_window(|url, _| {
                    if matches!(url.scheme(), "http" | "https") {
                        open_in_browser(url.as_str());
                    }
                    NewWindowResponse::Deny
                })
                .build()?;
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("Noctorium Remote could not start");
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn only_noctorium_on_this_computer_is_opened_and_its_key_is_kept() {
        let page = remote_page(Some("http://127.0.0.1:7320/?key=abc".into())).unwrap();
        assert_eq!(page.as_str(), "http://127.0.0.1:7320/remote.html?key=abc");
        for bad in [None, Some(""), Some("http://192.168.1.4:7320/?key=a"), Some("http://127.0.0.1:80@example.com/"), Some("https://example.com/")] {
            assert!(remote_page(bad.map(str::to_string)).is_none(), "{bad:?}");
        }
        assert!(ours(&Url::parse("http://localhost:7320/remote.html").unwrap()));
        assert!(!ours(&Url::parse("https://music.youtube.com/").unwrap()));
    }
}
