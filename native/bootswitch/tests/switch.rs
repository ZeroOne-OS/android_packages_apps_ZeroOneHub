// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! The switch against a partition that can fail, and against images of a real build: with
//! BOOTSWITCH_CLEAN, BOOTSWITCH_ROOTED (what KernelSU-Next's own ksud made of it) and BOOTSWITCH_PACK,
//! and BOOTSWITCH_BOOT, the boot.img of a phone without init_boot (BOOTSWITCH_BOOT_ROOTED: by ksud).

use bootswitch_core::{
    boot_image::BootImage,
    cpio::{Archive, Entry},
    lz4,
    root::{self, Pack, State},
    switch::{Partition, Switch},
    view::{self, Part, Storage},
    Error,
};
use std::{fs, io, path::PathBuf};

const SIZE: usize = 1 << 20;

/// Bytes that do not get smaller, the same ones for the same name
fn noise(what: &str, n: usize) -> impl Iterator<Item = u8> {
    let mut x = what.bytes().fold(0x9e37_79b9u32, |h, b| (h ^ b as u32).wrapping_mul(16_777_619)) | 1;
    (0..n).map(move |_| {
        x ^= x << 13;
        x ^= x >> 17;
        x ^= x << 5;
        x as u8
    })
}

fn program(what: &str, n: usize) -> Vec<u8> {
    let mut d = b"\x7fELF\x02\x01\x01\0\0\0\0\0\0\0\0\0\x03\0\xb7\0".to_vec();
    d.extend(noise(what, n));
    d
}

fn image_of(files: &Archive, footer: bool) -> Vec<u8> {
    let packed = lz4::pack(&files.write());
    let mut d = vec![0; SIZE];
    d[..8].copy_from_slice(b"ANDROID!");
    d[12..16].copy_from_slice(&(packed.len() as u32).to_le_bytes());
    d[16..20].copy_from_slice(&0x2200_01acu32.to_le_bytes());
    d[40] = 4;
    d[4096..4096 + packed.len()].copy_from_slice(&packed);
    if footer {
        let end = (4096 + packed.len()).next_multiple_of(4096);
        d[end..end + 768].fill(0x5a);
        let f = SIZE - 64;
        d[f..f + 4].copy_from_slice(b"AVBf");
        d[f + 7] = 1;
        for (at, v) in [(12, end), (20, end), (28, 768)] {
            d[f + at..f + at + 8].copy_from_slice(&(v as u64).to_be_bytes());
        }
    }
    d
}

fn clean(build: &str) -> Vec<u8> {
    let mut a = Archive::default();
    a.0.insert(b"init".to_vec(), Entry { mode: 0o100750, uid: 0, gid: 0, device: (0, 0), data: program("android", 90_000) });
    a.0.insert(b"dev".to_vec(), Entry { mode: 0o40755, uid: 0, gid: 0, device: (0, 0), data: vec![] });
    a.0.insert(b"dev/null".to_vec(), Entry { mode: 0o20644, uid: 0, gid: 0, device: (1, 3), data: vec![] });
    a.0.insert(b"system/etc/ramdisk/build.prop".to_vec(), Entry { mode: 0o100644, uid: 0, gid: 0, device: (0, 0), data: build.into() });
    image_of(&a, true)
}

fn pack(build: &str) -> Vec<u8> {
    let mut a = Archive::default();
    a.0.insert(b"init".to_vec(), Entry::program(program("ksuinit", 30_000)));
    a.0.insert(b"kernelsu.ko".to_vec(), Entry::program(program(build, 20_000)));
    a.0.insert(b"version".to_vec(), Entry::program(format!("{build}\nv3.4.2\n").into()));
    a.write()
}

#[derive(Default)]
struct Fake {
    now: Vec<u8>,
    writes: usize,
    /// The writes that go wrong, counted from 1: the start of it is stored, then nonsense
    broken: Vec<usize>,
    /// ...and these say so
    says: bool,
}
impl Partition for Fake {
    fn read(&mut self) -> io::Result<Vec<u8>> {
        Ok(self.now.clone())
    }
    fn write(&mut self, image: &[u8]) -> io::Result<()> {
        self.writes += 1;
        if self.broken.contains(&self.writes) {
            self.now[..4200].copy_from_slice(&image[..4200]);
            self.now[4200..4300].fill(0);
            return if self.says { Err(io::ErrorKind::Other.into()) } else { Ok(()) };
        }
        self.now.copy_from_slice(image);
        Ok(())
    }
}

