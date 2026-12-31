// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! The phone's side: the partition itself, what the bootloader said, properties and the log.

use bootswitch_core::{
    switch::Partition,
    view::{self, Storage},
};
use std::{
    alloc::{alloc_zeroed, dealloc, Layout},
    ffi::{c_char, c_int, c_ulong, CString},
    fs::{self, File, OpenOptions},
    io::{self, Read, Seek, SeekFrom, Write},
    os::{fd::AsRawFd, unix::fs::OpenOptionsExt},
    path::PathBuf,
};

const BLKROSET: c_ulong = 0x125d;
const BLKROGET: c_ulong = 0x125e;
const BLKFLSBUF: c_ulong = 0x1261;
const O_DIRECT: c_int = 0o200000; // on arm64
const LOCK_EX: c_int = 2;

// SAFETY: functions of bionic and liblog as their headers declare them
unsafe extern "C" {
    fn ioctl(fd: c_int, what: c_int, ...) -> c_int;
    fn flock(fd: c_int, how: c_int) -> c_int;
    fn __system_property_set(name: *const c_char, value: *const c_char) -> c_int;
    fn __android_log_write(priority: c_int, tag: *const c_char, text: *const c_char) -> c_int;
}

pub fn log(text: &str) {
    const INFO: c_int = 4;
    if let Ok(text) = CString::new(text) {
        // SAFETY: both texts end with a zero
        unsafe { __android_log_write(INFO, c"bootswitch".as_ptr(), text.as_ptr()) };
    }
}

pub fn set_property(name: &str, value: &str) {
    if let (Ok(n), Ok(v)) = (CString::new(name), CString::new(value)) {
        // SAFETY: both texts end with a zero
        if unsafe { __system_property_set(n.as_ptr(), v.as_ptr()) } != 0 {
            log(&format!("could not set {name}"));
        }
    }
}

/// Held until it is dropped
pub fn lock(dir: &str) -> io::Result<File> {
    let f = OpenOptions::new().create(true).truncate(false).write(true).open(format!("{dir}/lock"))?;
    // SAFETY: an open file
    if unsafe { flock(f.as_raw_fd(), LOCK_EX) } != 0 {
        return Err(io::Error::last_os_error());
    }
    Ok(f)
}

/// What the bootloader told the kernel. Not from properties: those can be changed on the way.
pub struct Bootconfig(String);

impl Bootconfig {
    pub fn read() -> Option<Bootconfig> {
        fs::read_to_string("/proc/bootconfig").ok().map(Bootconfig)
    }
    fn get(&self, name: &str) -> Option<&str> {
        self.0.lines().find_map(|l| {
            let (n, v) = l.split_once('=')?;
            (n.trim() == name).then(|| v.trim().trim_matches('"'))
        })
    }
    pub fn unlocked(&self) -> bool {
        self.get("androidboot.verifiedbootstate") == Some("orange")
    }
    fn slot(&self) -> Option<&str> {
        self.get("androidboot.slot_suffix").filter(|s| ["_a", "_b"].contains(s))
    }
}

/// The partition with the first file system, of the slot the phone runs from. Never the other slot,
/// which an update may be writing at the same time.
pub struct BootPartition {
    path: PathBuf,
    /// "init_boot", or "boot" on a phone without it
    pub name: &'static str,
}

/// Memory for reads past the page cache, which have to start at a multiple of the block size
struct Aligned {
    at: *mut u8,
    layout: Layout,
}
impl Aligned {
    fn new(size: usize) -> Option<Aligned> {
        let layout = Layout::from_size_align(size, 4096).ok().filter(|l| l.size() > 0)?;
        // SAFETY: the size is not 0
        let at = unsafe { alloc_zeroed(layout) };
        (!at.is_null()).then_some(Aligned { at, layout })
    }
    fn bytes(&mut self) -> &mut [u8] {
        // SAFETY: it is ours, of this size, and was set to zeros
        unsafe { std::slice::from_raw_parts_mut(self.at, self.layout.size()) }
    }
}
impl Drop for Aligned {
    fn drop(&mut self) {
        // SAFETY: from alloc_zeroed with this layout
        unsafe { dealloc(self.at, self.layout) };
    }
}

impl BootPartition {
    pub fn open(config: &Bootconfig) -> Option<BootPartition> {
        let slot = config.slot()?;
        ["init_boot", "boot"].into_iter().find_map(|name| {
            let path = PathBuf::from(format!("/dev/block/by-name/{name}{slot}"));
            path.exists().then_some(BootPartition { path, name })
        })
    }
}

impl Storage for BootPartition {
    fn size(&mut self) -> io::Result<u64> {
        File::open(&self.path)?.seek(SeekFrom::End(0))
    }

    fn read_at(&mut self, at: u64, len: usize) -> io::Result<Vec<u8>> {
        let mut f = OpenOptions::new().read(true).custom_flags(O_DIRECT).open(&self.path)?;
        f.seek(SeekFrom::Start(at))?;
        let mut to = Aligned::new(len).ok_or_else(|| io::Error::from(io::ErrorKind::InvalidData))?;
        f.read_exact(to.bytes())?;
        Ok(to.bytes().to_vec())
    }

    fn write_all_at(&mut self, what: &[(u64, &[u8])]) -> io::Result<()> {
        let guard = File::open(&self.path)?;
        let fd = guard.as_raw_fd();
        // Android may keep it read-only. Whatever it was, it is that again afterwards.
        let mut read_only: c_int = 0;
        // SAFETY: one int is written
        unsafe { ioctl(fd, BLKROGET as c_int, &mut read_only) };
        // SAFETY: one int is read
        let allow = |v: c_int| unsafe { ioctl(fd, BLKROSET as c_int, &v) };
        if read_only != 0 {
            allow(0);
        }
        let done = (|| {
            let mut f = OpenOptions::new().write(true).open(&self.path)?;
            for (at, part) in what {
                f.seek(SeekFrom::Start(*at))?;
                f.write_all(part)?;
            }
            f.sync_all()?;
            // SAFETY: takes no argument
            unsafe { ioctl(f.as_raw_fd(), BLKFLSBUF as c_int, 0) };
            Ok(())
        })();
        if read_only != 0 {
            allow(1);
        }
        done
    }
}

impl Partition for BootPartition {
    fn read(&mut self) -> io::Result<Vec<u8>> {
        view::read(self)
    }
    fn write(&mut self, image: &[u8]) -> io::Result<()> {
        view::write(self, image)
    }
}
