// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! LZ4 in the legacy frame the kernel reads its first file system from: a magic number, then blocks
//! of up to 8 MiB, each with its packed size in front.

use crate::le32;

const MAGIC: u32 = 0x184C_2102;
const BLOCK: usize = 8 << 20;
/// More than any first file system needs; a broken image must not fill the memory
const MOST: usize = 64 << 20;

/// A match has at least four bytes, starts no later than twelve before the end, and leaves the last
/// five as they are: the format's rules, which let a decoder copy in big steps.
const MIN_MATCH: usize = 4;
const LAST_START: usize = 12;
const LAST_LITERALS: usize = 5;

pub fn unpack(d: &[u8]) -> Option<Vec<u8>> {
    if le32(d, 0)? != MAGIC {
        return None;
    }
    let (mut out, mut at) = (Vec::new(), 4);
    while at < d.len() {
        let n = le32(d, at)? as usize;
        at += 4;
        let end = at.checked_add(n)?;
        unpack_block(d.get(at..end)?, &mut out)?;
        at = end;
    }
    Some(out)
}

// A length continues in bytes of 255 until one that is less
fn length(d: &[u8], at: &mut usize, start: usize) -> Option<usize> {
    let mut n = start;
    if start == 15 {
        loop {
            let b = *d.get(*at)?;
            *at += 1;
            n += b as usize;
            if b != 255 {
                break;
            }
        }
    }
    Some(n)
}

fn unpack_block(d: &[u8], out: &mut Vec<u8>) -> Option<()> {
    let (first, mut at) = (out.len(), 0);
    loop {
        let token = *d.get(at)? as usize;
        at += 1;
        let n = length(d, &mut at, token >> 4)?;
        let end = at.checked_add(n)?;
        out.extend_from_slice(d.get(at..end)?);
        at = end;
        if out.len() > MOST {
            return None;
        }
        if at == d.len() {
            return Some(());
        }
        let back = u16::from_le_bytes([*d.get(at)?, *d.get(at + 1)?]) as usize;
        at += 2;
        let n = length(d, &mut at, token & 15)? + MIN_MATCH;
        if back == 0 || back > out.len() - first || out.len() + n > MOST {
            return None;
        }
        let from = out.len() - back;
        if back >= n {
            out.extend_from_within(from..from + n);
        } else {
            // It repeats itself: byte by byte, reading what was just written
            for i in from..from + n {
                out.push(out[i]);
            }
        }
    }
}

pub fn pack(d: &[u8]) -> Vec<u8> {
    let mut out = MAGIC.to_le_bytes().to_vec();
    for block in d.chunks(BLOCK) {
        let packed = pack_block(block);
        out.extend_from_slice(&(packed.len() as u32).to_le_bytes());
        out.extend_from_slice(&packed);
    }
    out
}

fn put_length(out: &mut Vec<u8>, n: usize) {
    if n >= 15 {
        let rest = n - 15;
        out.resize(out.len() + rest / 255, 255);
        out.push((rest % 255) as u8);
    }
}

fn put(out: &mut Vec<u8>, literals: &[u8], found: Option<(usize, usize)>) {
    let n = found.map_or(0, |f| f.1 - MIN_MATCH);
    out.push(((literals.len().min(15) << 4) | n.min(15)) as u8);
    put_length(out, literals.len());
    out.extend_from_slice(literals);
    if let Some((back, _)) = found {
        out.extend_from_slice(&(back as u16).to_le_bytes());
        put_length(out, n);
    }
}

fn pack_block(d: &[u8]) -> Vec<u8> {
    const BITS: u32 = 16;
    const NONE: u32 = u32::MAX;
    let mut out = Vec::with_capacity(d.len() / 2);
    let mut seen = vec![NONE; 1 << BITS];
    let word = |at: usize| u32::from_le_bytes([d[at], d[at + 1], d[at + 2], d[at + 3]]);
    let hash = |w: u32| (w.wrapping_mul(2_654_435_761) >> (32 - BITS)) as usize;
    let (mut at, mut from) = (0, 0);
    while at + LAST_START <= d.len() {
        let w = word(at);
        let before = std::mem::replace(&mut seen[hash(w)], at as u32);
        let old = before as usize;
        if before == NONE || at - old > 0xffff || word(old) != w {
            at += 1;
            continue;
        }
        let most = d.len() - LAST_LITERALS - at;
        let n = (MIN_MATCH..most).find(|&i| d[old + i] != d[at + i]).unwrap_or(most.max(MIN_MATCH));
        put(&mut out, &d[from..at], Some((at - old, n)));
        at += n;
        from = at;
    }
    put(&mut out, &d[from..], None);
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    fn noise(n: usize, kinds: u32) -> Vec<u8> {
        let mut x = 0x2545_f491u32;
        (0..n)
            .map(|_| {
                x ^= x << 13;
                x ^= x >> 17;
                x ^= x << 5;
                (x % kinds) as u8
            })
            .collect()
    }

    #[test]
    fn comes_back_as_it_was() {
        for n in (0..70).chain([255, 256, 270, 4096, 70_000, BLOCK - 1, BLOCK, BLOCK + 1, 2 * BLOCK + 77]) {
            for d in [vec![7; n], noise(n, 2), noise(n, 256), noise(n, 5).repeat(2)] {
                if d.len() <= MOST {
                    assert_eq!(unpack(&pack(&d)).as_deref(), Some(&d[..]), "{n} bytes");
                }
            }
        }
    }

    #[test]
    fn broken_data_is_refused() {
        let good = pack(&noise(5000, 3));
        assert!(unpack(&[]).is_none());
        assert!(unpack(&good[1..]).is_none());
        for cut in [5, 7, 9, 100, good.len() - 1] {
            assert!(unpack(&good[..cut]).is_none(), "cut at {cut}");
        }
        // Any change of a byte: an error or other data, never a panic
        for i in 0..good.len() {
            for by in [1, 0x80, 0xff] {
                let mut d = good.clone();
                d[i] ^= by;
                let _ = unpack(&d);
            }
        }
    }
}
