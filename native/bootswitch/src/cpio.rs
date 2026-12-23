// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! The archive the kernel unpacks into its first file system ("newc" cpio).

use std::collections::BTreeMap;

const HEAD: usize = 110;
const END: &[u8] = b"TRAILER!!!";
const KIND: u32 = 0o170_000;
const FILE: u32 = 0o100_000;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Entry {
    pub mode: u32,
    pub uid: u32,
    pub gid: u32,
    /// Of a device node: its major and minor number
    pub device: (u32, u32),
    pub data: Vec<u8>,
}

impl Entry {
    pub fn program(data: Vec<u8>) -> Entry {
        Entry { mode: FILE | 0o755, uid: 0, gid: 0, device: (0, 0), data }
    }
}

/// Every file by its path. A path that comes twice is what the kernel makes of it: the last one.
#[derive(Debug, Clone, Default, PartialEq, Eq)]
pub struct Archive(pub BTreeMap<Vec<u8>, Entry>);

fn padded(n: usize) -> Option<usize> {
    Some(n.checked_add(3)? & !3)
}

impl Archive {
    pub fn parse(d: &[u8]) -> Option<Archive> {
        let (mut all, mut at) = (BTreeMap::new(), 0usize);
        loop {
            let head = d.get(at..at.checked_add(HEAD)?)?;
            if &head[..6] != b"070701" {
                return None;
            }
            let field = |i: usize| {
                let hex = &head[6 + 8 * i..14 + 8 * i];
                // from_str_radix would take a sign as well
                hex.iter().all(u8::is_ascii_hexdigit).then(|| u32::from_str_radix(std::str::from_utf8(hex).ok()?, 16).ok())?
            };
            let (mode, links, size, name_size) = (field(1)?, field(4)?, field(6)? as usize, field(11)? as usize);
            let name_at = at + HEAD;
            let name_end = name_at.checked_add(name_size)?;
            let (&zero, name) = d.get(name_at..name_end)?.split_last()?;
            let data_at = padded(name_end)?;
            let data_end = data_at.checked_add(size)?;
            let data = d.get(data_at..data_end)?;
            if zero != 0 || name.is_empty() {
                return None;
            }
            if name == END {
                // Nothing may follow but the zeros that fill it up
                return d[data_end..].iter().all(|&b| b == 0).then_some(Archive(all));
            }
            // A file under two names keeps its data with only one of them
            if mode & KIND == FILE && links > 1 {
                return None;
            }
            let entry = Entry { mode, uid: field(2)?, gid: field(3)?, device: (field(9)?, field(10)?), data: data.to_vec() };
            all.insert(name.to_vec(), entry);
            at = padded(data_end)?;
        }
    }

    pub fn write(&self) -> Vec<u8> {
        let mut out = Vec::with_capacity(self.0.values().map(|e| e.data.len() + 256).sum());
        let end = Entry { mode: 0o755, uid: 0, gid: 0, device: (0, 0), data: vec![] };
        let last = [(END, &end)];
        let all = self.0.iter().map(|(n, e)| (&n[..], e)).chain(last);
        for (i, (name, e)) in all.enumerate() {
            let fields = [
                300_000 + i as u32, e.mode, e.uid, e.gid, 1, 0, e.data.len() as u32, 0, 0, e.device.0, e.device.1,
                name.len() as u32 + 1, 0,
            ];
            out.extend_from_slice(b"070701");
            for f in fields {
                out.extend_from_slice(format!("{f:08x}").as_bytes());
            }
            out.extend_from_slice(name);
            out.push(0);
            out.resize(out.len().next_multiple_of(4), 0);
            out.extend_from_slice(&e.data);
            out.resize(out.len().next_multiple_of(4), 0);
        }
        out
    }

    pub fn get(&self, name: &str) -> Option<&Entry> {
        self.0.get(name.as_bytes())
    }
    pub fn has(&self, name: &str) -> bool {
        self.get(name).is_some()
    }
}
