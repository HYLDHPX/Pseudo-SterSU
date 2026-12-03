"""Regression coverage for upstream policy-load permissions and late-load ordering."""
from pathlib import Path
import os
import re
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]


class PolicyPermissionTest(unittest.TestCase):
    def test_real_permission_helper_uses_selinux_not_uid(self):
        source = (ROOT / "kernel/supercall/perm.c").read_text(encoding="utf-8")
        helper = re.search(r"bool require_load_policy_perm\(void\)\n\{.*?\n\}", source, re.S).group()
        glue = r'''
#include <assert.h>
#include <stdbool.h>
#include <stddef.h>
#define SECINITSID_SECURITY 2
#define SECCLASS_SECURITY 3
#define SECURITY__LOAD_POLICY 4
static int verdict, calls;
static unsigned current_sid(void) { return 123; }
static int ksu_avc_has_perm_compat(unsigned sid, unsigned target, unsigned cls, unsigned perm, void *audit)
{
    assert(sid == 123 && target == 2 && cls == 3 && perm == 4 && audit == NULL);
    calls++;
    return verdict;
}
'''
        main = r'''
int main(void)
{
    verdict = 0;
    assert(require_load_policy_perm());
    verdict = -13;
    assert(!require_load_policy_perm());
    verdict = -1;
    assert(!require_load_policy_perm());
    assert(calls == 3);
}
'''
        with tempfile.TemporaryDirectory(prefix="ksu-policy-permission-") as directory:
            path = Path(directory) / "test.c"
            binary = Path(directory) / "test"
            path.write_text(glue + helper + main, encoding="utf-8")
            subprocess.run([os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra",
                            "-Werror", str(path), "-o", str(binary)], check=True)
            subprocess.run([str(binary)], check=True)

    def test_dispatch_is_gated_by_policy_permission(self):
        source = (ROOT / "kernel/supercall/dispatch.c").read_text(encoding="utf-8")
        entry = re.search(r"\{\s*\.cmd = KSU_IOCTL_SET_SEPOLICY,.*?\}", source, re.S).group()
        self.assertIn(".perm_check = require_load_policy_perm", entry)
        self.assertNotIn(".perm_check = only_root", entry)

    def test_late_load_switches_before_install_and_mount(self):
        source = (ROOT / "userspace/ksud/src/late_load.rs").read_text(encoding="utf-8")
        reset = source.index("utils::reset_std()?")
        switch = source.index('utils::switch_mnt_ns(1).context("Failed to switch to init mount namespace")?')
        install = source.index("utils::install(None, None)")
        mount = source.index("metamodule::exec_mount_script")
        self.assertLess(reset, switch)
        self.assertLess(switch, install)
        self.assertLess(install, mount)

    def test_unexported_symbols_resolve_with_native_fallback(self):
        source = (ROOT / "kernel/feature/selinux_hide.c").read_text(encoding="utf-8")
        for symbol in ("cap_capable", "audit_log_n_untrustedstring", "security_validate_transition"):
            self.assertIn(f'{symbol}_fn = find_kernel_symbol_exact("{symbol}")', source)
            self.assertIn(f"!{symbol}_fn", source)
        self.assertNotIn("if (!cap_capable(", source)
        self.assertNotIn("            audit_log_n_untrustedstring(ab,", source)

    def test_android17_namespace_import_is_version_guarded(self):
        source = (ROOT / "kernel/core/init.c").read_text(encoding="utf-8")
        guard = source.index("#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 13, 0)")
        end = source.index("#else", guard)
        self.assertIn('MODULE_IMPORT_NS("ANDROID_GKI_VFS_internal_I_am_really_a_filesystem_and_am_NOT_a_driver")', source[guard:end])


if __name__ == "__main__":
    unittest.main()
