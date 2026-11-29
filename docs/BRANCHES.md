<p align="center"><img src="images/mochi.png" alt="Mochi" width="100"> <img src="images/hoshi.png" alt="Hoshi" width="100"> <img src="images/kitsune.png" alt="Kitsune" width="100"></p>

# Branches: Mochi, Hoshi and Kitsune

| Branch | What | Builds |
|---|---|---|
| `main` | **MochiSU** (Mochi): the common edition, for any phone | [`build-mochisu.yml`](../.github/workflows/build-mochisu.yml): app `app.mochisu` + a kernel from the source you give it |
| `hoshi` | **MochiSU Hoshi** (Hoshi): the Samsung edition | [`build-hoshi.yml`](../.github/workflows/build-hoshi.yml): app `app.mochisu.hoshi` + a Samsung kernel |
| `susfs` | **MochiSU Kitsune** (Kitsune): the SuSFS edition | [`build-kitsune.yml`](../.github/workflows/build-kitsune.yml): app `app.mochisu.kitsune` (+ optional kernel) |
| `a06-kernel` | A private working branch: the Galaxy A06 (A065) kernel with the driver integrated. Own history; it is not a manager branch | built outside CI, see its `BAKASU_NEXT.md` |

## Why two branches for one codebase

When something breaks only on a Samsung, the first question is whether the fault is in the Samsung part or in the shared part. Two
editions make that answerable: the Samsung code is compiled out of the common edition (`CONFIG_KSU_SAMSUNG_*`,
`CONFIG_KSU_EDITION_HOSHI`), the logs and the Diagnostics report name the edition, and each edition has its own test matrix.
One caveat: a Samsung-only failure is not always the Samsung layer (SELinux, vendor modules and the hypervisor differ too), so this
narrows a problem down without proving it.

## Rules

* All editions are the same code. `hoshi` and `susfs` differ from `main` only in defaults (the app edition built by default, the README
  banner) and may carry their own experiments before they are proven.
* A change to shared code goes to `main` first and is merged into `hoshi` and `susfs`. Never merge `hoshi` or `susfs` into `main`
  (GitHub offers a *Compare & pull request* button after a push; do not press it for these branches).
* Anything Samsung-specific lives behind the Kconfig options above.
* Each edition gets its own tags (`core-vX.Y.Z`, `hoshi-vX.Y.Z`) and stays a pre-release until a phone test passes.

## The mascots by edition

| | Mochi | Hoshi |
|---|---|---|
| Edition | common | Samsung |
| Look | cream-white cat, sakura clip | lavender cat, star |
| App icon | pink gradient | indigo with Hoshi's face |
| Default palette | Sakura | Yoru (night) |

Kitsune (SuSFS edition): orange fox with a ninja headband, indigo app icon, default palette Matcha, and a SuSFS status card on the home screen.
