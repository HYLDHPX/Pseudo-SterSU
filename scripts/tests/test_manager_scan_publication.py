"""Test the real scanner's publication policy with mocked I/O and registry APIs.

The reader and APK parser have separate tests. These cases specifically prove
that partial lists do not replace registries, publish caches, or prune grants.
No device state is changed and these tests do not claim runtime registration.
"""

import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]


def scanner_source():
    source = (ROOT / "kernel/manager/throne_tracker.c").read_text(encoding="utf-8")
    match = re.search(
        r"^static void do_track_throne\(unsigned int flags\)\n\{.*?^\}",
        source, re.MULTILINE | re.DOTALL,
    )
    if match is None:
        raise AssertionError("Missing real scanner")
    return match.group(0)


GLUE = r'''
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

typedef uint16_t u16;
typedef uint64_t u64;
#define TRACK_THRONE_PRUNE_ONLY 1U
#define TRACK_THRONE_FORCE_SEARCH_MGR 2U
#define KSU_SIGNATURE_INDEX_DYNAMIC_MANAGER 255
#define ARRAY_SIZE(a) (sizeof(a) / sizeof((a)[0]))
#define GFP_KERNEL 0
#define LIST_HEAD(name) struct list_head name = {0}
#define pr_info(...) ((void)0)
#define pr_warn(...) ((void)0)
#define pr_err(...) ((void)0)
/* load_packages_list is mocked without list allocations in this policy test. */
#define list_for_each_entry_safe(entry, next, head, member) \
    for ((entry) = NULL, (next) = NULL; (entry); (entry) = (next))

struct list_head { int unused; };
struct uid_data { struct list_head list; };
struct cred { int unused; };
struct known_manager_apk { unsigned appid; };
struct ksu_manager_entry { unsigned uid; unsigned char signature_index; };
struct manager_scan {
    struct ksu_manager_entry *entries;
    struct known_manager_apk *known_apks;
    u16 count;
    u16 capacity;
    bool complete;
};
static const char *const known_manager_packages[] = {"io.github.fixz.stersu"};
static struct known_manager_apk cached_manager_apks[] = {{12345}};
static u64 cached_dynamic_manager_generation = 9;
static int throne_scan_lock;
static struct cred trusted_cred;
static const struct cred *ksu_cred = &trusted_cred;
static void *current;
static int mode;
static unsigned searches, additions, replacements, prunes, revocations;
static unsigned credential_depth, lock_depth, generation_calls;

static void mutex_lock(int *lock) { (void)lock; lock_depth++; }
static void mutex_unlock(int *lock) { (void)lock; lock_depth--; }
static const struct cred *override_creds(const struct cred *cred)
{
    if (cred != ksu_cred) abort();
    credential_depth++;
    return NULL;
}
static void revert_creds(const struct cred *cred)
{
    (void)cred; credential_depth--;
}
static int task_pid_nr(void *task) { (void)task; return 1; }
static void list_del(struct list_head *head) { (void)head; }
static void kfree(void *value) { free(value); }
static void *kcalloc(size_t count, size_t size, int flags)
{
    (void)flags;
    return mode == 10 ? NULL : calloc(count, size);
}
static u64 ksu_get_dynamic_manager_generation(void)
{
    generation_calls++;
    if (mode == 8 && generation_calls >= 2) return 10;
    if ((mode == 9 || mode == 13) && generation_calls >= 3) return 10;
    return 9;
}
static bool load_packages_list(struct list_head *list, bool *complete)
{
    (void)list;
    if (credential_depth != 1 || lock_depth != 1) abort();
    *complete = mode == 1 || mode == 4 || mode == 7 || mode == 12 || mode == 13;
    return mode != 2;
}
static bool known_manager_apks_unchanged(struct list_head *list, u64 generation)
{
    (void)list; (void)generation; return true;
}
static bool search_managers(const char *root, int depth, struct list_head *list,
                           struct manager_scan *scan)
{
    (void)list;
    if (strcmp(root, "/data/app") || depth != 2 || credential_depth != 1) abort();
    searches++;
    scan->known_apks[0].appid = 10266;
    if (mode != 11) {
        scan->entries = calloc(1, sizeof(*scan->entries));
        if (!scan->entries) abort();
        scan->entries[0].uid = 10266;
        scan->entries[0].signature_index = mode == 9 ? 255 : 0;
        scan->count = 1;
    }
    return mode != 3;
}
static int ksu_replace_managers(const struct ksu_manager_entry *entries, u16 count)
{
    if (!entries || count != 1 || entries[0].uid != 10266) abort();
    replacements++;
    return mode == 12 ? -12 : 0;
}
static void ksu_register_manager(unsigned uid, unsigned char signature_index)
{
    if (uid != 10266 || signature_index != (mode == 9 ? 255 : 0)) abort();
    additions++;
}
static void ksu_unregister_manager_by_signature_index(unsigned char signature_index)
{
    if (signature_index != KSU_SIGNATURE_INDEX_DYNAMIC_MANAGER) abort();
    revocations++;
}
static bool is_uid_exist(unsigned uid, char *package, void *data)
{
    (void)uid; (void)package; (void)data; return true;
}
static void ksu_prune_allowlist(bool (*predicate)(unsigned, char *, void *), void *data)
{
    (void)predicate; (void)data; prunes++;
}
'''


