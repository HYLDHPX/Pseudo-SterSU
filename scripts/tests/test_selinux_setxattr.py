"""Compile the real upstream setxattr hook against instrumented kernel stubs.

Checks permission ordering, native delegation, context errors, audit lengths,
and cached-label behavior across the supported signature variants. No module
is loaded and no device or third-party detector result is changed.
"""
from pathlib import Path
import os
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
VERSIONS = ((5, 10), (5, 15), (6, 1), (6, 6), (6, 12), (6, 18))
SCENARIOS = (
    "system", "non_selinux", "admin", "unlabelled", "not_owner", "inode_error",
    "relabelfrom_denied", "invalid", "embedded_nul", "parse_oom", "fallback",
    "fallback_invalid", "fallback_oom", "relabelto_denied", "transition_denied",
    "associate_denied", "cached_label", "valid", "missing_capable",
    "missing_audit", "missing_transition",
)

GLUE = r'''
#include <assert.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <stdio.h>
#include <errno.h>
#define KERNEL_VERSION(a,b,c) (((a)<<16)|((b)<<8)|(c))
#define __nocfi
#define likely(x) (x)
#define READ_ONCE(x) (x)
#define IS_ERR(x) ((uintptr_t)(x) > (uintptr_t)-4096)
#define PTR_ERR(x) ((int)(intptr_t)(x))
#define XATTR_NAME_SELINUX "security.selinux"
#define CAP_MAC_ADMIN 1
#define CAP_OPT_NOAUDIT 0
#define SBLABEL_MNT 1
#define LABEL_INITIALIZED 1
#define LSM_AUDIT_DATA_DENTRY 1
#define GFP_KERNEL 0
#define GFP_ATOMIC 1
#define AUDIT_SELINUX_ERR 2
#define SECSID_NULL 0
#define FILE__RELABELFROM 1
#define FILE__RELABELTO 2
#define FILESYSTEM__ASSOCIATE 3
#define SECCLASS_FILESYSTEM 7
typedef uint32_t u32;
struct mnt_idmap { int unused; };
struct user_namespace { int unused; };
struct super_block { int unused; };
struct inode { struct super_block *i_sb; };
struct dentry { struct inode *inode; };
struct inode_security_struct { u32 sid, sclass; int initialized; };
struct superblock_security_struct { unsigned flags; u32 sid; };
struct common_audit_data { int type; union { struct dentry *dentry; } u; };
struct audit_buffer { int unused; };
struct ksu_lsm_hook { void *original; };
static struct user_namespace init_user_ns;
static struct inode inode;
static struct dentry dentry = { &inode };
static struct inode_security_struct isec = { 11, 12, LABEL_INITIALIZED };
static struct superblock_security_struct sbsec = { SBLABEL_MNT, 13 };
static struct audit_buffer audit;
static unsigned uid = 10000, orig_calls, avc_calls, parse_calls, fallback_calls;
static unsigned transition_calls, reinit_calls, audit_calls;
static size_t audit_length;
static bool admin, owner = true, inode_error;
static int parse_result, fallback_result, fallback_live_result, avc_fail, transition_error;
static void *backup_sepolicy;
static struct { unsigned val; } current_uid(void) { return (typeof(current_uid())){uid}; }
static void *current_cred(void) { return NULL; }
static u32 current_sid(void) { return 10; }
static int cap_capable(void *cred, struct user_namespace *ns, int cap, int opt)
{ (void)cred; (void)ns; (void)cap; (void)opt; return admin ? 0 : -EPERM; }
static typeof(&cap_capable) cap_capable_fn = cap_capable;
static struct inode *d_backing_inode(struct dentry *d) { return d->inode; }
static struct superblock_security_struct *ksu_selinux_superblock(struct super_block *sb)
{ (void)sb; return &sbsec; }
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6,3,0)
static bool inode_owner_or_capable(struct mnt_idmap *map, struct inode *i)
{ (void)map; (void)i; return owner; }
#elif LINUX_VERSION_CODE >= KERNEL_VERSION(5,12,0)
static bool inode_owner_or_capable(struct user_namespace *ns, struct inode *i)
{ (void)ns; (void)i; return owner; }
#else
static bool inode_owner_or_capable(struct inode *i) { (void)i; return owner; }
#endif
static struct inode_security_struct *ksu_selinux_inode(struct inode *i)
{ (void)i; return inode_error ? (void *)(intptr_t)-EIO : &isec; }
static int reinit(struct inode *i, struct dentry *d)
{ (void)i; (void)d; reinit_calls++; return -EIO; }
static int (*inode_doinit_with_dentry_fn)(struct inode *, struct dentry *) = reinit;
static int ksu_avc_has_perm_compat(u32 sid, u32 target, u32 cls, u32 perm, struct common_audit_data *ad)
{
    (void)sid; (void)target; (void)cls;
    avc_calls++;
    assert(perm == avc_calls);
    assert(ad->type == LSM_AUDIT_DATA_DENTRY && ad->u.dentry == &dentry);
    return avc_fail == (int)avc_calls ? -EACCES : 0;
}
static int security_context_to_sid_live(const void *v, size_t n, u32 *sid)
{ (void)v; (void)n; assert(avc_calls == 1); parse_calls++; *sid = 20; return parse_result; }
static int security_context_to_sid_with_policy(void *p, const void *v, size_t n,
    u32 *backup_sid, u32 def, int gfp, u32 *sid, int *rc)
{
    (void)p; (void)v; (void)n; (void)def; (void)gfp;
    fallback_calls++; *backup_sid = 21; *sid = 20; *rc = fallback_live_result;
    return fallback_result;
}
static int validate_transition(u32 old, u32 newsid, u32 sid, u32 cls)
{
    (void)old; (void)newsid; (void)sid; (void)cls;
    assert(avc_calls == 2); transition_calls++; return transition_error;
}
static typeof(&validate_transition) security_validate_transition_fn = validate_transition;
#define ksu_security_validate_transition_compat(...) security_validate_transition_fn(__VA_ARGS__)
static void *audit_context(void) { return NULL; }
static struct audit_buffer *audit_log_start(void *ctx, int gfp, int type)
{ (void)ctx; (void)gfp; (void)type; audit_calls++; return &audit; }
static void audit_log_format(struct audit_buffer *ab, const char *msg) { (void)ab; (void)msg; }
static void audit_log_n_untrustedstring(struct audit_buffer *ab, const void *value, size_t len)
{ (void)ab; (void)value; audit_length = len; }
static typeof(&audit_log_n_untrustedstring) audit_log_n_untrustedstring_fn = audit_log_n_untrustedstring;
static void audit_log_end(struct audit_buffer *ab) { (void)ab; }
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6,3,0)
static int original(struct mnt_idmap *map, struct dentry *d, const char *name,
    const void *v, size_t n, int flags)
{ (void)map;
#elif LINUX_VERSION_CODE >= KERNEL_VERSION(5,12,0)
static int original(struct user_namespace *ns, struct dentry *d, const char *name,
    const void *v, size_t n, int flags)
{ (void)ns;
#else
static int original(struct dentry *d, const char *name, const void *v, size_t n, int flags)
{
#endif
    (void)v; (void)n;
    assert(d == &dentry && name && flags == 17); orig_calls++; return 73;
}
typedef typeof(&original) inode_setxattr_fn;
static struct ksu_lsm_hook selinux_inode_setxattr_hook = { .original = original };
'''

