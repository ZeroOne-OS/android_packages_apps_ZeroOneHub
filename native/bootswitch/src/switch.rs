// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! What happens when the user moves the switch, and after each start of the phone.

use crate::{
    boot_image::BootImage,
    root::{self, Pack, State},
    Error, Result,
};
use std::{
    fs::{self, File},
    io::{self, Write},
    path::{Path, PathBuf},
};

/// The init_boot, or boot, the phone started from
pub trait Partition {
    fn read(&mut self) -> io::Result<Vec<u8>>;
    /// Returns once it is really stored
    fn write(&mut self, image: &[u8]) -> io::Result<()>;
}

/// What is remembered about the user's choice, in a file of its own
#[derive(Debug, Clone, Default, PartialEq, Eq)]
pub struct Record {
    /// The user wants root
    pub wanted: bool,
    /// The build that root was last put into
    pub build: String,
}

/// What the Hub shows
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Shown {
    /// In the partition now, so from the next start on
    pub state: State,
    /// Only after a start: an update of the ROM had taken root out and it was put back, which takes
    /// another restart
    pub again: bool,
}

pub struct Switch<'a> {
    pub partition: &'a mut dyn Partition,
    /// Where the record and the clean image are kept
    pub data: PathBuf,
    pub pack: PathBuf,
    pub unlocked: bool,
}

impl Switch<'_> {
    fn image(&mut self) -> Result<Vec<u8>> {
        self.partition.read().map_err(|_| Error::Device)
    }

    pub fn pack(&self) -> Result<Pack> {
        Pack::parse(&fs::read(&self.pack).map_err(|_| Error::NoPack)?)
    }

    fn record(&self) -> Record {
        let text = fs::read_to_string(self.data.join("record")).unwrap_or_default();
        let value = |name: &str| text.lines().find_map(|l| l.strip_prefix(name)?.strip_prefix('=')).unwrap_or("");
        Record { wanted: value("wanted") == "1", build: value("build").to_string() }
    }

    fn remember(&self, r: &Record) -> Result<()> {
        if *r == self.record() {
            return Ok(());
        }
        let text = format!("wanted={}\nbuild={}\n", r.wanted as u8, r.build);
        store(&self.data, "record", text.as_bytes()).map_err(|_| Error::Storage)
    }

    pub fn status(&mut self) -> Result<Shown> {
        let image = self.image()?;
        Ok(Shown { state: root::state(&BootImage::parse(&image)?.files), again: false })
    }

    pub fn on(&mut self) -> Result<Shown> {
        let shown = Shown { state: State::On, again: false };
        let pack = self.pack()?;
        let record = Record { wanted: true, build: pack.build.clone() };
        let old = self.image()?;
        let image = BootImage::parse(&old)?;
        match root::state(&image.files) {
            State::On => self.remember(&record)?,
            State::Other => return Err(Error::Foreign),
            State::Off => {
                if !self.unlocked {
                    return Err(Error::Locked);
                }
                let new = root::add(&image, &pack)?;
                store(&self.data, "clean.img", &old).map_err(|_| Error::Storage)?;
                // The record goes first: if the phone does not start with root and the user puts a
                // clean init_boot back, it says that this build was tried already
                let before = self.record();
                self.remember(&record)?;
                if let Err(e) = self.replace(&old, &new) {
                    let _ = self.remember(&before);
                    return Err(e);
                }
            }
        }
        Ok(shown)
    }

    pub fn off(&mut self) -> Result<Shown> {
        let old = self.image()?;
        let image = BootImage::parse(&old)?;
        match root::state(&image.files) {
            State::Off => {}
            State::Other => return Err(Error::Foreign),
            State::On => {
                let kept = fs::read(self.data.join("clean.img")).ok();
                let new = root::remove(&image, kept.as_deref())?;
                self.replace(&old, &new)?;
            }
        }
        self.remember(&Record { wanted: false, build: self.record().build })?;
        Ok(Shown { state: State::Off, again: false })
    }

    /// Once after each start. An update of the ROM brings a clean init_boot: when the user wants
    /// root it is put in again, from this build's own files, so that module and kernel belong
    /// together. A clean init_boot in a build that had root already was put there by hand, perhaps
    /// because the phone did not start any more: that is taken as "off".
    pub fn started(&mut self) -> Result<Shown> {
        let mut shown = self.status()?;
        let mut record = self.record();
        match shown.state {
            State::Other => {}
            // Also when it was flashed from a computer
            State::On if !record.wanted => {
                record.wanted = true;
                record.build = self.pack().map_or(record.build, |p| p.build);
                self.remember(&record)?;
            }
            State::On => {}
            State::Off if !record.wanted => {}
            State::Off => {
                if self.pack()?.build == record.build {
                    record.wanted = false;
                    self.remember(&record)?;
                } else {
                    shown = Shown { again: true, ..self.on()? };
                }
            }
        }
        Ok(shown)
    }

    fn stored(&mut self, image: &[u8]) -> bool {
        self.partition.write(image).is_ok() && self.partition.read().is_ok_and(|now| now == image)
    }

    // Writes, reads back, and undoes it if anything is not as it should be
    fn replace(&mut self, old: &[u8], new: &[u8]) -> Result<()> {
        if new.len() != old.len() {
            return Err(Error::BadImage);
        }
        if self.stored(new) {
            return Ok(());
        }
        // Twice, for a fault that passes
        if self.stored(old) || self.stored(old) {
            return Err(Error::NotWritten);
        }
        Err(Error::Damaged)
    }
}

/// A file that is there completely or not at all, also when the power goes
fn store(dir: &Path, name: &str, data: &[u8]) -> io::Result<()> {
    let new = dir.join(format!("{name}.new"));
    let mut f = File::create(&new)?;
    f.write_all(data)?;
    f.sync_all()?;
    drop(f);
    fs::rename(&new, dir.join(name))?;
    File::open(dir)?.sync_all()
}
