// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! The part of a partition this program works with.
//!
//! init_boot is taken as a whole. A phone without init_boot keeps the first file system in boot,
//! behind the kernel. What is read then leaves the kernel out: the header, up to [`WINDOW`] bytes from
//! the end of the kernel on, and the last page with Verified Boot's footer. Writing puts the same
//! parts back where they came from, so no byte of the kernel can ever be written.

use crate::le32;
use std::io;

pub const PAGE: usize = 4096;
/// From the end of the kernel on. A first file system has a few MiB, and init_boot 8 in all.
pub const WINDOW: usize = 32 << 20;

/// How many bytes of the partition the view leaves out between the header and the first file system
pub fn kernel_room(header: &[u8]) -> Option<usize> {
    (le32(header, 8)? as usize).checked_next_multiple_of(PAGE)
}

/// Where a part of the view lies in the partition
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Part {
    pub at: u64,
    pub len: usize,
}

/// The parts, in the order they have in the view. Nothing for what is no boot image of the kind this
/// knows, or one whose sizes can't be right.
pub fn parts(header: &[u8], size: u64) -> Option<Vec<Part>> {
    let page = PAGE as u64;
    if header.get(..8)? != b"ANDROID!" || le32(header, 40)? != 4 || size & (page - 1) != 0 {
        return None;
    }
    let from = page + kernel_room(header)? as u64;
    let rest = size.checked_sub(from).filter(|&r| r >= page)?;
    let window = WINDOW as u64;
    let mut all = vec![Part { at: 0, len: PAGE }];
    if from == page && rest <= window {
        all[0].len = size as usize;
    } else if rest <= window {
        all.push(Part { at: from, len: rest as usize });
    } else {
        all.push(Part { at: from, len: WINDOW });
        all.push(Part { at: size - page, len: PAGE });
    }
    Some(all)
}

/// A block device. Every position and length is a multiple of [`PAGE`].
pub trait Storage {
    fn size(&mut self) -> io::Result<u64>;
    /// From the storage itself, so that reading after a write says what is really there
    fn read_at(&mut self, at: u64, len: usize) -> io::Result<Vec<u8>>;
    /// Returns once all of it is really stored
    fn write_all_at(&mut self, what: &[(u64, &[u8])]) -> io::Result<()>;
}

pub fn read(from: &mut dyn Storage) -> io::Result<Vec<u8>> {
    let size = from.size()?;
    let header = from.read_at(0, PAGE)?;
    // Of an unknown image the header is enough to refuse it
    let Some(parts) = parts(&header, size) else { return Ok(header) };
    let mut all = Vec::with_capacity(parts.iter().map(|p| p.len).sum());
    for p in parts {
        all.extend(from.read_at(p.at, p.len)?);
    }
    Ok(all)
}

pub fn write(to: &mut dyn Storage, view: &[u8]) -> io::Result<()> {
    let bad = || io::Error::from(io::ErrorKind::InvalidData);
    let parts = parts(view, to.size()?).ok_or_else(bad)?;
    let (mut what, mut rest) = (Vec::new(), view);
    for p in parts {
        let (part, after) = rest.split_at_checked(p.len).ok_or_else(bad)?;
        what.push((p.at, part));
        rest = after;
    }
    if !rest.is_empty() {
        return Err(bad());
    }
    to.write_all_at(&what)
}
