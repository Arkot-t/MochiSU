<p align="center"><img src="images/mochi.png" alt="Mochi" width="100"> <img src="images/hoshi.png" alt="Hoshi" width="100"> <img src="images/kitsune.png" alt="Kitsune" width="100"></p>

# Branches: Mochi, Hoshi and Kitsune

| Branch | What | Builds |
|---|---|---|
| `main` | **MochiSU** (Mochi): the common edition, for any phone | [`build-mochisu.yml`](../.github/workflows/build-mochisu.yml): app `app.mochisu` + a kernel from the source you give it |
| `hoshi` | **MochiSU Hoshi** (Hoshi): the Samsung edition | [`build-hoshi.yml`](../.github/workflows/build-hoshi.yml): app `app.mochisu.hoshi` + a Samsung kernel |
| `susfs` | **MochiSU Kitsune** (Kitsune): the SuSFS edition | [`build-kitsune.yml`](../.github/workflows/build-kitsune.yml): app `app.mochisu.kitsune` (+ optional kernel) |

## Why three branches for one codebase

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
* Each edition gets its own tag, `v<VERSION>-<edition>` (for example `v0.2.1-hoshi`), and the number has to match the `VERSION` file. An edition that has not been tried on a phone is released as a pre-release.

## The mascots by edition

| | Mochi | Hoshi |
|---|---|---|
| Edition | common | Samsung |
| Look | cream-white cat, sakura clip | lavender cat, star |
| App icon | pink gradient | indigo with Hoshi's face |
| Default palette | Sakura | Yoru (night) |

Kitsune (SuSFS edition): orange fox with a ninja headband, indigo app icon, default palette Matcha, and a SuSFS status card on the home screen.
