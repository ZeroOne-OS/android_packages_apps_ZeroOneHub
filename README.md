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

It is part of the Settings app: this repository builds the `ZeroOneHub-lib` Android library,
which `packages/apps/Settings` builds in (Settings' `static_libs`). Its activity, job, boot
receiver and permissions are merged into Settings' manifest, so it runs in Settings' process
(system uid, platform certificate) and opens in the Settings task. Privileged permissions are
allowlisted for Settings in `frameworks/base/data/etc/com.android.settings.xml`.

Translations: see [TRANSLATING.md](TRANSLATING.md); `tools/translations.py status` shows each
language's progress.

SPDX-License-Identifier: Apache-2.0