MAIN = r'''
int main(int argc, char **argv)
{
    unsigned flags = TRACK_THRONE_FORCE_SEARCH_MGR;
    unsigned expected_searches = 1, expected_additions = 0;
    unsigned expected_replacements = 0, expected_prunes = 0, expected_revocations = 0;
    unsigned expected_cache = 12345;
    mode = argc == 2 ? atoi(argv[1]) : -1;
    switch (mode) {
    case 0: expected_additions = 1; break;
    case 1: expected_replacements = 1; expected_prunes = 1; expected_cache = 10266; break;
    case 2: expected_searches = 0; break;
    case 3: break;
    case 4: flags = 0; expected_searches = 0; expected_prunes = 1; break;
    case 5: flags = 0; expected_additions = 1; break;
    case 6: flags = TRACK_THRONE_PRUNE_ONLY; expected_searches = 0; break;
    case 7: flags = TRACK_THRONE_PRUNE_ONLY; expected_searches = 0; expected_prunes = 1; break;
    case 8: break;
    case 9: expected_additions = 1; expected_revocations = 1; break;
    case 10: expected_searches = 0; break;
    case 11: break;
    case 12: expected_replacements = 1; expected_prunes = 1; break;
    case 13: expected_replacements = 1; expected_prunes = 1; expected_revocations = 1; break;
    default: return 2;
    }
    do_track_throne(flags);
    if (searches != expected_searches || additions != expected_additions ||
        replacements != expected_replacements || prunes != expected_prunes ||
        revocations != expected_revocations || cached_manager_apks[0].appid != expected_cache ||
        cached_dynamic_manager_generation != 9 || credential_depth || lock_depth) {
        fprintf(stderr, "case %d: search=%u add=%u replace=%u prune=%u revoke=%u cache=%u\n",
                mode, searches, additions, replacements, prunes, revocations,
                cached_manager_apks[0].appid);
        return 1;
    }
    return 0;
}
'''


class ManagerScanPublicationTest(unittest.TestCase):
    def test_real_scanner_preserves_partial_state_and_generation_checks(self):
        with tempfile.TemporaryDirectory(prefix="ksu-manager-publish-") as directory:
            source = Path(directory) / "publication.c"
            binary = Path(directory) / "publication"
            source.write_text(GLUE + scanner_source() + MAIN, encoding="ascii")
            subprocess.run(
                [os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra",
                 "-Werror", "-Wno-unused-function", "-Wno-unused-variable",
                 str(source), "-o", str(binary)], check=True,
            )
            for case in range(14):
                with self.subTest(case=case):
                    result = subprocess.run([str(binary), str(case)], text=True, capture_output=True)
                    self.assertEqual(result.returncode, 0, result.stderr)


if __name__ == "__main__":
    unittest.main()
