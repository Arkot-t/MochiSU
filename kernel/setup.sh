#!/bin/sh
set -eu

# BakaSU (KernelSU-Next based) kernel driver setup.
# Usage from your kernel source root:
#   curl -LSs "https://raw.githubusercontent.com/Cat-323/BakaSU-Next/main/kernel/setup.sh" | bash -
#   curl -LSs "https://raw.githubusercontent.com/Cat-323/BakaSU-Next/main/kernel/setup.sh" | bash -s <commit-or-tag>

GKI_ROOT=$(pwd)
OWNER="${BAKASU_OWNER:-cat-323}"
REPO_NAME="${BAKASU_REPO:-BakaSU-Next}"
# Local checkout directory inside the kernel tree
REPO="BakaSU"

display_usage() {
    echo "Usage: $0 [--cleanup | <commit-or-tag>]"
    echo "  --cleanup:              Cleans up previous modifications made by the script."
    echo "  <commit-or-tag>:        Sets up or updates BakaSU to the specified tag or commit."
    echo "  -h, --help:             Displays this usage information."
    echo "  (no args):              Sets up or updates BakaSU to the latest tag (or the default branch if there are no tags)."
}

initialize_variables() {
    if test -d "$GKI_ROOT/common/drivers"; then
         DRIVER_DIR="$GKI_ROOT/common/drivers"
    elif test -d "$GKI_ROOT/drivers"; then
         DRIVER_DIR="$GKI_ROOT/drivers"
    else
         echo '[ERROR] "drivers/" directory not found.'
         exit 127
    fi

    DRIVER_MAKEFILE=$DRIVER_DIR/Makefile
    DRIVER_KCONFIG=$DRIVER_DIR/Kconfig
}

# Reverts modifications made by this script
perform_cleanup() {
    echo "[+] Cleaning up..."
    if [ -L "$DRIVER_DIR/kernelsu" ]; then
        rm "$DRIVER_DIR/kernelsu" && echo "[-] Symlink removed."
    fi
    if grep -q "kernelsu" "$DRIVER_MAKEFILE"; then
        sed -i '/kernelsu/d' "$DRIVER_MAKEFILE" && echo "[-] Makefile reverted."
    fi
    if grep -q "drivers/kernelsu/Kconfig" "$DRIVER_KCONFIG"; then
        sed -i '/drivers\/kernelsu\/Kconfig/d' "$DRIVER_KCONFIG" && echo "[-] Kconfig reverted."
    fi
    if [ -d "$GKI_ROOT/$REPO" ]; then
        rm -rf "${GKI_ROOT:?}/${REPO:?}" && echo "[-] $REPO directory deleted."
    fi
}

# Sets up or updates the BakaSU environment
setup_kernelsu() {
    echo "[+] Setting up $REPO from $OWNER/$REPO_NAME..."
    if [ -d "$GKI_ROOT/$REPO" ]; then
        echo "[=] Repository already present."
    else
        git clone "https://github.com/$OWNER/$REPO_NAME" "$GKI_ROOT/$REPO" && echo "[+] Repository cloned."
    fi
    cd "$GKI_ROOT/$REPO"
    git stash >/dev/null 2>&1 && echo "[-] Stashed current changes." || true

    BRANCH="$(git rev-parse --abbrev-ref origin/HEAD 2>/dev/null | sed 's@^origin/@@')"
    [ -n "$BRANCH" ] || BRANCH=main
    # Leave a detached tag checkout before pulling
    git checkout "$BRANCH" >/dev/null 2>&1 && echo "[-] Switched to $BRANCH branch."

    git pull && echo "[+] Repository updated."
    if [ -z "${1-}" ]; then
        LATEST_TAG="$(git describe --abbrev=0 --tags 2>/dev/null || true)"
        if [ -n "$LATEST_TAG" ]; then
            git checkout "$LATEST_TAG" && echo "[-] Checked out latest tag $LATEST_TAG."
        else
            echo "[=] No tags found, staying on $BRANCH."
        fi
    else
        git checkout "$1" && echo "[-] Checked out $1." || echo "[-] Could not check out $1, staying on $BRANCH."
    fi
    cd "$DRIVER_DIR"
    ln -sf "$(realpath --relative-to="$DRIVER_DIR" "$GKI_ROOT/$REPO/kernel")" "kernelsu" && echo "[+] Symlink created."

    # Add entries in Makefile and Kconfig if not already existing
    if ! grep -q "kernelsu" "$DRIVER_MAKEFILE"; then
        printf "\nobj-\$(CONFIG_KSU) += kernelsu/\n" >> "$DRIVER_MAKEFILE" && echo "[+] Modified Makefile."
    fi
    if ! grep -q "source \"drivers/kernelsu/Kconfig\"" "$DRIVER_KCONFIG"; then
        sed -i "/endmenu/i\source \"drivers/kernelsu/Kconfig\"" "$DRIVER_KCONFIG" && echo "[+] Modified Kconfig."
    fi
    echo '[+] Done.'
}

# Process command-line arguments
if [ "$#" -eq 0 ]; then
    initialize_variables
    setup_kernelsu
elif [ "$1" = "-h" ] || [ "$1" = "--help" ]; then
    display_usage
elif [ "$1" = "--cleanup" ]; then
    initialize_variables
    perform_cleanup
else
    initialize_variables
    setup_kernelsu "$@"
fi
