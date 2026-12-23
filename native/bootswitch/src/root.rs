// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! With and without KernelSU-Next.

use crate::{
    boot_image::BootImage,
    cpio::{Archive, Entry},
    Error, Result,
};

const INIT: &str = "init";
const REAL_INIT: &str = "init.real";
const MODULE: &str = "kernelsu.ko";
/// What other ways of rooting leave in there
const FOREIGN: [&str; 4] = [".backup", ".backup/.magisk", "overlay.d", "kpimg"];

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum State {
    Off,
    On,
    /// Neither: changed by something else, not touched
    Other,
}

pub fn state(files: &Archive) -> State {
    if FOREIGN.iter().any(|f| files.has(f)) {
        return State::Other;
    }
    match (files.has(INIT), files.has(REAL_INIT), files.has(MODULE)) {
        (true, false, false) => State::Off,
        (true, true, true) => State::On,
        _ => State::Other,
    }
}

/// KernelSU-Next as this build of the ROM was made with, for its own kernel: an archive with its
/// init, its kernel module, and two lines: the build it belongs to and KernelSU-Next's version.
pub struct Pack {
    init: Vec<u8>,
    module: Vec<u8>,
    pub build: String,
    pub kernelsu: String,
}

impl Pack {
    pub fn parse(d: &[u8]) -> Result<Pack> {
        let mut files = Archive::parse(d).ok_or(Error::NoPack)?;
        let mut part = |name: &str| files.0.remove(name.as_bytes()).map(|e| e.data).ok_or(Error::NoPack);
        let (init, module, version) = (part(INIT)?, part(MODULE)?, part("version")?);
        let version = String::from_utf8(version).map_err(|_| Error::NoPack)?;
        let [build, kernelsu] = version.lines().collect::<Vec<_>>()[..] else { return Err(Error::NoPack) };
        let word = |s: &str| !s.is_empty() && !s.contains(char::is_whitespace);
        // Both are programs for this processor (ELF, 64 bit, little endian, AArch64)
        let program = |d: &[u8]| d.starts_with(b"\x7fELF\x02\x01") && d.get(18..20) == Some(&[0xb7, 0]);
        if !word(build) || !word(kernelsu) || !program(&init) || !program(&module) {
            return Err(Error::NoPack);
        }
        Ok(Pack { init, module, build: build.into(), kernelsu: kernelsu.into() })
    }
}

/// The clean image with root in it
pub fn add(image: &BootImage, pack: &Pack) -> Result<Vec<u8>> {
    if state(&image.files) != State::Off {
        return Err(Error::Foreign);
    }
    let mut files = image.files.clone();
    let real = files.0.remove(INIT.as_bytes()).ok_or(Error::BadImage)?;
    files.0.insert(REAL_INIT.into(), real);
    files.0.insert(INIT.into(), Entry::program(pack.init.clone()));
    files.0.insert(MODULE.into(), Entry::program(pack.module.clone()));
    image.with(&files)
}

/// The image with root taken out of it. `kept`: the clean one from before, if it is still there; it
/// is used, to the byte, when it is the same without root.
pub fn remove(image: &BootImage, kept: Option<&[u8]>) -> Result<Vec<u8>> {
    if state(&image.files) != State::On {
        return Err(Error::Foreign);
    }
    let mut files = image.files.clone();
    let real = files.0.remove(REAL_INIT.as_bytes()).ok_or(Error::BadImage)?;
    files.0.remove(MODULE.as_bytes());
    files.0.insert(INIT.into(), real);
    let clean = image.with(&files)?;
    if let Some(kept) = kept {
        if BootImage::parse(kept).is_ok_and(|k| BootImage::parse(&clean).is_ok_and(|c| k.same_as(&c))) {
            return Ok(kept.to_vec());
        }
    }
    Ok(clean)
}