MAIN = r'''
int main(int argc, char **argv)
{
    assert(argc == 2);
    const char *s = argv[1], *name = XATTR_NAME_SELINUX;
    const char value[] = {'u', 0, 'x', 0};
    int expected = 0;
    if (!strcmp(s, "system")) { uid = 1000; expected = 73; }
    if (!strcmp(s, "non_selinux")) { name = "user.test"; expected = 73; }
    if (!strcmp(s, "admin")) { admin = true; expected = 73; }
    if (!strcmp(s, "unlabelled")) { sbsec.flags = 0; expected = -EOPNOTSUPP; }
    if (!strcmp(s, "not_owner")) { owner = false; expected = -EPERM; }
    if (!strcmp(s, "inode_error")) { inode_error = true; expected = -EIO; }
    if (!strcmp(s, "relabelfrom_denied")) { avc_fail = 1; expected = -EACCES; }
    if (!strcmp(s, "invalid") || !strcmp(s, "embedded_nul")) { parse_result = -EINVAL; expected = -EINVAL; }
    if (!strcmp(s, "parse_oom")) { parse_result = -ENOMEM; expected = -ENOMEM; }
    if (!strncmp(s, "fallback", 8)) {
        parse_result = -EAGAIN;
        if (!strcmp(s, "fallback_invalid")) { fallback_live_result = -EINVAL; expected = -EINVAL; }
        if (!strcmp(s, "fallback_oom")) { fallback_result = -ENOMEM; expected = -ENOMEM; }
    }
    if (!strcmp(s, "relabelto_denied")) { avc_fail = 2; expected = -EACCES; }
    if (!strcmp(s, "transition_denied")) { transition_error = -EPERM; expected = -EPERM; }
    if (!strcmp(s, "associate_denied")) { avc_fail = 3; expected = -EACCES; }
    if (!strcmp(s, "cached_label")) isec.initialized = 0;
    if (!strcmp(s, "missing_capable")) { cap_capable_fn = NULL; expected = 73; }
    if (!strcmp(s, "missing_audit")) { audit_log_n_untrustedstring_fn = NULL; parse_result = -EINVAL; expected = 73; }
    if (!strcmp(s, "missing_transition")) { security_validate_transition_fn = NULL; expected = 73; }
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6,3,0)
    int rc = my_inode_setxattr(NULL, &dentry, name, value, sizeof(value), 17);
#elif LINUX_VERSION_CODE >= KERNEL_VERSION(5,12,0)
    int rc = my_inode_setxattr(&init_user_ns, &dentry, name, value, sizeof(value), 17);
#else
    int rc = my_inode_setxattr(&dentry, name, value, sizeof(value), 17);
#endif
    assert(rc == expected);
    if (!strcmp(s, "missing_audit")) assert(orig_calls == 1 && avc_calls == 1 && parse_calls == 1 && transition_calls == 0);
    else if (!strcmp(s, "missing_transition")) assert(orig_calls == 1 && avc_calls == 2 && parse_calls == 1 && transition_calls == 0);
    else if (expected == 73) assert(orig_calls == 1 && avc_calls == 0 && parse_calls == 0);
    else assert(orig_calls == 0);
    if (!strcmp(s, "unlabelled") || !strcmp(s, "not_owner") || !strcmp(s, "inode_error"))
        assert(avc_calls == 0 && parse_calls == 0);
    if (!strcmp(s, "relabelfrom_denied")) assert(avc_calls == 1 && parse_calls == 0);
    if (expected == -EINVAL) assert(audit_calls == 1 && audit_length == sizeof(value) - 1);
    else assert(audit_calls == 0);
    if (!strncmp(s, "fallback", 8)) assert(fallback_calls == 1);
    else assert(fallback_calls == 0);
    if (!strcmp(s, "relabelto_denied")) assert(avc_calls == 2 && transition_calls == 0);
    if (!strcmp(s, "transition_denied")) assert(avc_calls == 2 && transition_calls == 1);
    if (expected == 0 || !strcmp(s, "associate_denied")) assert(avc_calls == 3 && transition_calls == 1);
    assert(reinit_calls == (!strcmp(s, "cached_label") ? 1U : 0U));
    printf("PASS %s\n", s);
}
'''


class SetxattrHookTest(unittest.TestCase):
    def test_real_hook_signature_and_permission_flow(self):
        source = (ROOT / "kernel/feature/selinux_hide.c").read_text(encoding="utf-8")
        start = source.index("#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 3, 0)\nstatic int __nocfi my_inode_setxattr")
        end = source.index("\nstatic struct ksu_lsm_hook selinux_inode_setxattr_hook =", start)
        hook = source[start:end]
        with tempfile.TemporaryDirectory(prefix="ksu-setxattr-") as directory:
            path = Path(directory) / "hook.c"
            path.write_text(GLUE + hook + MAIN, encoding="utf-8")
            for major, minor in VERSIONS:
                binary = Path(directory) / f"hook-{major}-{minor}"
                version = (major << 16) | (minor << 8)
                subprocess.run([os.environ.get("CC", "cc"), "-std=gnu11", "-Wall", "-Wextra", "-Werror",
                                f"-DLINUX_VERSION_CODE={version}", str(path), "-o", str(binary)], check=True)
                for scenario in SCENARIOS:
                    with self.subTest(kernel=f"{major}.{minor}", scenario=scenario):
                        subprocess.run([str(binary), scenario], check=True, capture_output=True)


if __name__ == "__main__":
    unittest.main()
