// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! An init_boot partition: a boot image header of version 4, the packed first file system, and at
//! the very end Android Verified Boot's footer, which says where its data about the image lies.

use crate::{be64, cpio::Archive, le32, lz4, Error, Result};

const PAGE: usize = 4096;
const RAMDISK_SIZE: usize = 12;
const VERSION: usize = 40;
const SIGNATURE_SIZE: usize = 1580;
const FOOTER: usize = 64;

pub struct BootImage<'a> {
    /// The whole partition
    pub bytes: &'a [u8],
    pub files: Archive,
    /// Verified Boot's data, kept as it is. An unlocked bootloader reads it and goes on although it
    /// does not match a changed image any more.
    vbmeta: Option<&'a [u8]>,
}

impl<'a> BootImage<'a> {
    pub fn parse(bytes: &'a [u8]) -> Result<BootImage<'a>> {
        Self::read(bytes).ok_or(Error::BadImage)
    }

    fn read(bytes: &'a [u8]) -> Option<BootImage<'a>> {
        // The size of a kernel is 0 here, and a signature would be of the whole
        let known = bytes.get(..8)? == b"ANDROID!"
            && le32(bytes, 8)? == 0
            && le32(bytes, VERSION)? == 4
            && le32(bytes, SIGNATURE_SIZE)? == 0;
        if !known {
            return None;
        }
        let end = PAGE.checked_add(le32(bytes, RAMDISK_SIZE)? as usize)?;
        let files = Archive::parse(&lz4::unpack(bytes.get(PAGE..end)?)?)?;
        let footer = bytes.len().checked_sub(FOOTER)?;
        let vbmeta = if bytes.get(footer..footer + 4)? == b"AVBf" {
            let (at, size) = (usize::try_from(be64(bytes, footer + 20)?).ok()?, usize::try_from(be64(bytes, footer + 28)?).ok()?);
            if at < end {
                return None;
            }
            Some(bytes.get(at..at.checked_add(size)?).filter(|_| at + size <= footer)?)
        } else {
            None
        };
        Some(BootImage { bytes, files, vbmeta })
    }

    /// The same image with other files in it, as big as the partition
    pub fn with(&self, files: &Archive) -> Result<Vec<u8>> {
        let ramdisk = lz4::pack(&files.write());
        let size = (PAGE + ramdisk.len()).next_multiple_of(PAGE);
        let vbmeta = self.vbmeta.unwrap_or(&[]);
        let footer = self.bytes.len() - FOOTER;
        if size + vbmeta.len() > footer {
            return Err(Error::TooBig);
        }
        let mut out = vec![0; self.bytes.len()];
        out[..PAGE].copy_from_slice(&self.bytes[..PAGE]);
        out[RAMDISK_SIZE..RAMDISK_SIZE + 4].copy_from_slice(&(ramdisk.len() as u32).to_le_bytes());
        out[PAGE..PAGE + ramdisk.len()].copy_from_slice(&ramdisk);
        if self.vbmeta.is_some() {
            out[size..size + vbmeta.len()].copy_from_slice(vbmeta);
            out[footer..].copy_from_slice(&self.bytes[footer..]);
            // Where the image ends, and right after it the data
            for at in [footer + 12, footer + 20] {
                out[at..at + 8].copy_from_slice(&(size as u64).to_be_bytes());
            }
        }
        // Read it again as the bootloader and the kernel will
        let again = BootImage::parse(&out)?;
        if again.files != *files || again.vbmeta != self.vbmeta {
            return Err(Error::BadImage);
        }
        Ok(out)
    }

    /// Whether both start the phone the same way: all but how the files were packed
    pub fn same_as(&self, other: &BootImage) -> bool {
        let head = |b: &'a [u8]| (&b[..RAMDISK_SIZE], &b[RAMDISK_SIZE + 4..PAGE]);
        let theirs = (&other.bytes[..RAMDISK_SIZE], &other.bytes[RAMDISK_SIZE + 4..PAGE]);
        self.bytes.len() == other.bytes.len() && head(self.bytes) == theirs && self.files == other.files && self.vbmeta == other.vbmeta
    }
}
