#!/usr/bin/env bash
# BakaSU signing helper
#
# The kernel only trusts ONE manager signing certificate (size + SHA-256 in
# kernel/Kbuild). This script creates that key, or reads an existing one, and
# writes the matching values into kernel/Kbuild so kernel and manager agree.
#
#   scripts/mochisu-keygen.sh new  [keystore.jks] [alias]   # create a new key
#   scripts/mochisu-keygen.sh show <keystore.jks> [alias]   # print values of an existing key
#   scripts/mochisu-keygen.sh apply <keystore.jks> [alias]  # write an existing key into kernel/Kbuild
#
# Passwords are read from $KEYSTORE_PASSWORD or asked interactively.
# NEVER commit the .jks file or its password. Store them as GitHub secrets:
#   KEYSTORE (base64 of the .jks), KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KBUILD="$ROOT/kernel/Kbuild"

die() { echo "error: $*" >&2; exit 1; }
command -v keytool >/dev/null || die "keytool not found (install a JDK)"

ask_password() {
    if [ -n "${KEYSTORE_PASSWORD:-}" ]; then
        PASS="$KEYSTORE_PASSWORD"
    else
        read -r -s -p "Keystore password: " PASS; echo
        [ -n "$PASS" ] || die "empty password"
    fi
}

cert_values() {
    local ks="$1" alias="$2" tmp
    tmp="$(mktemp)"
    keytool -exportcert -alias "$alias" -keystore "$ks" -storepass "$PASS" -file "$tmp" >/dev/null 2>&1 \
        || { rm -f "$tmp"; die "could not read alias '$alias' from $ks (wrong password?)"; }
    SIZE="$(printf '0x%x' "$(wc -c <"$tmp")")"
    HASH="$(sha256sum "$tmp" | cut -d' ' -f1)"
    rm -f "$tmp"
}

apply_kbuild() {
    [ -f "$KBUILD" ] || die "$KBUILD not found"
    sed -i -E "s/^(KSU_NEXT_MANAGER_SIZE := ).*/\1$SIZE/" "$KBUILD"
    sed -i -E "s/^(KSU_NEXT_MANAGER_HASH := ).*/\1$HASH/" "$KBUILD"
    echo "[+] kernel/Kbuild updated: KSU_NEXT_MANAGER_SIZE=$SIZE KSU_NEXT_MANAGER_HASH=$HASH"
}

print_values() {
    local ks="$1" alias="$2"
    echo
    echo "Certificate size : $SIZE"
    echo "Certificate hash : $HASH"
    echo
    echo "GitHub secrets (Settings > Secrets and variables > Actions):"
    echo "  KEYSTORE          = output of: base64 -w0 '$ks'"
    echo "  KEYSTORE_PASSWORD = <your keystore password>"
    echo "  KEY_ALIAS         = $alias"
    echo "  KEY_PASSWORD      = <your keystore password>"
}

cmd="${1:-}"
case "$cmd" in
    new)
        KS="${2:-mochisu-release.jks}"
        ALIAS="${3:-bakasu}"
        [ -e "$KS" ] && die "$KS already exists, refusing to overwrite"
        ask_password
        keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias "$ALIAS" \
            -keyalg RSA -keysize 4096 -validity 36500 \
            -storepass "$PASS" -keypass "$PASS" -dname "CN=BakaSU" >/dev/null 2>&1
        chmod 600 "$KS"
        echo "[+] Created $KS (alias $ALIAS). Back it up: losing it means you can never update the app again."
        cert_values "$KS" "$ALIAS"
        apply_kbuild
        print_values "$KS" "$ALIAS"
        ;;
    show|apply)
        KS="${2:-}"; ALIAS="${3:-bakasu}"
        [ -n "$KS" ] && [ -f "$KS" ] || die "usage: $0 $cmd <keystore.jks> [alias]"
        ask_password
        cert_values "$KS" "$ALIAS"
        [ "$cmd" = apply ] && apply_kbuild
        print_values "$KS" "$ALIAS"
        ;;
    *)
        sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'
        exit 1
        ;;
esac
