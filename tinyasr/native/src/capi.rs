//! The parts of tinyasr's C API (include/tinyasr.h, include/tinylid.h) that the bridge uses.

use std::ffi::{c_char, c_int};

// Links the rlib that defines the symbols below.
use tinyasr as _;

#[repr(C)]
pub struct Models {
    _private: [u8; 0],
}

#[repr(C)]
pub struct Session {
    _private: [u8; 0],
}

#[repr(C)]
pub struct FileJob {
    _private: [u8; 0],
}

#[repr(C)]
pub struct Lid {
    _private: [u8; 0],
}

unsafe extern "C" {
    pub fn tinyasr_version() -> u32;
    pub fn tinyasr_load_file(asr: *const c_char, vad: *const c_char, err: *mut c_char, err_len: usize) -> *mut Models;
    pub fn tinyasr_set_para_file(m: *mut Models, para: *const c_char, err: *mut c_char, err_len: usize) -> c_int;
    pub fn tinyasr_set_threads(m: *mut Models, threads: u32);
    pub fn tinyasr_free(m: *mut Models);
    pub fn tinyasr_lang_count(m: *const Models) -> u32;
    pub fn tinyasr_lang(m: *const Models, i: u32) -> *const c_char;

    pub fn tinyasr_session_new(
        m: *const Models,
        lang: *const c_char,
        clock: Option<extern "C" fn() -> f64>,
        beam: u32,
        low_cpu: c_int,
        err: *mut c_char,
        err_len: usize,
    ) -> *mut Session;
    pub fn tinyasr_session_push(s: *mut Session, pcm: *const f32, n: usize) -> *const c_char;
    pub fn tinyasr_session_finish(s: *mut Session) -> *const c_char;
    pub fn tinyasr_session_free(s: *mut Session);

    pub fn tinyasr_file_new(
        m: *const Models,
        lang: *const c_char,
        beam: u32,
        err: *mut c_char,
        err_len: usize,
    ) -> *mut FileJob;
    pub fn tinyasr_file_push(f: *mut FileJob, pcm: *const f32, n: usize);
    pub fn tinyasr_file_finish(f: *mut FileJob);
    pub fn tinyasr_file_next(f: *mut FileJob) -> *const c_char;
    pub fn tinyasr_file_progress(f: *const FileJob) -> f32;
    pub fn tinyasr_file_position(f: *const FileJob) -> f32;
    pub fn tinyasr_file_free(f: *mut FileJob);

    pub fn tinylid_load(model: *const u8, len: usize) -> *mut Lid;
    pub fn tinylid_set_vad(m: *mut Lid, vad: *const u8, len: usize) -> i32;
    pub fn tinylid_set_threads(m: *mut Lid, threads: u32);
    pub fn tinylid_detect(
        m: *const Lid,
        audio: *const f32,
        n: usize,
        candidates: *const c_char,
        lang_out: *mut c_char,
        lang_len: usize,
        p_out: *mut f32,
    ) -> i32;
    pub fn tinylid_free(m: *mut Lid);
}
