# ZeroOne Hub

ZeroOne OS's own settings, opened from the Settings homepage:

- **Boot animation**: the ZeroOne animation or one of its styles (`persist.bootanim.zeroone.style`,
  played by `frameworks/base/cmds/bootanimation`).
- **Play Integrity**: PropImitationHooks switches (`persist.sys.pihooks.pi`,
  `persist.sys.pihooks.gphotos`) and your own fingerprint JSON or keybox XML
  (`Settings.Secure` `pif_data` / `keybox_data`).
- **System animations**: the transition preset WMShell plays (`Settings.System`
  `system_animation_preset`).
- **About**: the build and the credits of the projects ZeroOne OS is built on.

It runs as the system user (platform certificate, `android.uid.system`) and is installed by
`vendor/lineage/config/zeroone.mk`.

SPDX-License-Identifier: Apache-2.0
