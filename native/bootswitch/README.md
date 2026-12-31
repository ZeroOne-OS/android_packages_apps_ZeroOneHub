<!-- SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
     SPDX-License-Identifier: Apache-2.0 -->
# bootswitch

The root switch of ZeroOne Hub. It puts [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next)
into the init_boot partition, or takes it out again. On a phone without init_boot it is boot (below). Off by default; each change takes effect with a
restart. Without root nothing of KernelSU is loaded.

## How it works

1. The Hub (`RootScreen.kt`) asks for the screen lock, then sets `sys.zeroone.bootswitch.request`.
2. init starts `bootswitch` for that one request (`bootswitch.rc`). It is no service and does not stay.
3. It reads init_boot of the running slot, makes the other image in memory, reads that again as the
   kernel will, keeps the clean one in `/data/misc/bootswitch`, writes, and compares what is stored.
   If anything differs, what was there before goes back.
4. The Hub shows the answer from `sys.zeroone.bootswitch.*`.

The Hub can ask for "on", "off" and "status" and nothing else: what is written is always made here,
from the image in the partition and `root.cpio`, which came with the ROM.

## Without init_boot

Phones that came with Android 12, and some with 13, have no init_boot: the same first file system lies
in boot, behind the kernel. bootswitch then works with a view of boot that leaves the kernel out
(`src/view.rs`): the header, up to 32 MiB from the end of the kernel on, and the last page with Verified
Boot's footer. Reading and writing both go through it, so no byte of the kernel is ever written.
`clean.img` is that view too, not an image to flash. `sys.zeroone.bootswitch.partition` says which
partition it is; the Hub names the file to flash from a computer by it.

## After an update of the ROM

An update brings a clean init_boot. After the first start root is put in again when the user had it
on, from the new build's own files, so that module and kernel belong together; a notification asks
for one more restart. If the user puts a clean init_boot back by hand, in a build that had root
already, that is taken as "off": the phone may not have started with it.

## It changes nothing when

the bootloader is locked, the image is not version 4 with a first file system packed with LZ4, another root tool
was there first, the result does not fit, or the clean image can't be kept.

## In a build

`bootswitch.mk` and `BoardConfig.mk`, from the device's makefiles.
`vendor/zeroone-root/root.cpio` holds KernelSU-Next's init, `kernelsu.ko` built for this very kernel,
and `version` (the build, then KernelSU-Next's version, a line each). The build script makes it
between the kernel and the ROM. Without that file nothing of this is in the ROM.

## Tests

`bootswitch_core_test` and `bootswitch_test` run on the PC, against a partition that can fail. With
`BOOTSWITCH_CLEAN`, `BOOTSWITCH_ROOTED` (made by KernelSU-Next's ksud) and `BOOTSWITCH_PACK` they also
check that the result is what ksud makes. `BOOTSWITCH_BOOT` is a boot.img of a phone without
init_boot, as big as the partition.
