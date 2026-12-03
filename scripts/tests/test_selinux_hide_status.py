"""Compile real SELinux status initialization/enable guards with kernel stubs.

Run in WSL with Python 3 and a C compiler. KSU_SELINUX_TEST_REF=HEAD runs
the same regressions against the committed implementation before this fix.
No tests load a kernel module or modify a connected Android device.
"""

import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]
VARIANTS = ("selinux_hide.c", "selinux_hide_susfs.c")
VERSIONS = ((5, 10), (5, 15), (6, 1), (6, 6), (6, 12), (6, 18))
SCENARIOS = (
    "lazy", "not_initialized", "existing", "missing_helper", "native_oom",
    "fake_oom", "not_enforcing", "late_load", "post_fs_retry",
    "delayed_snapshot", "retain_snapshot", "no_policy",
)


def function(source, name):
    match = re.search(
        rf"^[^\n;]*\b{re.escape(name)}\([^;\n]*\)\n\{{.*?^\}}",
        source, re.MULTILINE | re.DOTALL,
    )
    if match is None:
        raise AssertionError(f"Missing real function: {name}")
    return match.group(0)


def tested_source(variant):
    relative = f"kernel/feature/{variant}"
    ref = os.environ.get("KSU_SELINUX_TEST_REF")
    if ref:
        source = subprocess.check_output(
            ["git", "show", f"{ref}:{relative}"], cwd=ROOT, text=True,
        )
    else:
        source = (ROOT / relative).read_text(encoding="utf-8")
    initializer = function(source, "initialize_fake_status")
    post_fs = function(source, "ksu_selinux_hide_handle_post_fs_data")
    # Exercise the actual enable prerequisites without installing real hooks.
    enable = function(source, "ksu_selinux_hide_enable")
    marker = "    ret = selinux_hide_init_setxattr();" if variant == "selinux_hide.c" else "#if LINUX_VERSION_CODE"
    enable = enable.split(marker, 1)[0].replace("    int ret;\n", "")
    enable += "    return 0;\n}\n"
    return initializer + "\n" + post_fs + "\n" + enable


GLUE = r'''
#include <assert.h>
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>

#define KERNEL_VERSION(a, b, c) (((a) << 16) | ((b) << 8) | (c))
#define __nocfi
#define GFP_KERNEL 0
#define __GFP_ZERO 0
#define READ_ONCE(value) (value)
#define WRITE_ONCE(value, next) ((value) = (next))
#define pr_info(...) ((void)0)
#define pr_warn(...) ((void)0)
#define pr_err(...) ((void)0)
struct mutex { bool locked; };
struct page { unsigned bytes[64]; };
struct selinux_kernel_status {
    unsigned version, sequence, enforcing, policyload, deny_unknown;
};
struct selinux_state {
    struct mutex status_lock;
    struct page *status_page;
};
static struct selinux_state selinux_state;
static struct page *fake_status;
static int policy;
static void *backup_sepolicy;
static bool ksu_late_loaded, initialized = true, enforcing = true;
static bool helper_available = true;
static unsigned allocations, fail_allocation, native_calls, disables;
static struct { int key; } fake_status_initialize_key;

static void mutex_lock(struct mutex *lock)
{
    assert(!lock->locked && "recursive status lock");
    lock->locked = true;
}
static void mutex_unlock(struct mutex *lock)
{
    assert(lock->locked);
    lock->locked = false;
}
static void static_key_disable(int *key) { (void)key; disables++; }
static void *page_address(struct page *page) { return page->bytes; }
static struct page *alloc_page(int flags)
{
    (void)flags;
    allocations++;
    if (allocations == fail_allocation)
        return NULL;
    return calloc(1, sizeof(struct page));
}
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 4, 0)
static __attribute__((unused)) bool selinux_initialized(void)
{
    return initialized;
}
static struct page *selinux_kernel_status_page(void)
#else
static __attribute__((unused)) bool selinux_initialized(const struct selinux_state *state)
{
    assert(state == &selinux_state);
    return initialized;
}
static struct page *selinux_kernel_status_page(struct selinux_state *state)
#endif
{
#if LINUX_VERSION_CODE < KERNEL_VERSION(6, 4, 0)
    assert(state == &selinux_state && "wrong legacy native getter argument");
#endif
    assert(initialized && "native getter called before policy load");
    native_calls++;
    mutex_lock(&selinux_state.status_lock);
    if (!selinux_state.status_page) {
        selinux_state.status_page = alloc_page(0);
        if (selinux_state.status_page) {
            struct selinux_kernel_status *status = page_address(selinux_state.status_page);
            status->version = 1;
            status->enforcing = enforcing;
            status->deny_unknown = 1;
        }
    }
    mutex_unlock(&selinux_state.status_lock);
    return selinux_state.status_page;
}
static __attribute__((unused)) void *ksu_resolve_symbol_for_functable_hook(const char *name)
{
    assert(strcmp(name, "selinux_kernel_status_page") == 0);
    return helper_available ? selinux_kernel_status_page : NULL;
}
static struct selinux_kernel_status *native_status(void)
{
    return page_address(selinux_state.status_page);
}
static struct selinux_kernel_status *hidden_status(void)
{
    assert(fake_status && "fake status was not initialized");
    return page_address(fake_status);
}
static void seed_native(void)
{
    selinux_state.status_page = alloc_page(0);
    *native_status() = (struct selinux_kernel_status){1, 10, 1, 7, 1};
}
'''


