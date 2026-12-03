"""Exercise the real dual-policy parser with instrumented policy stubs.

These tests verify early-return work and unchanged parsing results, not a
device timing threshold or whether a third-party root detector passes.
Run in WSL with Python 3 and a C compiler. Set KSU_CONTEXT_TEST_FILE to test
the preserved pre-sync source against the same regression cases.
"""
import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]

GLUE = r'''
#include <assert.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <stdio.h>
#include <string.h>
#include <errno.h>
typedef uint32_t u32;
struct user_datum { u32 value; };
struct role_datum { u32 value; };
struct type_datum { u32 value; bool attribute; };
struct symtab { int kind; bool original; };
struct policydb { struct symtab p_users, p_roles, p_types; };
struct sidtab { int unused; };
struct context { u32 user, role, type; };
static unsigned lookups, mls_calls, destroys;
static bool original_user_missing;
static struct user_datum user = {1};
static struct role_datum role = {1};
static struct type_datum type = {1, false}, added_type = {2, false}, attr = {3, true};
static void context_init(struct context *ctx) { memset(ctx, 0, sizeof(*ctx)); }
static void context_destroy(struct context *ctx) { (void)ctx; destroys++; }
static void *symtab_search(struct symtab *table, const char *name)
{
    lookups++;
    switch (table->kind) {
    case 0: return !strcmp(name, "u") && !(table->original && original_user_missing) ? &user : NULL;
    case 1: return !strcmp(name, "r") ? &role : NULL;
    case 2:
        if (!strcmp(name, "t")) return &type;
        if (!strcmp(name, "added") && !table->original) return &added_type;
        if (!strcmp(name, "attribute")) return &attr;
    }
    return NULL;
}
static int ksu_type_is_original(struct policydb *db, u32 generation, u32 value)
{ (void)db; (void)generation; return value == 1; }
static int mls_context_to_sid(struct policydb *db, char oldc, char *suffix,
    struct context *ctx, struct sidtab *sidtab, u32 def_sid)
{
    (void)db; (void)ctx; (void)sidtab; (void)def_sid;
    mls_calls++;
    return oldc == ':' && !strcmp(suffix, "s0") ? 0 : -EINVAL;
}
static bool policydb_context_isvalid(struct policydb *db, struct context *ctx)
{ (void)db; return ctx->user && ctx->role && ctx->type; }
'''

MAIN = r'''
int main(int argc, char **argv)
{
    assert(argc == 2);
    const char *scenario = argv[1];
    char source[65536], input[65536];
    struct policydb live = {{0, false}, {1, false}, {2, false}};
    struct policydb original = {{0, true}, {1, true}, {2, true}};
    struct sidtab sidtab;
    struct context context, orig_context;
    int orig_rc = 123;
    bool unknown_user = !strncmp(scenario, "user_", 5);
    bool unknown_role = !strncmp(scenario, "role_", 5);
    if (unknown_user || unknown_role) {
        const char *prefix = unknown_user ? "missing:" : "u:missing:";
        size_t offset = strlen(prefix);
        strcpy(source, prefix);
        size_t len = strstr(scenario, "long") ? 32768 : 8;
        memset(source + offset, 'x', len);
        strcpy(source + offset + len, ":t:s0");
    } else if (!strcmp(scenario, "missing_type")) {
        strcpy(source, "u:r:missing:s0");
    } else if (!strcmp(scenario, "attribute")) {
        strcpy(source, "u:r:attribute:s0");
    } else if (!strcmp(scenario, "bad_mls")) {
        strcpy(source, "u:r:t:invalid");
    } else if (!strcmp(scenario, "added_type")) {
        strcpy(source, "u:r:added:s0");
    } else {
        strcpy(source, "u:r:t:s0");
        original_user_missing = !strcmp(scenario, "original_user_missing");
    }
    strcpy(input, source);
    int rc = string_to_context_struct(&live, &original, &sidtab, &sidtab,
        input, source, strlen(source), &context, &orig_context, 1, 0, &orig_rc);
    if (unknown_user || unknown_role) {
        assert(rc == -EINVAL && orig_rc == -EINVAL);
        assert(lookups == (unknown_user ? 1U : 3U));
        size_t offset = strlen(unknown_user ? "missing:" : "u:missing:");
        assert(!strcmp(input + offset, source + offset));
        assert(mls_calls == 0 && destroys == 2);
    } else if (!strcmp(scenario, "missing_type") || !strcmp(scenario, "attribute")) {
        assert(rc == -EINVAL && orig_rc == -EINVAL && mls_calls == 0);
        assert(destroys == 2);
    } else if (!strcmp(scenario, "bad_mls")) {
        assert(rc == -EINVAL && orig_rc == -EINVAL && mls_calls == 2);
        assert(destroys == 2);
    } else {
        assert(rc == 0 && context.user == 1 && context.role == 1);
        if (!strcmp(scenario, "added_type") || original_user_missing) {
            assert(orig_rc == -EINVAL && mls_calls == 1 && destroys == 1);
        } else {
            assert(orig_rc == 0 && mls_calls == 2 && destroys == 0);
            assert(orig_context.user == 1 && orig_context.role == 1 && orig_context.type == 1);
        }
    }
    printf("PASS %s lookups=%u mls=%u\n", scenario, lookups, mls_calls);
}
'''


class ContextParserTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        path = Path(os.environ.get("KSU_CONTEXT_TEST_FILE", ROOT / "kernel/feature/selinux_hide.c"))
        source = path.read_text(encoding="utf-8")
        match = re.search(r"^static int string_to_context_struct\(.*?^\}", source, re.M | re.S)
        assert match, "Real dual-policy parser missing"
        cls.temp = tempfile.TemporaryDirectory(prefix="ksu-context-")
        cls.addClassCleanup(cls.temp.cleanup)
        test_source = Path(cls.temp.name) / "parser.c"
        test_source.write_text(GLUE + match[0] + MAIN, encoding="utf-8")
        cls.binary = Path(cls.temp.name) / "parser"
        subprocess.run(["cc", "-std=gnu11", "-Wall", "-Wextra", "-Werror", str(test_source), "-o", str(cls.binary)], check=True)

    def run_case(self, name):
        subprocess.run([str(self.binary), name], check=True, capture_output=True)

    def test_unknown_user_short(self): self.run_case("user_short")
    def test_unknown_user_long(self): self.run_case("user_long")
    def test_unknown_role_short(self): self.run_case("role_short")
    def test_unknown_role_long(self): self.run_case("role_long")
    def test_missing_type(self): self.run_case("missing_type")
    def test_attribute_not_type(self): self.run_case("attribute")
    def test_invalid_mls(self): self.run_case("bad_mls")
    def test_added_type_policy_results_remain_separate(self): self.run_case("added_type")
    def test_missing_original_user(self): self.run_case("original_user_missing")
    def test_valid_context(self): self.run_case("valid")


if __name__ == "__main__":
    unittest.main()
