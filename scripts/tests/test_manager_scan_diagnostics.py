"""Exercise the real package-list reader's recovery and diagnostics under WSL.

These fixtures establish scanner behavior, not the tablet's protected-file
contents. KSU_MANAGER_SCAN_TEST_REF=HEAD tests the committed implementation.
"""

import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]


def reader_source():
    relative = "kernel/manager/throne_tracker.c"
    ref = os.environ.get("KSU_MANAGER_SCAN_TEST_REF")
    if ref:
        source = subprocess.check_output(
            ["git", "show", f"{ref}:{relative}"], cwd=ROOT, text=True
        )
    else:
        source = (ROOT / relative).read_text(encoding="utf-8")
    match = re.search(
        r"^static bool load_packages_list\(struct list_head \*uid_list.*?\)\n"
        r"\{.*?^\}", source, re.MULTILINE | re.DOTALL,
    )
    if match is None:
        raise AssertionError("Missing real package-list reader")
    return match.group(0)


GLUE = r'''
#define _GNU_SOURCE
#include <errno.h>
#include <limits.h>
#include <stdarg.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/types.h>

#define KSU_MAX_PACKAGE_NAME 256
#define SYSTEM_PACKAGES_LIST_PATH "/data/system/packages.list"
#define O_RDONLY 0
#define GFP_KERNEL 0
#define min_t(type, a, b) ((type)(a) < (type)(b) ? (type)(a) : (type)(b))
#define IS_ERR(p) ((intptr_t)(p) < 0)
#define PTR_ERR(p) ((long)(intptr_t)(p))
#define pr_err(...) diagnostic(__VA_ARGS__)
#define pr_warn(...) diagnostic(__VA_ARGS__)

typedef uint32_t u32;
struct list_head { struct list_head *next; };
struct uid_data {
    struct list_head list;
    u32 uid;
    char package[KSU_MAX_PACKAGE_NAME];
};
struct file { int unused; };
static struct file fixture_file;
static const char *fixture;
static int fault;
static char messages[2048];
static unsigned close_count;

static void diagnostic(const char *format, ...)
{
    va_list ap;
    size_t used = strlen(messages);
    va_start(ap, format);
    vsnprintf(messages + used, sizeof(messages) - used, format, ap);
    va_end(ap);
}
static struct file *filp_open(const char *path, int flags, int mode)
{
    (void)path; (void)flags; (void)mode;
    return fault == 1 ? (struct file *)(intptr_t)-EACCES : &fixture_file;
}
static int filp_close(struct file *file, void *id)
{
    (void)file; (void)id;
    close_count++;
    return 0;
}
static ssize_t kernel_read(struct file *file, void *out, size_t count, loff_t *pos)
{
    size_t remaining;
    (void)file;
    if (fault == 2)
        return -EIO;
    if (fault == 3 && count > 1)
        return 0;
    remaining = strlen(fixture) - (size_t)*pos;
    if (count > remaining)
        count = remaining;
    if (fault == 5 && count > 1)
        count--;
    memcpy(out, fixture + *pos, count);
    *pos += (loff_t)count;
    return (ssize_t)count;
}
static int kstrtou32(const char *value, unsigned base, u32 *out)
{
    char *end;
    unsigned long number;
    errno = 0;
    number = strtoul(value, &end, base);
    if (end == value || errno || number > UINT_MAX ||
        (*end && !(*end == '\n' && !end[1])))
        return -EINVAL;
    *out = (u32)number;
    return 0;
}
static void *kzalloc(size_t size, int flags)
{
    (void)flags;
    return fault == 4 ? NULL : calloc(1, size);
}
static size_t strscpy(char *out, const char *in, size_t size)
{
    size_t length = strlen(in);
    if (length >= size)
        length = size - 1;
    memcpy(out, in, length);
    out[length] = 0;
    return length;
}
static void list_add_tail(struct list_head *entry, struct list_head *head)
{
    while (head->next)
        head = head->next;
    head->next = entry;
}
'''

