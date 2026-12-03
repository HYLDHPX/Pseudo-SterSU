"""Exercise the real manager retry entry point without changing device state.

Run under Linux/WSL with Python 3 and a C compiler. KSU_MANAGER_TEST_REF=HEAD
checks the committed implementation for a before/after regression test.
"""

import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]


def registration_source():
    relative = "kernel/manager/throne_tracker.c"
    ref = os.environ.get("KSU_MANAGER_TEST_REF")
    if ref:
        source = subprocess.check_output(
            ["git", "show", f"{ref}:{relative}"], cwd=ROOT, text=True
        )
    else:
        source = (ROOT / relative).read_text(encoding="utf-8")
    match = re.search(
        r"^void abk_try_register_manager\(void\)\n\{.*?^\}",
        source,
        re.MULTILINE | re.DOTALL,
    )
    if match is None:
        raise AssertionError("Missing real manager retry entry point")
    return match.group(0)


GLUE = r'''
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

#define HZ 100UL
#define TRACK_THRONE_FORCE_SEARCH_MGR 2U
#define O_RDONLY 0
#define O_NOFOLLOW 0
#define SYSTEM_PACKAGES_LIST_PATH "/data/system/packages.list"
#define IS_ERR(ptr) ((intptr_t)(ptr) < 0)
#define time_before(a, b) ((long)((a) - (b)) < 0)
#define spin_lock_irqsave(lock, flags) do { (void)(lock); (flags) = 0; } while (0)
#define spin_unlock_irqrestore(lock, flags) do { (void)(lock); (void)(flags); } while (0)

struct file { int unused; };
static unsigned long jiffies;
static unsigned long abk_last_registration_attempt;
static int abk_registration_lock;
static bool caller_is_manager;
static unsigned queued_scans;
static unsigned requested_flags;
static unsigned forbidden_reads;

static bool is_manager(void) { return caller_is_manager; }
static void track_throne(unsigned flags)
{
    queued_scans++;
    requested_flags = flags;
}
static __attribute__((unused)) struct file *filp_open(
    const char *path, int flags, int mode)
{
    (void)path; (void)flags; (void)mode;
    forbidden_reads++;
    return (struct file *)(intptr_t)-13;
}
static __attribute__((unused)) void filp_close(struct file *file, void *id)
{
    (void)file; (void)id;
}
'''

MAIN = r'''
static int require(bool condition, const char *message)
{
    if (!condition) {
        fprintf(stderr, "%s\n", message);
        return 1;
    }
    return 0;
}

int main(void)
{
    /* An unregistered app cannot read packages.list. Queue the trusted scan
     * anyway; only the scanner may authenticate and publish a manager. */
    jiffies = 1000;
    abk_try_register_manager();
    if (require(queued_scans == 1, "unprivileged caller must queue a scan"))
        return 1;
    if (require(forbidden_reads == 0, "retry must not read with caller credentials"))
        return 1;
    if (require(requested_flags == TRACK_THRONE_FORCE_SEARCH_MGR,
                "retry must request signature-based discovery"))
        return 1;

    jiffies += 5 * HZ - 1;
    abk_try_register_manager();
    if (require(queued_scans == 1, "untrusted callers must remain rate limited"))
        return 1;
    jiffies++;
    abk_try_register_manager();
    if (require(queued_scans == 2, "retry must resume after the interval"))
        return 1;

    caller_is_manager = true;
    jiffies += 5 * HZ;
    abk_try_register_manager();
    if (require(queued_scans == 2, "registered manager must not request a scan"))
        return 1;

    caller_is_manager = false;
    abk_last_registration_attempt = ~0UL - 250;
    jiffies = 100;
    abk_try_register_manager();
    if (require(queued_scans == 2, "rate limit must survive jiffies wraparound"))
        return 1;
    jiffies = 300;
    abk_try_register_manager();
    if (require(queued_scans == 3, "retry must resume after wraparound"))
        return 1;
    return 0;
}
'''


class ManagerRegistrationTest(unittest.TestCase):
    def test_retry_does_not_require_the_missing_manager_privileges(self):
        with tempfile.TemporaryDirectory(prefix="ksu-manager-retry-") as directory:
            source = Path(directory) / "retry.c"
            binary = Path(directory) / "retry"
            source.write_text(GLUE + registration_source() + MAIN, encoding="ascii")
            subprocess.run(
                [os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra",
                 "-Werror", str(source), "-o", str(binary)],
                check=True,
            )
            result = subprocess.run([str(binary)], text=True, capture_output=True)
            self.assertEqual(result.returncode, 0, result.stderr)


if __name__ == "__main__":
    unittest.main()