struct Phone {
    dir: PathBuf,
    part: Fake,
    unlocked: bool,
}
impl Phone {
    fn new(name: &str, build: &str) -> Phone {
        let dir = std::env::temp_dir().join(format!("bootswitch-{}-{name}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let mut p = Phone { dir, part: Fake::default(), unlocked: true };
        p.install(build);
        p
    }
    /// An update of the ROM
    fn install(&mut self, build: &str) {
        self.part.now = clean(build);
        fs::write(self.dir.join("root.cpio"), pack(build)).unwrap();
    }
    fn switch(&mut self) -> Switch<'_> {
        Switch { partition: &mut self.part, data: self.dir.clone(), pack: self.dir.join("root.cpio"), unlocked: self.unlocked }
    }
    fn state(&self) -> State {
        root::state(&BootImage::parse(&self.part.now).unwrap().files)
    }
}
impl Drop for Phone {
    fn drop(&mut self) {
        let _ = fs::remove_dir_all(&self.dir);
    }
}

#[test]
fn on_and_off_again() {
    let mut p = Phone::new("onoff", "one");
    let before = p.part.now.clone();
    assert_eq!(p.switch().started().unwrap().state, State::Off);
    assert_eq!(p.part.writes, 0);
    assert_eq!(p.switch().on().unwrap().state, State::On);
    let files = BootImage::parse(&p.part.now).unwrap().files;
    assert_eq!(files.get("init.real"), BootImage::parse(&before).unwrap().files.get("init"));
    assert_eq!(files.get("init").unwrap().data, program("ksuinit", 30_000));
    assert_eq!(files.get("kernelsu.ko").unwrap().data, program("one", 20_000));
    // Again: nothing to do
    p.switch().on().unwrap();
    assert!(!p.switch().started().unwrap().again);
    assert_eq!(p.part.writes, 1);
    assert_eq!(p.switch().off().unwrap().state, State::Off);
    assert!(p.part.now == before, "the clean image is back to the byte");
    p.switch().off().unwrap();
    assert_eq!(p.part.writes, 2);
}

#[test]
fn off_without_the_kept_image() {
    for how in ["gone", "of another build", "broken"] {
        let mut p = Phone::new("lost", "one");
        let before = p.part.now.clone();
        p.switch().on().unwrap();
        let kept = p.dir.join("clean.img");
        match how {
            "gone" => fs::remove_file(kept).unwrap(),
            "broken" => fs::write(kept, &before[..5000]).unwrap(),
            _ => fs::write(kept, clean("two")).unwrap(),
        }
        p.switch().off().unwrap();
        let (now, was) = (BootImage::parse(&p.part.now).unwrap(), BootImage::parse(&before).unwrap());
        assert!(now.same_as(&was), "{how}");
    }
}

#[test]
fn an_update_of_the_rom() {
    let mut p = Phone::new("ota", "one");
    p.switch().on().unwrap();
    p.install("two");
    let shown = p.switch().started().unwrap();
    assert!(shown.again && shown.state == State::On);
    // The module of the new build, not the old one
    assert_eq!(BootImage::parse(&p.part.now).unwrap().files.get("kernelsu.ko").unwrap().data, program("two", 20_000));
    assert!(!p.switch().started().unwrap().again);
    p.switch().off().unwrap();
    assert!(p.part.now == clean("two"));
    p.install("three");
    assert_eq!(p.switch().started().unwrap().state, State::Off);
}

#[test]
fn a_clean_image_put_back_by_hand_means_off() {
    let mut p = Phone::new("hand", "one");
    p.switch().on().unwrap();
    p.part.now = clean("one");
    for _ in 0..3 {
        assert_eq!(p.switch().started().unwrap().state, State::Off);
    }
    // The same after an update that did not start with root
    p.switch().on().unwrap();
    p.install("two");
    assert!(p.switch().started().unwrap().again);
    p.part.now = clean("two");
    assert_eq!(p.switch().started().unwrap().state, State::Off);
    p.install("three");
    assert_eq!(p.switch().started().unwrap().state, State::Off);
}

#[test]
fn rooted_from_a_computer() {
    let mut p = Phone::new("computer", "one");
    let image = clean("one");
    p.part.now = root::add(&BootImage::parse(&image).unwrap(), &Pack::parse(&pack("one")).unwrap()).unwrap();
    assert_eq!(p.switch().started().unwrap().state, State::On);
    p.install("two");
    assert!(p.switch().started().unwrap().again);
    p.switch().off().unwrap();
    assert_eq!(p.state(), State::Off);
}

#[test]
fn a_write_that_goes_wrong() {
    for says in [true, false] {
        let mut p = Phone::new("write", "one");
        let before = p.part.now.clone();
        p.part.says = says;
        p.part.broken = vec![1];
        assert_eq!(p.switch().on(), Err(Error::NotWritten));
        assert!(p.part.now == before);
        // It does not try by itself after the next start
        assert_eq!(p.switch().started().unwrap().state, State::Off);
        assert_eq!(p.part.writes, 2);
        // Putting it back fails once as well
        p.part.writes = 0;
        p.part.broken = vec![1, 2];
        assert_eq!(p.switch().on(), Err(Error::NotWritten));
        assert!(p.part.now == before);
        p.part.writes = 0;
        p.part.broken = vec![1, 2, 3];
        assert_eq!(p.switch().on(), Err(Error::Damaged));
        // Off, the same
        p.part.now = before.clone();
        p.part.broken = vec![];
        p.switch().on().unwrap();
        let rooted = p.part.now.clone();
        p.part.writes = 0;
        p.part.broken = vec![1];
        assert_eq!(p.switch().off(), Err(Error::NotWritten));
        assert!(p.part.now == rooted);
        assert_eq!(p.switch().started().unwrap().state, State::On);
    }
}

#[test]
fn refusals_write_nothing() {
    let mut p = Phone::new("refuse", "one");
    p.unlocked = false;
    assert_eq!(p.switch().on(), Err(Error::Locked));
    p.unlocked = true;
    fs::remove_file(p.dir.join("root.cpio")).unwrap();
    assert_eq!(p.switch().on(), Err(Error::NoPack));
    fs::write(p.dir.join("root.cpio"), &pack("one")[..9000]).unwrap();
    assert_eq!(p.switch().on(), Err(Error::NoPack));
    p.install("one");
    // Magisk
    let good = p.part.now.clone();
    let mut files = BootImage::parse(&good).unwrap().files;
    files.0.insert(b".backup".to_vec(), Entry { mode: 0o40000, uid: 0, gid: 0, device: (0, 0), data: vec![] });
    p.part.now = image_of(&files, true);
    assert_eq!(p.switch().on(), Err(Error::Foreign));
    assert_eq!(p.switch().off(), Err(Error::Foreign));
    assert_eq!(p.switch().started().unwrap().state, State::Other);
    // No room: a file that does not get smaller
    let mut files = BootImage::parse(&good).unwrap().files;
    files.0.insert(b"big".to_vec(), Entry { mode: 0o100644, uid: 0, gid: 0, device: (0, 0), data: noise("big", SIZE - 120_000).collect() });
    p.part.now = image_of(&files, true);
    let mut big = Archive::parse(&pack("one")).unwrap();
    big.0.insert(b"kernelsu.ko".to_vec(), Entry::program(program("module", 200_000)));
    fs::write(p.dir.join("root.cpio"), big.write()).unwrap();
    assert_eq!(p.switch().on(), Err(Error::TooBig));
    // Not an image
    for d in [vec![0; SIZE], vec![0xff; SIZE], good[4096..].to_vec(), good[..5000].to_vec(), vec![], b"ANDROID!".to_vec()] {
        p.part.now = d;
        assert_eq!(p.switch().on(), Err(Error::BadImage));
        assert_eq!(p.switch().off(), Err(Error::BadImage));
    }
    assert_eq!(p.part.writes, 0);
    p.part.now = good;
    fs::remove_dir_all(&p.dir).unwrap();
    assert!(p.switch().on().is_err());
    assert_eq!(p.part.writes, 0);
}

#[test]
fn no_change_of_a_byte_makes_it_panic() {
    let good = clean("one");
    let end = 4096 + 6000.min(good.len());
    for i in (0..1700).chain(4096..end).chain(SIZE - 64..SIZE) {
        for v in [0, 1, 0x7f, 0xff] {
            let mut d = good.clone();
            d[i] = v;
            if let Ok(image) = BootImage::parse(&d) {
                let _ = root::add(&image, &Pack::parse(&pack("one")).unwrap());
            }
        }
    }
}

#[test]
fn an_image_without_verified_boot() {
    let files = BootImage::parse(&clean("one")).unwrap().files;
    let d = image_of(&files, false);
    let image = BootImage::parse(&d).unwrap();
    let rooted = root::add(&image, &Pack::parse(&pack("one")).unwrap()).unwrap();
    let back = root::remove(&BootImage::parse(&rooted).unwrap(), None).unwrap();
    assert!(BootImage::parse(&back).unwrap().same_as(&image));
}

#[test]
fn the_same_as_ksud_makes() {
    let read = |name: &str| std::env::var(name).ok().map(|p| fs::read(p).unwrap());
    let (Some(clean), Some(theirs), Some(pack)) = (read("BOOTSWITCH_CLEAN"), read("BOOTSWITCH_ROOTED"), read("BOOTSWITCH_PACK")) else {
        println!("no images of a build given, not checked");
        return;
    };
    let image = BootImage::parse(&clean).unwrap();
    let start = std::time::Instant::now();
    let ours = root::add(&image, &Pack::parse(&pack).unwrap()).unwrap();
    println!("made in {:?}", start.elapsed());
    let (a, b) = (BootImage::parse(&ours).unwrap(), BootImage::parse(&theirs).unwrap());
    assert!(a.same_as(&b), "not what ksud makes");
    let cpio = |d: &[u8]| lz4::unpack(&d[4096..4096 + u32::from_le_bytes(d[12..16].try_into().unwrap()) as usize]).unwrap();
    assert!(cpio(&ours) == cpio(&theirs), "the archives differ in a byte");
    // Taking out what ksud put in
    assert!(root::remove(&b, Some(&clean)).unwrap() == clean);
    assert!(BootImage::parse(&root::remove(&b, None).unwrap()).unwrap().same_as(&image));
    let size = |d: &[u8]| u32::from_le_bytes(d[12..16].try_into().unwrap());
    println!("packed: clean {}, ksud {}, ours {} of {}", size(&clean), size(&theirs), size(&ours), ours.len());
    if let Ok(to) = std::env::var("BOOTSWITCH_OUT") {
        fs::write(to, ours).unwrap();
    }
}

/// A whole boot partition, with the kernel in front of the first file system
struct Disk {
    now: Vec<u8>,
    /// Where the kernel lies: any access to it is an error
    kernel: std::ops::Range<usize>,
    /// What follows the view's window up to the last page: never written
    gap: std::ops::Range<usize>,
    writes: usize,
    broken: Vec<usize>,
}
impl Disk {
    fn new(mut now: Vec<u8>) -> Disk {
        let kernel = u32::from_le_bytes(now[8..12].try_into().unwrap()) as usize;
        let kernel = 4096..4096 + kernel.next_multiple_of(4096);
        let last = now.len() - 4096;
        let gap = (kernel.end + view::WINDOW).min(last)..last;
        // Something to notice a write by
        now[gap.clone()].fill(0x77);
        Disk { now, kernel, gap, writes: 0, broken: vec![] }
    }
    /// The image of a phone without init_boot around the first file system of `init_boot`
    fn around(init_boot: &[u8], kernel: usize, size: usize) -> Disk {
        let ramdisk = u32::from_le_bytes(init_boot[12..16].try_into().unwrap()) as usize;
        let from = 4096 + kernel.next_multiple_of(4096);
        let end = from + ramdisk.next_multiple_of(4096);
        let mut d = vec![0; size];
        d[..4096].copy_from_slice(&init_boot[..4096]);
        d[8..12].copy_from_slice(&(kernel as u32).to_le_bytes());
        d[4096..4096 + kernel].copy_from_slice(&noise("kernel", kernel).collect::<Vec<_>>());
        d[from..from + ramdisk].copy_from_slice(&init_boot[4096..4096 + ramdisk]);
        d[end..end + 704].fill(0x5a);
        let f = size - 64;
        d[f..f + 8].copy_from_slice(b"AVBf\0\0\0\x01");
        for (at, v) in [(12, end), (20, end), (28, 704)] {
            d[f + at..f + at + 8].copy_from_slice(&(v as u64).to_be_bytes());
        }
        Disk::new(d)
    }
    fn allowed(&self, at: u64, len: usize) {
        let (at, end) = (at as usize, at as usize + len);
        assert!(at % 4096 == 0 && len % 4096 == 0 && end <= self.now.len());
        for r in [&self.kernel, &self.gap] {
            assert!(r.is_empty() || end <= r.start || at >= r.end, "touches {r:?}: {at}..{end}");
        }
    }
}
impl Storage for Disk {
    fn size(&mut self) -> io::Result<u64> {
        Ok(self.now.len() as u64)
    }
    fn read_at(&mut self, at: u64, len: usize) -> io::Result<Vec<u8>> {
        self.allowed(at, len);
        Ok(self.now[at as usize..at as usize + len].to_vec())
    }
    fn write_all_at(&mut self, what: &[(u64, &[u8])]) -> io::Result<()> {
        self.writes += 1;
        for (i, (at, part)) in what.iter().enumerate() {
            self.allowed(*at, part.len());
            // It stops after the header
            if i > 0 && self.broken.contains(&self.writes) {
                return Err(io::ErrorKind::Other.into());
            }
            self.now[*at as usize..*at as usize + part.len()].copy_from_slice(part);
        }
        Ok(())
    }
}
impl Partition for Disk {
    fn read(&mut self) -> io::Result<Vec<u8>> {
        view::read(self)
    }
    fn write(&mut self, image: &[u8]) -> io::Result<()> {
        view::write(self, image)
    }
}

#[test]
fn a_phone_without_init_boot() {
    // With a part that is left out behind the window, and without
    for (n, size) in [(0, 48 << 20), (1, 24 << 20)] {
        let p = Phone::new(&format!("boot{n}"), "one");
        let mut disk = Disk::around(&p.part.now, 5_000_001, size);
        assert_eq!(disk.gap.is_empty(), n == 1);
        let before = disk.now.clone();
        let switch = |disk: &mut Disk, what: &str| {
            let mut s = Switch { partition: disk, data: p.dir.clone(), pack: p.dir.join("root.cpio"), unlocked: true };
            match what {
                "on" => s.on(),
                "off" => s.off(),
                _ => s.started(),
            }
        };
        assert_eq!(switch(&mut disk, "started").unwrap().state, State::Off);
        assert_eq!(switch(&mut disk, "on").unwrap().state, State::On);
        assert_eq!(switch(&mut disk, "started").unwrap().state, State::On);
        // Where the bootloader and the kernel look for it
        let from = disk.kernel.end;
        let ramdisk = u32::from_le_bytes(disk.now[12..16].try_into().unwrap()) as usize;
        let files = Archive::parse(&lz4::unpack(&disk.now[from..from + ramdisk]).unwrap()).unwrap();
        assert_eq!(files.get("kernelsu.ko").unwrap().data, program("one", 20_000));
        let f = size - 64;
        let at = u64::from_be_bytes(disk.now[f + 20..f + 28].try_into().unwrap()) as usize;
        assert_eq!(at, from + ramdisk.next_multiple_of(4096));
        assert_eq!(disk.now[f + 12..f + 20], disk.now[f + 20..f + 28]);
        assert!(disk.now[at..at + 704].iter().all(|&b| b == 0x5a));
        assert!(disk.now[disk.kernel.clone()] == before[disk.kernel.clone()]);
        assert!(disk.now[8..12] == before[8..12]);
        assert_eq!(switch(&mut disk, "off").unwrap().state, State::Off);
        assert!(disk.now == before, "back to the byte");
        // Without the kept image as well
        switch(&mut disk, "on").unwrap();
        fs::remove_file(p.dir.join("clean.img")).unwrap();
        switch(&mut disk, "off").unwrap();
        assert!(disk.now[disk.kernel.clone()] == before[disk.kernel.clone()]);
        disk.now = before.clone();
        // A write that stops halfway is undone
        disk.writes = 0;
        disk.broken = vec![1];
        assert_eq!(switch(&mut disk, "on"), Err(Error::NotWritten));
        assert!(disk.now == before);
        disk.writes = 0;
        disk.broken = vec![1, 2, 3];
        assert_eq!(switch(&mut disk, "on"), Err(Error::Damaged));
        // An update with another kernel of another size
        disk = Disk::around(&clean("two"), 6_100_000, size);
        fs::write(p.dir.join("root.cpio"), pack("two")).unwrap();
        fs::write(p.dir.join("record"), "wanted=1\nbuild=one\n").unwrap();
        assert!(switch(&mut disk, "started").unwrap().again);
        let two = Disk::around(&clean("two"), 6_100_000, size).now;
        switch(&mut disk, "off").unwrap();
        assert!(disk.now == two);
    }
}

#[test]
fn what_is_read_of_a_partition() {
    let header = |kernel: u32| {
        let mut h = clean("one")[..4096].to_vec();
        h[8..12].copy_from_slice(&kernel.to_le_bytes());
        h
    };
    let mib = |n: usize| n << 20;
    // init_boot: all of it, in one
    assert_eq!(view::parts(&header(0), mib(8) as u64), Some(vec![Part { at: 0, len: mib(8) }]));
    // boot as garnet has it
    assert_eq!(
        view::parts(&header(36_469_248), mib(192) as u64),
        Some(vec![
            Part { at: 0, len: 4096 },
            Part { at: 36_474_880, len: view::WINDOW },
            Part { at: mib(192) as u64 - 4096, len: 4096 },
        ])
    );
    // Sizes that can't be
    for (kernel, size) in [(u32::MAX, mib(192)), (mib(192) as u32, mib(192)), (0, 4096), (0, 0), (0, mib(8) + 1)] {
        assert_eq!(view::parts(&header(kernel), size as u64), None);
    }
    let mut old = header(0);
    old[40] = 2;
    assert_eq!(view::parts(&old, mib(8) as u64), None);
    // An unknown one is refused, not read
    let mut disk = Disk::around(&clean("one"), 100_000, mib(4));
    disk.now[0] = 0;
    assert!(BootImage::parse(&view::read(&mut disk).unwrap()).is_err());
    let image = view::read(&mut disk).unwrap();
    assert!(view::write(&mut disk, &image).is_err());
    // A view that is not of this partition
    let mut disk = Disk::around(&clean("one"), 100_000, mib(4));
    let image = view::read(&mut disk).unwrap();
    for other in [&image[..image.len() - 4096], &[&image[..], &[0; 4096]].concat()[..]] {
        assert!(view::write(&mut disk, other).is_err());
    }
    assert_eq!(disk.writes, 0);
}

#[test]
fn a_boot_image_of_a_real_phone() {
    let (Ok(boot), Ok(pack)) = (std::env::var("BOOTSWITCH_BOOT"), std::env::var("BOOTSWITCH_PACK")) else {
        println!("no boot.img given, not checked");
        return;
    };
    let pack = Pack::parse(&fs::read(pack).unwrap()).unwrap();
    let before = fs::read(boot).unwrap();
    let mut disk = Disk::new(before.clone());
    let start = disk.now.clone();
    let old = view::read(&mut disk).unwrap();
    let new = root::add(&BootImage::parse(&old).unwrap(), &pack).unwrap();
    view::write(&mut disk, &new).unwrap();
    assert!(view::read(&mut disk).unwrap() == new);
    assert_eq!(root::state(&BootImage::parse(&new).unwrap().files), State::On);
    assert!(disk.now[disk.kernel.clone()] == before[disk.kernel.clone()]);
    if let Ok(theirs) = std::env::var("BOOTSWITCH_BOOT_ROOTED") {
        let mut theirs = Disk::new(fs::read(theirs).unwrap());
        let theirs = view::read(&mut theirs).unwrap();
        let (a, b) = (BootImage::parse(&new).unwrap(), BootImage::parse(&theirs).unwrap());
        assert!(a.same_as(&b), "not what ksud makes");
        assert!(root::remove(&b, Some(&old)).unwrap() == old);
    }
    if let Ok(to) = std::env::var("BOOTSWITCH_OUT_BOOT") {
        let mut out = disk.now.clone();
        out[disk.gap.clone()].copy_from_slice(&before[disk.gap.clone()]);
        fs::write(to, out).unwrap();
    }
    let back = root::remove(&BootImage::parse(&new).unwrap(), Some(&old)).unwrap();
    view::write(&mut disk, &back).unwrap();
    assert!(disk.now == start);
}
