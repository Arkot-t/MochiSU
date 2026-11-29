<p align="center"><img src="images/hoshi.png" alt="Hoshi" width="110"></p>

# CI is manual-only

Every workflow in `.github/workflows/` now starts only when you press **Run workflow** (`workflow_dispatch`).
Nothing starts on `push`, on pull requests or on tags. This is on purpose: the account that hosts this
project is under GitHub review with a limit of **one Actions run per 10 minutes**, and the previous setup
started several runs at once for every pull request.

## The one-run workflows

* **`build-mochisu.yml`** (*MochiSU - APK + kernel for any phone*): builds the MochiSU app (`app.mochisu`) and, optionally,
  a kernel from the source you point it at (a GitHub repository, or an archive URL). Profile `nongki`. The defaults are the
  Poco F1 on LineageOS 22.2.
* **`build-hoshi.yml`** (*MochiSU Hoshi - APK + kernel for Samsung*): builds the MochiSU Hoshi app (`app.mochisu.hoshi`)
  and, optionally, a full kernel from Samsung's source (GitHub repository or the archive from opensource.samsung.com).
  Profile `samsung` (protections off, or kept with the compatibility layer). Samsung phones on Android 15 with the stock
  GKI kernel, such as the Galaxy A06, cannot load a module, so they need this full-kernel path.
  The Hoshi app also bundles the **Samsung variant** of the loadable module for `android15-6.6` (the A06's KMI): edition marker +
  KDP/RKP/DEFEX compatibility layer + no live kernel-text patching, the same flags as *Build Samsung LKM*. Every other KMI is bundled
  plain until its Samsung build has been checked, and the build refuses any bundled module that does not carry the MochiSU certificate.

* **`bakasu-release.yml`** (*MochiSU Release*): publishes one release **per app**. Run it on `main` (MochiSU), `hoshi` (MochiSU Hoshi) or `susfs`
  (MochiSU Kitsune); the app is picked from the branch (or type `editions`). Type a version such as `v0.1.0-mochi`. It is a **pre-release**
  by default and the notes say plainly what was tested and on which phone. The Hoshi release bundles the Samsung variant of the
  `android15-6.6` module; Kitsune is marked "solo pruebas". Each branch has its own concurrency group.

* **`build-a06.yml`** (*MochiSU kernel for Galaxy A06, built in parts*): builds the A06 (A065, Linux 6.6) kernel of branch `a06-kernel` with the MochiSU
  driver built in. A GitHub runner has 2 cores and the main kernel action alone took 43 minutes, so the build is split: each run is bounded by
  `build_minutes`, saves Bazel's output folder to the Actions cache when it ends (also when it was cut by the time limit) and the next run restores it
  and continues. It downloads `prebuilts/` and the missing `external/` projects from the public AOSP manifest `common-android15-6.6` every time (the tree asks for
  clang r510928, which it provides). The finished run refuses to publish an image that does not contain the pinned MochiSU certificate and uploads
  `a06-kernel-dist` (Image.gz, Image, modules, BUILD-INFO). With `stock_boot_url` (your own stock boot.img) it also repacks it into `boot_new.img` / `boot_new.tar`.
  Nothing is flashed by the workflow. The image it produced was flashed by hand with Odin on a Galaxy A06 (`SM-A065M`, `A065MUBUBCZD2`) and booted with working root.

* **`build-poco-f1.yml`** (*MochiSU kernel for Poco F1*): one job, no inputs to fill in. Builds the Poco F1 kernel on LineageOS 22.2 (4.9,
  legacy driver, manual hooks) and packs the AnyKernel3 zip. The apps come from the other workflows.

* **`build-kitsune.yml`** (*MochiSU Kitsune - APK (SuSFS edition) + optional kernel*): builds the Kitsune app (`app.mochisu.kitsune`); the kernel job is off by
  default. In this project SuSFS is loaded as the guard module from the app's Settings, which every release already bundles.

All three are one run with two jobs (`apk`, `kernel`); untick `build_apk` or `build_kernel` to do only one. They skip the
Windows/macOS/Linux `ksud` builds, which are not part of the APK, but the APK part still builds the loadable modules for every
kernel generation and the `ksud` binaries (about twenty jobs). Whether GitHub counts those jobs against the "one run" limit
is a question for support; the run itself is one.

Rules of thumb while the limit applies:

* One run at a time, wait at least 10 minutes between runs.
* Use `Kernel build scripts` (one small job) before a kernel build, not instead of looking at the code.
* A release is `bakasu-release` with the version typed in (no tag push). Keep `prerelease` ticked until a phone test passed.
* Kernel and LKM builds are the expensive ones. Build one device or one KMI at a time.
* The signing key and passwords belong in repository **Secrets**, never in the repository.

## Why there is no Dependabot file

The repository used to carry a `.github/dependabot.yml`. On a private repository it opened seven automatic pull requests the moment
the code was pushed. With a one-run-at-a-time Actions limit, automatic activity is the one thing to avoid, so the file is gone. If
you want dependency updates later, add it back deliberately and expect those pull requests.

To get automatic checks back later, add `push:` / `pull_request:` to the `on:` block of the workflows you want.

## Go-live checklist (turning Actions on for the first time)

1. **Secrets first.** *Settings → Secrets and variables → Actions*: `KEYSTORE` (the `.jks` in base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
   Without them the APK build stops on purpose, because an APK signed with another key would never be trusted by the kernel.
2. **Ask first, if limits apply.** If the account is limited to one run at a time, ask support whether a run with about twenty jobs counts as one
   run or as twenty. Until you know, build the APK alone (`build_kernel` off) and the kernel alone (`build_apk` off), never both in one go.
3. **Turn Actions on** in *Settings → Actions → General*. Nothing starts by itself: every workflow is manual and there is no Dependabot file.
4. **First run, the smallest one:** `Kernel build scripts` (one small job). Wait at least 10 minutes.
5. **Second run:** `build-mochisu.yml` with `build_apk` off and the kernel fields for your phone. Wait 10 minutes.
6. **Third run:** the APK of the edition you need, with `build_kernel` off. Then download the artifacts and test on the phone.
7. **Releases:** only as pre-release, and only after a phone test. Do not push tags: nothing listens to them.
