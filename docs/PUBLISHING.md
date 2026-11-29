# Publishing MochiSU

How to move this project to a new GitHub account and make it public, and what was checked before doing so.

## What was checked (security review)

Run over **all branches and the whole history** (56 commits) before the move:

| Check | Result |
| --- | --- |
| Keystores (`.jks`, `.keystore`, `.p12`, `.pfx`) tracked now or in any past commit | None |
| `manager/gradle.properties` in every past version | Only Gradle tuning flags, no passwords |
| Token and key patterns (GitHub tokens, AWS, Google, Slack, Telegram bot, Anthropic, `BEGIN PRIVATE KEY`) in `main`, `hoshi`, `susfs`, `server-build` | None |
| Local paths, private addresses, the maintainer's private e-mail in the files | None |
| Commit metadata | One commit carries a private e-mail address (a merge made on GitHub). The clean export below drops all history, so it does not travel |
| Old account links in the files | Three, listed below. `scripts/set-repo-url.sh` rewrites them |
| Branch `a06-kernel` | **Do not publish it.** It is a 99,000-file copy of a vendor kernel tree and contains `kernel/kernel_device_modules-6.6/certs/mtk_signing_key.pem`, a private key that comes with the vendor's source drop. It is not the MochiSU key, but it has no place in a public repository. The clean export leaves the branch out |

What *is* public by design: the MochiSU release certificate's SHA-256 and size are pinned in `kernel/Kbuild`. That is a fingerprint of the
public certificate, not the key. The `.jks` file and its passwords must stay out of git. `scripts/bakasu-keygen.sh` and the workflows never write them to
a commit.

Not covered by a script: a human read of every file. The checks above are pattern searches, so a secret written in an unusual form would be missed.
Before going public, search the new repository for your own passwords and for anything you would not post on a forum.

## Move it

1. **Create the new repository** (empty, no README) on the new account. Keep it *private* until step 6.
2. **Export a clean copy** from a checkout of this repository:

   ```sh
   scripts/export-clean.sh ../MochiSU-public  newowner/MochiSU
   ```

   This builds a fresh repository with the branches `main`, `hoshi` and `susfs`, one commit each (hoshi and susfs branch from main), and points the links
   at `newowner/MochiSU`. The author is `MochiSU <noreply@users.noreply.github.com>` unless you set `GIT_AUTHOR_NAME` and `GIT_AUTHOR_EMAIL`.
3. **Push it:**

   ```sh
   cd ../MochiSU-public
   git remote add origin https://github.com/newowner/MochiSU.git
   git push -u origin main hoshi susfs
   ```
4. **Add the four signing secrets** in *Settings → Secrets and variables → Actions*: `KEYSTORE` (the `.jks`, base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
   `KEY_PASSWORD`. They must be the key whose certificate is pinned in `kernel/Kbuild` (SHA-256
   `89ddfd2882cd972f4dcc0e2296b0fa5116c0897ce2214d33de58df8299e42f07`). The release workflow refuses to build with any other key.
   A different key means a different pinned certificate: run `scripts/bakasu-keygen.sh apply`, rebuild the kernel part, and every phone that already runs a MochiSU kernel would need the new kernel.
5. **Build the release.** Releases do not travel with a git push: the old ones stay behind, so build again in the new repository. The release notes (English) are templates in `.github/release-notes/` and the workflow fills them in; edit them there when a new phone test comes in. Run *MochiSU release* (`bakasu-release.yml`) on each branch. Keep a pre-release for anything you have not tried on a phone (Kitsune today).
   Check the Actions limits of the new account first: the old account allowed one run per 10 minutes, and the new one may differ.
6. **Make it public** when the README, releases and the checklist below look right. Do it in *Settings → General → Danger Zone*. That step is yours.
7. **Post the announcement** (XDA, Telegram) with the three APKs, the status table from the README, and the sentence "MochiSU does not hide root".

## Before you flip it public

- [ ] Search the new repository for your passwords, your e-mail, your real name if you want to stay anonymous.
- [ ] The `Releases` page has the APKs, the checksums, and notes that say what was and was not tested.
- [ ] The repository has a short description and topics (`android`, `root`, `kernelsu`, `kernel`).
- [ ] `SECURITY.md` says how to report a vulnerability; enable *private vulnerability reporting* in the repository settings so that the link works.
- [ ] GPL: each binary you publish (APK, kernel image) needs its source available. The source of the apps and the drivers is this repository at the release tag. A full kernel
  (the A06 image) is built from the vendor's published source plus `kernel/`; link that source in the release notes. Do not publish a kernel image without it.
- [ ] The phones' firmware and stock `boot.img` files are Samsung's: do not upload them.

## Known loose ends

- The Kotlin and C++ package namespace is still `io.github.cat323.bakasu` (the old handle). Users never see it, the app ids are `app.mochisu*`, and renaming a namespace across the JNI is easy to get wrong, so it was left alone.
- `build-a06.yml` checks out the branch `a06-kernel`, which is not part of the export. It will fail in the new repository until you either publish the vendor
  kernel tree yourself (check its licence terms first, and remove the MediaTek test key) or delete that workflow.
- The in-app updater is off unless you build with `-PBAKASU_UPDATE_REPO=newowner/MochiSU`.
- Translations inherited from KernelSU Next still use its Crowdin project (`crowdin.yml`); remove that file if you do not use it.
