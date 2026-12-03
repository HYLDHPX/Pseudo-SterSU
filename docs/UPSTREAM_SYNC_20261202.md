# Upstream sync on 2026-12-02

## Scope

Official `tiann/KernelSU` main was fetched directly from GitHub:

- Previous recorded base: `eeb3bbf8359434f5596b8a7875b54ac4e5fc5495`.
- New recorded base: `091ed0a7d08dfd6a233476a4d4f7ba99a4dcd0c7`.
- Eight upstream commits were reviewed (2737 to 2745).
- Manager stays at 3.3.3 (33300), LKM at 33300 and UAPI at 6.

## Integrated changes

- `2a8722f45` / #4032: late-load switches into init's mount namespace after
  resetting standard descriptors, before installation and module mount work.
- `5984b158f` / #4030: resolve non-exported SELinux setxattr helpers through
  exact kallsyms lookup. Missing helpers delegate to the native hook instead
  of dereferencing a null pointer or requiring unavailable module exports.
- `9041b5402` / #4000 and `339c2ac70` / #4033: gate policy patch IOCTLs on the
  SELinux `security:load_policy` permission rather than UID 0 alone. Share the
  kernel-version AVC compatibility wrapper and preserve upstream formatting.
- `6e2a78db1` / #4040: import the Android GKI VFS-internal namespace for the
  kernels that require string namespace imports, including Android 17 / 6.18.
- `091ed0a7d`: add `GPL-2.0-only WITH Linux-syscall-note` SPDX annotations to
  UAPI headers, including Manager mirrors, and update README license notices.

The website-only translation commit `b318656a8` and publisher-specific
`ads.txt` commit `7e52d2786` are not imported into the intentionally trimmed
local website. They have no effect on the APK, kernel or userspace daemon.

## Local behavior retained

Do not replace customized files wholesale with upstream copies. This sync
preserves the trusted Manager registration/scanning fixes, KPM and independent
GKI/LKM SUSFS paths, full-boot pristine SELinux policy retention, lazy status
page initialization, tablet/window layout fixes, retained Flash execution,
themes and independent light/dark per-card corner customization.

## Verification evidence

Detailed logs and manifests are under `out/upstream-sync-20261202/`.
The original local changes are backed up under `before/`, with hashes in
`before-manifest.json`. Source verification checks that unrelated local
files remain byte-identical, that imported upstream hunks can be reversed
without applying them, and that the actual setxattr hook matches upstream.

Regression coverage includes missing-helper native delegation, policy
permission allow/deny behavior, late-load mount namespace ordering and the
version-guarded Android namespace import. Six kernel versions exercise 21
setxattr scenarios each, including all three setxattr signatures.

Build and APK results must be taken from the final `verification.json`, not
inferred from this source document. No APK installation, kernel flashing,
reboot or on-device boot compatibility test is authorized by this sync task.
Updating the Manager APK does not replace an already running kernel driver.