MAIN = r'''
int main(int argc, char **argv)
{
    assert(argc == 2);
    const char *scenario = argv[1];
    if (!strcmp(scenario, "lazy")) {
        initialize_fake_status();
        assert(native_calls == 1 && allocations == 2);
        assert(!memcmp(hidden_status(), native_status(), sizeof(*native_status())));
        initialize_fake_status();
        assert(native_calls == 1 && allocations == 2);
    } else if (!strcmp(scenario, "not_initialized")) {
        initialized = false;
        initialize_fake_status();
        assert(!fake_status && native_calls == 0 && allocations == 0);
        initialized = true;
        backup_sepolicy = &policy;
        assert(ksu_selinux_hide_enable() == 0);
        assert(hidden_status()->enforcing == 1);
    } else if (!strcmp(scenario, "existing")) {
        seed_native();
        helper_available = false;
        initialize_fake_status();
        assert(!memcmp(hidden_status(), native_status(), sizeof(*native_status())));
        assert(native_calls == 0 && allocations == 2);
    } else if (!strcmp(scenario, "missing_helper")) {
        helper_available = false;
        backup_sepolicy = &policy;
        assert(ksu_selinux_hide_enable() == -ENODATA);
        assert(!fake_status && !selinux_state.status_page);
    } else if (!strcmp(scenario, "native_oom")) {
        backup_sepolicy = &policy;
        fail_allocation = 1;
        assert(ksu_selinux_hide_enable() == -ENODATA);
        assert(!fake_status && !selinux_state.status_page);
        fail_allocation = 0;
        assert(ksu_selinux_hide_enable() == 0);
        assert(fake_status && native_calls == 2);
    } else if (!strcmp(scenario, "fake_oom")) {
        backup_sepolicy = &policy;
        fail_allocation = 2;
        assert(ksu_selinux_hide_enable() == -ENODATA);
        assert(!fake_status && selinux_state.status_page);
        fail_allocation = 0;
        assert(ksu_selinux_hide_enable() == 0);
        assert(fake_status && native_calls == 1);
    } else if (!strcmp(scenario, "not_enforcing")) {
        enforcing = false;
        initialize_fake_status();
        assert(!fake_status && native_status()->enforcing == 0);
        backup_sepolicy = &policy;
        assert(ksu_selinux_hide_enable() == -ENODATA);
        native_status()->enforcing = 1;
        assert(ksu_selinux_hide_enable() == 0);
        assert(hidden_status()->enforcing == 1);
    } else if (!strcmp(scenario, "late_load")) {
        ksu_late_loaded = true;
        enforcing = false;
        initialize_fake_status();
        assert(hidden_status()->enforcing == 1);
        assert(native_status()->enforcing == 0 && !enforcing);
    } else if (!strcmp(scenario, "post_fs_retry")) {
        helper_available = false;
        initialize_fake_status();
        assert(!fake_status);
        helper_available = true;
        ksu_selinux_hide_handle_post_fs_data();
        assert(fake_status && disables == 1);
    } else if (!strcmp(scenario, "delayed_snapshot")) {
        seed_native();
        backup_sepolicy = &policy;
        assert(ksu_selinux_hide_enable() == 0);
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 10, 0)
        assert(hidden_status()->sequence == 4 && hidden_status()->policyload == 1);
#else
        assert(hidden_status()->sequence == 0 && hidden_status()->policyload == 0);
#endif
        assert(native_status()->sequence == 10 && native_status()->policyload == 7);
    } else if (!strcmp(scenario, "retain_snapshot")) {
        seed_native();
        initialize_fake_status();
        struct page *captured = fake_status;
        backup_sepolicy = &policy;
        native_status()->sequence += 2;
        assert(ksu_selinux_hide_enable() == 0);
        assert(fake_status == captured && hidden_status()->sequence == 10);
    } else if (!strcmp(scenario, "no_policy")) {
        assert(ksu_selinux_hide_enable() == -EAGAIN);
        assert(!fake_status && native_calls == 0);
    } else {
        assert(0 && "unknown scenario");
    }
    assert(!selinux_state.status_lock.locked);
    free(fake_status);
    free(selinux_state.status_page);
    return 0;
}
'''


class SelinuxHideStatusTest(unittest.TestCase):
    def test_real_initialization_and_enable_guards(self):
        with tempfile.TemporaryDirectory(prefix="ksu-selinux-status-") as directory:
            for variant in VARIANTS:
                source = Path(directory) / variant
                source.write_text(GLUE + tested_source(variant) + MAIN, encoding="ascii")
                for major, minor in VERSIONS:
                    binary = Path(directory) / f"{variant}-{major}-{minor}"
                    version = (major << 16) | (minor << 8)
                    subprocess.run(
                        [os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra",
                         "-Werror", f"-DLINUX_VERSION_CODE={version}", str(source), "-o", str(binary)],
                        check=True,
                    )
                    for scenario in SCENARIOS:
                        with self.subTest(variant=variant, kernel=f"{major}.{minor}", scenario=scenario):
                            result = subprocess.run([str(binary), scenario], text=True, capture_output=True)
                            self.assertEqual(result.returncode, 0, result.stderr)


if __name__ == "__main__":
    unittest.main()
