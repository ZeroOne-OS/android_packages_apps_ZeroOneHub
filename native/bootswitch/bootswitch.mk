#
# SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
# SPDX-License-Identifier: Apache-2.0
#
# The root switch of ZeroOne Hub, for devices with an init_boot partition, or with the first file system in
# boot. Inherit this from the
# device's makefile, and include BoardConfig.mk beside it from its BoardConfig.mk.
#
# root.cpio holds KernelSU-Next's init and the kernel module built for this very kernel. The build
# script makes it just before the ROM is built (build-zeroone-os.sh). Without it there is nothing to
# switch to: then none of this is in the ROM, and the Hub shows nothing of it.

BOOTSWITCH_PACK := vendor/zeroone-root/root.cpio

ifneq ($(wildcard $(BOOTSWITCH_PACK)),)
PRODUCT_PACKAGES += \
    bootswitch

PRODUCT_COPY_FILES += \
    $(BOOTSWITCH_PACK):$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/bootswitch/root.cpio
endif
