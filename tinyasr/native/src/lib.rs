//! JNI bridge for `io.github.raghavsatyadev.appkit.tinyasr.internal.TinyAsrNative`.
//!
//! Handles are the C API's pointers as `jlong`; 0 is null, which every C function accepts. The Kotlin
//! side owns lifetimes: it serializes calls per object and frees sessions and files before their model.

mod capi;

use std::ffi::{CStr, CString, c_char};
use std::sync::OnceLock;
use std::time::Instant;

use jni::JNIEnv;
use jni::objects::{JClass, JFloatArray, JObject, JString};
use jni::sys::{jboolean, jfloat, jint, jlong, jobjectArray, jstring};

const ILLEGAL_STATE: &str = "java/lang/IllegalStateException";
const ERR_LEN: usize = 1024;

/// Throws, unless a Java exception is already pending.
fn throw(env: &mut JNIEnv, message: &str) {
    if !env.exception_check().unwrap_or(true) {
        let _ = env.throw_new(ILLEGAL_STATE, message);
    }
}

/// A Java string as a C string; null gives `None`. Throws on failure.
fn c_string(env: &mut JNIEnv, s: &JString) -> Result<Option<CString>, ()> {
    if s.is_null() {
        return Ok(None);
    }
    let text: String = match env.get_string(s) {
        Ok(t) => t.into(),
        Err(_) => {
            throw(env, "could not read a string argument");
            return Err(());
        }
    };
    CString::new(text).map(Some).map_err(|_| throw(env, "a string argument contains a NUL character"))
}

fn ptr(s: &Option<CString>) -> *const c_char {
    s.as_ref().map_or(std::ptr::null(), |s| s.as_ptr())
}

/// A C string as a Java string; null stays null.
fn java_string(env: &mut JNIEnv, s: *const c_char) -> jstring {
    if s.is_null() {
        return std::ptr::null_mut();
    }
    // SAFETY: tinyasr returns NUL-terminated strings valid until the object's next call.
    let text = unsafe { CStr::from_ptr(s) }.to_string_lossy();
    env.new_string(text).map_or(std::ptr::null_mut(), |s| s.into_raw())
}

/// The first `count` samples of `pcm`, `count` clamped to the array. Throws on failure.
fn samples(env: &mut JNIEnv, pcm: &JFloatArray, count: jint) -> Option<Vec<f32>> {
    if pcm.is_null() {
        return Some(Vec::new());
    }
    let len = match env.get_array_length(pcm) {
        Ok(len) => count.clamp(0, len.max(0)) as usize,
        Err(_) => {
            throw(env, "could not read the audio array");
            return None;
        }
    };
    let mut out = vec![0f32; len];
    if len > 0 && env.get_float_array_region(pcm, 0, &mut out).is_err() {
        throw(env, "could not copy the audio array");
        return None;
    }
    Some(out)
}

/// The reason tinyasr wrote to its error buffer.
struct ErrBuf([c_char; ERR_LEN]);

impl ErrBuf {
    fn new() -> Self {
        Self([0; ERR_LEN])
    }

    fn as_mut_ptr(&mut self) -> *mut c_char {
        self.0.as_mut_ptr()
    }

    fn throw(&self, env: &mut JNIEnv, fallback: &str) {
        // SAFETY: zero-initialized and written NUL-terminated by tinyasr.
        let text = unsafe { CStr::from_ptr(self.0.as_ptr()) }.to_string_lossy();
        throw(env, if text.is_empty() { fallback } else { &text });
    }
}

/// Monotonic seconds, so sessions measure how long their re-decodes really take.
extern "C" fn clock() -> f64 {
    static START: OnceLock<Instant> = OnceLock::new();
    START.get_or_init(Instant::now).elapsed().as_secs_f64()
}

fn threads(n: jint) -> u32 {
    n.clamp(1, 64) as u32
}

