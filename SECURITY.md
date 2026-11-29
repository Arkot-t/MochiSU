# Reporting security issues

MochiSU is a root manager and a kernel driver, so a security bug here can hand root to the wrong app. Please report it privately,
not in a public issue.

**How:** use the **Security → Report a vulnerability** tab of this repository (GitHub private advisories). If that tab is not available
to you, open a plain issue that says only "I have a security report, how can I send it privately?" and leave out the details.

What helps most:

* which edition (MochiSU or MochiSU Hoshi), the app version, and the kernel version;
* what an attacker needs (an installed app, adb, physical access, a flashed zip);
* the steps, and the output of the app's **Diagnostics** (it contains no secrets).

**What counts as in scope:** anything that lets an app or user that is not the signed manager take root or the manager role, a
way around the pinned signing certificate, the kernel driver reading or writing memory it should not, and flashing tools that could
write the wrong partition.

**Not in scope here:** bugs that exist unchanged in the projects MochiSU is built on. Those belong to their own teams
([KernelSU](https://github.com/tiann/KernelSU), [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next)); if you are unsure,
report it here and we will pass it on.

Please give us a reasonable time to fix a report before you publish it. This is a small project tested on only a few phones,
so a fix may take a while, but we will tell you what we are doing.

**The signing key** is never in this repository. If you ever see a `.jks` file or a keystore password in it, that is a security
report: tell us at once.
