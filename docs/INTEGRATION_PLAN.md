<p align="center"><img src="images/mochi.png" alt="Mochi" width="90"> <img src="images/hoshi.png" alt="Hoshi" width="90"> <img src="images/kitsune.png" alt="Kitsune" width="90"></p>

# What MochiSU takes from other KernelSU projects (and what it does not)

Everything below was read in the source of each project (commits noted), plus issue and pull-request threads where it says so.
"Done" means it is in this repository and compiles or passes a test. **Nothing here has been run on a phone.**

| Project (commit) | Done | Next, in this order | Not taking |
|---|---|---|---|
| **KernelSU Next** (`896f45a`) | The base: driver, app, LKM, `ksud`, module system, `spoof` | Merge its fixes monthly | Its kprobes mode on 4.x kernels (reported unreliable: Next issue #493) |
| **BakaSU** (`57b2db6`) | The idea of `ksu_kernel_read_compat`, applied to the legacy driver (fixed manager recognition on 4.9) | 1. an extra manager scan at `post-fs-data` (hardening). 2. its tracepoint hook mode as plan B for kernels where manual hooks fail. 3. its multi-manager key list, only if needed | Nothing |
| **FinaSU** (`a85c03a`) | Rolling counters and the modules donut (`MorphDigits`, `ModulePieChart`), credited in `NOTICE.md` | 1. compile-time hook choice (tracepoint / SuSFS inline) for GKI. 2. its themes and wallpapers, one piece at a time | Dynamic manager; built-in Zygisk / Sui / NoMount (too large, not needed for root to work) |
| **SukiSU Nova** (`1439545`) | Read as a reference | SuSFS pieces for the Kitsune edition, after root is proven on a phone | Dynamic manager (a review of its PR #987 found a permission bypass and locking inside RCU; it was later removed). KPM (reports of freezes and bad pointers, issue #624) |
| **diabl0w/KernelSU** (`76a088c`) | Three ideas: Samsung init that does not fail on non-Samsung kernels; the KDP rlimit types taken from the kernel's own prototypes (compiles on 5.15); the "keep protections" guard | `statx` and `faccessat2` interception in `su` compat (none of the six projects has it; unconfirmed whether it matters); report a hook that failed to install | RKP by patching function entries (its own PR #3879 says *Not tested on hardware*); DEFEX that just returns 0 |
| **Ben2557** (`dm2q`) | The Samsung KDP / RKP / DEFEX layer, credited | Test it on a real Samsung | Nothing |
| **KernelSU** (`2a60b28`) | Reference for the design and the recognition path | Nothing | Non-GKI support was dropped upstream |

## Why Ben2557 and diabl0w are not merged

Their KDP code uses the same Samsung helpers. They differ in DEFEX (Ben2557 synchronises the DEFEX credentials after a uid change; diabl0w
replaces the enforcement function by one that returns 0) and in RKP (Ben2557 uses kprobes plus a no-patch-text option; diabl0w rewrites
function entries with branches). Ben2557's choices match what people who ported KernelSU to other Samsung models describe (self-reported),
so they stay the default, and diabl0w's RKP approach would only come back as an off-by-default experiment on the `hoshi` branch.

## What "the final version" needs

1. **A phone test of the common edition** (Poco F1): `Crowning manager` in `dmesg`, the app says *Working*, `su -c id` works from Termux.
2. **The Galaxy A06 kernel** built and booted (needs Samsung's toolchain package). A loadable module is not a way in there.
3. The items under "Next", one at a time, each with a test that fails without it.
4. Real screenshots of the app (needs a working Roborazzi run, see `tools/screenshots/README.md`) in place of the mockups.
