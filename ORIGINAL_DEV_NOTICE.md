# Notice: the original developer of the starting kernel tree

**Short version:** the kernel tree this branch started from had been prepared by another developer. According to the maintainer, that developer published it in a
GitHub repository and later **deleted the repository**. **No trace of them was found**, so this project cannot credit them by name and does not claim their work as its own.

## What was checked

- **Git history of this branch.** It begins with a single squashed commit made by this project, because the history the maintainer had was a shallow clone.
  There is no earlier commit and no author line to read.
- **The files.** The build script, the configuration overlays and the README were read for an author name, a username or a link. The only names in the tree are
  Samsung's and MediaTek's own code comments from the vendor release, which belong to the vendor and say nothing about who prepared the tree.
- **GitHub.** Repositories and code were searched for the tree's layout and for the custom kernel name it carried. Nothing matched it, and the repositories that do
  carry Samsung's A06 kernel are plain imports of the vendor release with a different layout. No link between them and this tree was found, so none is claimed.

## What this means

- The source of the kernel itself is **Samsung Electronics** (the Galaxy A065 open-source release), **MediaTek** (`kernel_device_modules` and the MT6768 platform) and
  **Google / AOSP** (the Android common kernel, Kleaf and the toolchain), under **GPL-2.0**. Their copyright and licence headers are untouched.
- What this project added is the MochiSU driver in `kernel-6.6/drivers/kernelsu`, the `CONFIG_KSU` options in `mt6768_overlay.config`, the kernel name `-Hoshi`,
  and the build workflow that checks the MochiSU driver in.
- Whatever the unnamed developer did to the starting tree beyond Samsung's release is **not identified and not claimed here**.

## If you are that developer

Please open an issue in this repository (or contact the maintainers by the means listed in `SECURITY.md` on the `main` branch). We will credit you by name and link, or remove
anything of yours, whichever you prefer.
