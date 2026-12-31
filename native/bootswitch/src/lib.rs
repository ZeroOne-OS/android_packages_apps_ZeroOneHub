// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! Puts KernelSU-Next into an init_boot image and takes it out again, all in memory. On phones without
//! init_boot the same is done to boot, whose kernel is left alone (view.rs).
//!
//! init_boot holds one thing: the small file system the kernel starts from, a cpio archive packed
//! with LZ4. Its /init is the first program that runs. With root, /init is KernelSU's own, which
//! loads kernelsu.ko and goes on with the real one, kept beside it as /init.real. Nothing else
//! differs, so taking those two files out gives back what the ROM was built with.
//!
//! An image comes from a partition and is trusted with nothing: every size is checked, and what is
//! not exactly as expected is refused rather than guessed at.

pub mod boot_image;
pub mod cpio;
pub mod lz4;
pub mod root;
pub mod switch;
pub mod view;

/// Why something was not done. The Hub shows a text for each, by [`Error::code`].
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Error {
    /// The bootloader is locked: it would refuse a changed image, and the phone would not start
    Locked,
    /// This build of the ROM came without KernelSU
    NoPack,
    /// Not a boot image of the kind this knows
    BadImage,
    /// Something else is in there already, Magisk for example
    Foreign,
    /// It does not fit into the partition
    TooBig,
    /// The partition can't be read or opened
    Device,
    /// The copy of the clean image could not be kept, so nothing was changed
    Storage,
    /// Writing failed; what was there before is back
    NotWritten,
    /// Writing failed, and so did putting back what was there before
    Damaged,
}

impl Error {
    pub fn code(self) -> &'static str {
        match self {
            Error::Locked => "locked",
            Error::NoPack => "no_pack",
            Error::BadImage => "bad_image",
            Error::Foreign => "foreign",
            Error::TooBig => "too_big",
            Error::Device => "device",
            Error::Storage => "storage",
            Error::NotWritten => "not_written",
            Error::Damaged => "damaged",
        }
    }
}

pub type Result<T> = std::result::Result<T, Error>;

pub(crate) fn le32(d: &[u8], at: usize) -> Option<u32> {
    Some(u32::from_le_bytes(d.get(at..at.checked_add(4)?)?.try_into().ok()?))
}

pub(crate) fn be64(d: &[u8], at: usize) -> Option<u64> {
    Some(u64::from_be_bytes(d.get(at..at.checked_add(8)?)?.try_into().ok()?))
}
