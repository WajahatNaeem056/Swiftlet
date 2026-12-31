use adblock::lists::{FilterFormat, FilterSet, ParseOptions};
use adblock::request::Request;
use adblock::resources::Resource;
use adblock::Engine;
use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring};
use jni::JNIEnv;
use std::collections::HashSet;
use std::sync::RwLock;

static ENGINE: RwLock<Option<Engine>> = RwLock::new(None);

fn text(env: &mut JNIEnv, value: &JString) -> String {
    env.get_string(value).map(Into::into).unwrap_or_default()
}

fn out(env: &mut JNIEnv, value: Option<String>) -> jstring {
    value
        .and_then(|v| env.new_string(v).ok())
        .map_or(std::ptr::null_mut(), |v| v.into_raw())
}

#[no_mangle]
pub extern "system" fn Java_com_wajahatnaeem_Swiftlet_Engine_build(mut env: JNIEnv, _: JClass, files: JString, resources: JString) {
    let files = text(&mut env, &files);
    let resources = text(&mut env, &resources);
    let mut set = FilterSet::new(false);
    for path in files.lines() {
        if let Ok(list) = std::fs::read_to_string(path) {
            let mut options = ParseOptions::default();
            if list.lines().any(|l| l.starts_with("0.0.0.0 ") || l.starts_with("127.0.0.1 ")) {
                options.format = FilterFormat::Hosts;
            }
            set.add_filter_list(list, options);
        }
    }
    let mut engine = Engine::new_with_filter_set(set);
    if let Ok(all) = serde_json::from_str::<Vec<Resource>>(&resources) {
        engine.use_resources(all);
    }
    if let Ok(mut slot) = ENGINE.write() {
        *slot = Some(engine);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_wajahatnaeem_Swiftlet_Engine_check(mut env: JNIEnv, _: JClass, url: JString, page: JString, kind: JString) -> jstring {
    let (url, page, kind) = (text(&mut env, &url), text(&mut env, &page), text(&mut env, &kind));
    let verdict = ENGINE.read().ok().and_then(|slot| {
        let result = slot.as_ref()?.check_network_request(&Request::new(&url, &page, &kind, "get").ok()?);
        result.should_block().then(|| result.redirect.unwrap_or_default())
    });
    out(&mut env, verdict)
}

#[no_mangle]
pub extern "system" fn Java_com_wajahatnaeem_Swiftlet_Engine_cosmetic(mut env: JNIEnv, _: JClass, page: JString, names: JString) -> jstring {
    let page = text(&mut env, &page);
    let names = text(&mut env, &names);
    let json = ENGINE.read().ok().and_then(|slot| {
        let engine = slot.as_ref()?;
        let found = engine.url_cosmetic_resources(&page);
        let mut hide: Vec<String> = found.hide_selectors.into_iter().collect();
        if !found.generichide {
            let parsed: (Vec<String>, Vec<String>) = serde_json::from_str(&names).unwrap_or_default();
            let exceptions: HashSet<String> = found.exceptions;
            hide.extend(engine.hidden_class_id_selectors(parsed.0, parsed.1, &exceptions));
        }
        Some(serde_json::json!({ "hide": hide, "script": found.injected_script }).to_string())
    });
    out(&mut env, json)
}

/// Whether two addresses share a registrable domain (public suffix list).
#[no_mangle]
pub extern "system" fn Java_com_wajahatnaeem_Swiftlet_Engine_sameSite(mut env: JNIEnv, _: JClass, a: JString, b: JString) -> jboolean {
    let (a, b) = (text(&mut env, &a), text(&mut env, &b));
    Request::new(&a, &b, "document", "get").is_ok_and(|r| !r.is_third_party) as jboolean
}