fn beam(n: jint) -> u32 {
    n.clamp(0, 64) as u32
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeVersion(
    _env: JNIEnv,
    _this: JObject,
) -> jint {
    unsafe { capi::tinyasr_version() as jint }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeLoadModel(
    mut env: JNIEnv,
    _this: JObject,
    asr_path: JString,
    vad_path: JString,
    para_path: JString,
    thread_count: jint,
) -> jlong {
    let env = &mut env;
    let Ok(asr) = c_string(env, &asr_path) else { return 0 };
    let Ok(vad) = c_string(env, &vad_path) else { return 0 };
    let Ok(para) = c_string(env, &para_path) else { return 0 };
    let mut err = ErrBuf::new();
    // SAFETY: valid or null C strings, and an error buffer of ERR_LEN bytes.
    let model = unsafe { capi::tinyasr_load_file(ptr(&asr), ptr(&vad), err.as_mut_ptr(), ERR_LEN) };
    if model.is_null() {
        err.throw(env, "could not load the speech model");
        return 0;
    }
    if para.is_some() {
        // SAFETY: as above; nothing uses the new model yet.
        let ok = unsafe { capi::tinyasr_set_para_file(model, ptr(&para), err.as_mut_ptr(), ERR_LEN) };
        if ok != 1 {
            unsafe { capi::tinyasr_free(model) };
            err.throw(env, "could not load the paragraph model");
            return 0;
        }
    }
    unsafe { capi::tinyasr_set_threads(model, threads(thread_count)) };
    model as jlong
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFreeModel(
    _env: JNIEnv,
    _this: JObject,
    handle: jlong,
) {
    unsafe { capi::tinyasr_free(handle as *mut capi::Models) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeModelLanguages(
    mut env: JNIEnv,
    _this: JObject,
    handle: jlong,
) -> jobjectArray {
    let env = &mut env;
    let model = handle as *const capi::Models;
    let count = unsafe { capi::tinyasr_lang_count(model) };
    let class: JClass = match env.find_class("java/lang/String") {
        Ok(c) => c,
        Err(_) => return std::ptr::null_mut(),
    };
    let Ok(array) = env.new_object_array(count as jint, class, JObject::null()) else {
        return std::ptr::null_mut();
    };
    for i in 0..count {
        let raw = java_string(env, unsafe { capi::tinyasr_lang(model, i) });
        // SAFETY: a fresh local reference (or null) from java_string.
        let code = unsafe { JObject::from_raw(raw) };
        if env.set_object_array_element(&array, i as jint, &code).is_err() {
            return std::ptr::null_mut();
        }
        let _ = env.delete_local_ref(code);
    }
    array.into_raw()
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeSessionNew(
    mut env: JNIEnv,
    _this: JObject,
    model: jlong,
    lang: JString,
    beam_width: jint,
    low_cpu: jboolean,
) -> jlong {
    let env = &mut env;
    let Ok(lang) = c_string(env, &lang) else { return 0 };
    let mut err = ErrBuf::new();
    // SAFETY: Kotlin keeps the model alive until its sessions are freed.
    let session = unsafe {
        capi::tinyasr_session_new(
            model as *const capi::Models,
            ptr(&lang),
            Some(clock),
            beam(beam_width),
            (low_cpu != 0) as i32,
            err.as_mut_ptr(),
            ERR_LEN,
        )
    };
    if session.is_null() {
        err.throw(env, "could not start a session");
    }
    session as jlong
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeSessionPush(
    mut env: JNIEnv,
    _this: JObject,
    session: jlong,
    pcm: JFloatArray,
    count: jint,
) -> jstring {
    let env = &mut env;
    let Some(pcm) = samples(env, &pcm, count) else { return std::ptr::null_mut() };
    let json = unsafe { capi::tinyasr_session_push(session as *mut capi::Session, pcm.as_ptr(), pcm.len()) };
    java_string(env, json)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeSessionFinish(
    mut env: JNIEnv,
    _this: JObject,
    session: jlong,
) -> jstring {
    let json = unsafe { capi::tinyasr_session_finish(session as *mut capi::Session) };
    java_string(&mut env, json)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeSessionFree(
    _env: JNIEnv,
    _this: JObject,
    session: jlong,
) {
    unsafe { capi::tinyasr_session_free(session as *mut capi::Session) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFileNew(
    mut env: JNIEnv,
    _this: JObject,
    model: jlong,
    lang: JString,
    beam_width: jint,
) -> jlong {
    let env = &mut env;
    let Ok(lang) = c_string(env, &lang) else { return 0 };
    let mut err = ErrBuf::new();
    // SAFETY: Kotlin keeps the model alive until its files are freed.
    let file = unsafe {
        capi::tinyasr_file_new(model as *const capi::Models, ptr(&lang), beam(beam_width), err.as_mut_ptr(), ERR_LEN)
    };
    if file.is_null() {
        err.throw(env, "could not start a file transcription");
    }
    file as jlong
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFilePush(
    mut env: JNIEnv,
    _this: JObject,
    file: jlong,
    pcm: JFloatArray,
    count: jint,
) {
    if let Some(pcm) = samples(&mut env, &pcm, count) {
        unsafe { capi::tinyasr_file_push(file as *mut capi::FileJob, pcm.as_ptr(), pcm.len()) }
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFileFinish(
    _env: JNIEnv,
    _this: JObject,
    file: jlong,
) {
    unsafe { capi::tinyasr_file_finish(file as *mut capi::FileJob) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFileNext(
    mut env: JNIEnv,
    _this: JObject,
    file: jlong,
) -> jstring {
    let json = unsafe { capi::tinyasr_file_next(file as *mut capi::FileJob) };
    java_string(&mut env, json)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFileProgress(
    _env: JNIEnv,
    _this: JObject,
    file: jlong,
) -> jfloat {
    unsafe { capi::tinyasr_file_progress(file as *const capi::FileJob) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFilePosition(
    _env: JNIEnv,
    _this: JObject,
    file: jlong,
) -> jfloat {
    unsafe { capi::tinyasr_file_position(file as *const capi::FileJob) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeFileFree(
    _env: JNIEnv,
    _this: JObject,
    file: jlong,
) {
    unsafe { capi::tinyasr_file_free(file as *mut capi::FileJob) }
}

/// Reads a whole file; throws with its path on failure.
fn read_file(env: &mut JNIEnv, path: &CString) -> Option<Vec<u8>> {
    let path = path.to_string_lossy();
    match std::fs::read(path.as_ref()) {
        Ok(bytes) => Some(bytes),
        Err(e) => {
            throw(env, &format!("could not read {path}: {e}"));
            None
        }
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeLidLoad(
    mut env: JNIEnv,
    _this: JObject,
    lid_path: JString,
    vad_path: JString,
    thread_count: jint,
) -> jlong {
    let env = &mut env;
    let Ok(lid_path) = c_string(env, &lid_path) else { return 0 };
    let Ok(vad_path) = c_string(env, &vad_path) else { return 0 };
    let Some(lid_path) = lid_path else {
        throw(env, "no language detection model");
        return 0;
    };
    let Some(model) = read_file(env, &lid_path) else { return 0 };
    let vad = match &vad_path {
        Some(path) => match read_file(env, path) {
            Some(bytes) => Some(bytes),
            None => return 0,
        },
        None => None,
    };
    // SAFETY: tinylid copies both buffers.
    let lid = unsafe { capi::tinylid_load(model.as_ptr(), model.len()) };
    if lid.is_null() {
        throw(env, "not a valid language detection model");
        return 0;
    }
    if let Some(vad) = vad {
        if unsafe { capi::tinylid_set_vad(lid, vad.as_ptr(), vad.len()) } != 0 {
            unsafe { capi::tinylid_free(lid) };
            throw(env, "not a valid Silero VAD model");
            return 0;
        }
    }
    unsafe { capi::tinylid_set_threads(lid, threads(thread_count)) };
    lid as jlong
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeLidDetect(
    mut env: JNIEnv,
    _this: JObject,
    lid: jlong,
    pcm: JFloatArray,
    count: jint,
    candidates: JString,
) -> jstring {
    let env = &mut env;
    let Some(pcm) = samples(env, &pcm, count) else { return std::ptr::null_mut() };
    let Ok(candidates) = c_string(env, &candidates) else { return std::ptr::null_mut() };
    let mut lang = [0 as c_char; 64];
    let mut p = 0f32;
    // SAFETY: valid buffers; a null handle returns -1.
    let found = unsafe {
        capi::tinylid_detect(
            lid as *const capi::Lid,
            pcm.as_ptr(),
            pcm.len(),
            ptr(&candidates),
            lang.as_mut_ptr(),
            lang.len(),
            &mut p,
        )
    };
    if found != 1 {
        return std::ptr::null_mut();
    }
    // SAFETY: tinylid wrote a NUL-terminated code.
    let lang = unsafe { CStr::from_ptr(lang.as_ptr()) }.to_string_lossy();
    env.new_string(format!("{lang}|{p}")).map_or(std::ptr::null_mut(), |s| s.into_raw())
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_github_raghavsatyadev_appkit_tinyasr_internal_TinyAsrNative_nativeLidFree(
    _env: JNIEnv,
    _this: JObject,
    lid: jlong,
) {
    unsafe { capi::tinylid_free(lid as *mut capi::Lid) }
}