MAIN = r'''
int main(int argc, char **argv)
{
    struct list_head list = { 0 };
    bool expected, actual, complete = true, expected_complete = true;
    unsigned expected_entries = 2, entries = 0;
    const char *wanted;
    int case_number = argc == 2 ? atoi(argv[1]) : -1;
    fixture = "com.example.first 10001 0 /data/user/0/first default none\n"
              "io.github.fixz.stersu 10266 0 /data/user/0/stersu default none\n";
    expected = false;
    switch (case_number) {
    case 0: expected = true; wanted = ""; break;
    case 1:
        fixture = "com.example.first 10001 0 unused default none\n"
                  "io.github.fixz.stersu 10266 0 unused default none";
        wanted = "unterminated record at line 2";
        expected_entries = 1;
        break;
    case 2:
        fixture = "com.example.first 10001 0 unused default none\n"
                  "com.example.bad invalid 0 unused default none\n"
                  "io.github.fixz.stersu 10266 0 unused default none\n";
        wanted = "invalid package/UID at line 2";
        expected = true;
        expected_complete = false;
        break;
    case 3: fault = 1; wanted = "open /data/system/packages.list failed: -13"; expected_entries = 0; break;
    case 4: fault = 2; wanted = "read failed at line 1"; expected_entries = 0; break;
    case 5: fault = 3; wanted = "record read failed at line 1"; expected_entries = 0; break;
    case 6: fault = 4; wanted = "allocation failed at line 1"; expected_entries = 0; break;
    case 7:
        fixture = "\n"
                  "io.github.fixz.stersu 10266 0 unused default none\n";
        expected = true;
        expected_complete = false;
        expected_entries = 1;
        wanted = "invalid package/UID at line 1";
        break;
    case 8:
        fixture = " \tcom.example.first\t 10001 0 unused default none\r\n"
                  "io.github.fixz.stersu\t10266\r\n";
        expected = true;
        wanted = "";
        break;
    case 9:
        fixture = "io.github.fixz.stersu invalid\n";
        expected = true;
        expected_complete = false;
        expected_entries = 0;
        wanted = "invalid package/UID at line 1";
        break;
    case 10:
        fixture = "io.github.fixz.stersu\n"
                  "com.example.first 10001 0 unused default none\n";
        expected = true;
        expected_complete = false;
        expected_entries = 1;
        wanted = "invalid package/UID at line 1";
        break;
    case 11: {
        static char long_record[700];
        memset(long_record, '0', sizeof(long_record));
        memcpy(long_record, "io.github.fixz.stersu 10266",
               sizeof("io.github.fixz.stersu 10266") - 1);
        long_record[sizeof(long_record) - 2] = '\n';
        long_record[sizeof(long_record) - 1] = 0;
        fixture = long_record;
        expected = true;
        expected_complete = false;
        expected_entries = 0;
        wanted = "invalid package/UID at line 1";
        break;
    }
    case 12: {
        static char many_records[24000];
        const char *valid_record = "com.example.first 10001 0 unused default none\n";
        size_t used = 0;
        unsigned line;
        for (line = 1; line < 354; line++) {
            memcpy(many_records + used, valid_record, strlen(valid_record));
            used += strlen(valid_record);
        }
        strcpy(many_records + used, "broken-record\n"
               "io.github.fixz.stersu 10266 0 unused default none\n");
        fixture = many_records;
        expected = true;
        expected_complete = false;
        expected_entries = 354;
        wanted = "invalid package/UID at line 354";
        break;
    }
    case 13:
        fault = 5;
        expected_entries = 0;
        wanted = "record read failed at line 1";
        break;
    case 14:
        fixture = "io.github.fixz.stersu 4294967296 unused\n";
        expected = true;
        expected_complete = false;
        expected_entries = 0;
        wanted = "invalid package/UID at line 1";
        break;
    case 15: {
        static char boundary_record[400];
        const char *package = "io.github.fixz.stersu";
        memset(boundary_record, ' ', sizeof(boundary_record));
        memcpy(boundary_record + 249 - strlen(package), package, strlen(package));
        strcpy(boundary_record + 250, "102660 0 unused default none\n");
        fixture = boundary_record;
        expected = true;
        expected_complete = false;
        expected_entries = 0;
        wanted = "invalid package/UID at line 1";
        break;
    }
    default: return 2;
    }
    actual = LOAD_READER(&list, &complete);
    while (list.next) {
        struct uid_data *entry = (struct uid_data *)list.next;
        struct list_head *next = list.next->next;
        if (!strcmp(entry->package, "io.github.fixz.stersu") && entry->uid != 10266)
            return 3;
        if (!strcmp(entry->package, "com.example.bad"))
            return 4;
        entries++;
        free(list.next);
        list.next = next;
    }
    if (actual != expected || (actual && complete != expected_complete) ||
        entries != expected_entries || close_count != (fault == 1 ? 0U : 1U) ||
        (*wanted ? !strstr(messages, wanted) : *messages != 0)) {
        fprintf(stderr, "case %d: valid=%d; complete=%d; entries=%u; closes=%u; diagnostics=%s\n",
                case_number, actual, complete, entries, close_count, messages);
        return 1;
    }
    return 0;
}
'''


class ManagerScanDiagnosticsTest(unittest.TestCase):
    def test_real_reader_recovers_records_but_rejects_io_failures(self):
        with tempfile.TemporaryDirectory(prefix="ksu-manager-scan-") as directory:
            source = Path(directory) / "reader.c"
            binary = Path(directory) / "reader"
            reader = reader_source()
            invocation = "load_packages_list(list, complete)" if "bool *complete" in reader else "load_packages_list(list)"
            source.write_text(
                GLUE + reader + "\n#define LOAD_READER(list, complete) " + invocation + "\n" + MAIN,
                encoding="ascii",
            )
            subprocess.run(
                [os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra",
                 "-Werror", str(source), "-o", str(binary)], check=True,
            )
            for case in range(16):
                with self.subTest(case=case):
                    result = subprocess.run(
                        [str(binary), str(case)], text=True, capture_output=True,
                    )
                    self.assertEqual(result.returncode, 0, result.stderr)


if __name__ == "__main__":
    unittest.main()
