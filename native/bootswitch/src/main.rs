// SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
// SPDX-License-Identifier: Apache-2.0

//! The root switch of ZeroOne Hub: puts KernelSU-Next into the init_boot partition or takes it out. On
//! a phone without init_boot it is the boot partition, whose kernel is never read or written.
//!
//! It is not a service. init starts it once after boot and when the Hub asks (bootswitch.rc), it
//! does that one thing and ends. The Hub can only ask for "on", "off" or "status": what is written
//! is always made here, from what is in the partition and the files the ROM came with.

mod device;

use bootswitch_core::{root::State, switch::Switch, Error, Result};
use device::{log, set_property, Bootconfig, BootPartition};
use std::process::ExitCode;

const DATA: &str = "/data/misc/bootswitch";
const PACK: &str = "/system_ext/etc/bootswitch/root.cpio";

const REQUEST: &str = "sys.zeroone.bootswitch.request";
const STATE: &str = "sys.zeroone.bootswitch.state";
/// What the phone started with; set once
const STARTED: &str = "sys.zeroone.bootswitch.started";
/// The version of KernelSU-Next in this build: its app has to be the same one
const KERNELSU: &str = "sys.zeroone.bootswitch.kernelsu";
/// "init_boot" or "boot": what to flash from a computer if the phone does not start
const PARTITION: &str = "sys.zeroone.bootswitch.partition";
const AGAIN: &str = "sys.zeroone.bootswitch.again";
/// Set last: "ok", or why not. Empty while it works.
const RESULT: &str = "sys.zeroone.bootswitch.result";

fn name(s: State) -> &'static str {
    match s {
        State::On => "on",
        State::Off => "off",
        State::Other => "other",
    }
}

fn run(what: &str) -> Result<()> {
    // One at a time: a second request waits for the first
    let _lock = device::lock(DATA).map_err(|_| Error::Storage)?;
    let config = Bootconfig::read().ok_or(Error::Device)?;
    let mut partition = BootPartition::open(&config).ok_or(Error::Device)?;
    set_property(PARTITION, partition.name);
    let mut switch = Switch {
        partition: &mut partition,
        data: DATA.into(),
        pack: PACK.into(),
        unlocked: config.unlocked(),
    };
    if what == "started" {
        set_property(KERNELSU, &switch.pack()?.kernelsu);
        set_property(STARTED, name(switch.status()?.state));
    }
    let shown = match what {
        "on" => switch.on(),
        "off" => switch.off(),
        "started" => switch.started(),
        _ => switch.status(),
    };
    // After an error too: what is in there is what the Hub has to show
    if let Ok(now) = switch.status() {
        set_property(STATE, name(now.state));
    }
    if shown?.again {
        set_property(AGAIN, "1");
    }
    Ok(())
}

fn main() -> ExitCode {
    let what = std::env::args().nth(1).unwrap_or_default();
    if !["on", "off", "started", "status"].contains(&what.as_str()) {
        return ExitCode::from(2);
    }
    let result = run(&what);
    log(&format!("{what}: {}", result.map_or_else(Error::code, |()| "ok")));
    // The next request may be the same one again
    set_property(REQUEST, "");
    set_property(RESULT, result.map_or_else(Error::code, |()| "ok"));
    ExitCode::from(result.is_err() as u8)
}
