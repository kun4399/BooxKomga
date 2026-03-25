#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: keytool not found. Please install JDK 17+ and retry." >&2
  exit 1
fi

KEYSTORE_DIR="${ROOT_DIR}/.local/keystore"
KEYSTORE_FILE="${KEYSTORE_DIR}/booxkomga-release.jks"
SIGNING_FILE="${ROOT_DIR}/signing.properties"
KEY_ALIAS="booxkomga-release"

mkdir -p "$KEYSTORE_DIR"

if [[ -f "$KEYSTORE_FILE" && -f "$SIGNING_FILE" ]]; then
  echo "Release signing is already initialized."
  echo "- keystore: $KEYSTORE_FILE"
  echo "- config:   $SIGNING_FILE"
  exit 0
fi

STORE_PASSWORD="$(uuidgen | tr -d '-')$(uuidgen | tr -d '-' | cut -c 1-8)"
# PKCS12 uses the same password for store and key entry.
KEY_PASSWORD="$STORE_PASSWORD"

if [[ ! -f "$KEYSTORE_FILE" ]]; then
  keytool -genkeypair \
    -keystore "$KEYSTORE_FILE" \
    -storetype PKCS12 \
    -storepass "$STORE_PASSWORD" \
    -alias "$KEY_ALIAS" \
    -keypass "$KEY_PASSWORD" \
    -keyalg RSA \
    -keysize 4096 \
    -validity 9125 \
    -dname "CN=BooxKomga, OU=BooxKomga, O=BooxKomga, L=Shanghai, ST=Shanghai, C=CN"
  chmod 600 "$KEYSTORE_FILE"
else
  echo "Keystore already exists, reusing: $KEYSTORE_FILE"
fi

cat > "$SIGNING_FILE" <<SIGNING
storeFile=$KEYSTORE_FILE
storePassword=$STORE_PASSWORD
keyAlias=$KEY_ALIAS
keyPassword=$KEY_PASSWORD
SIGNING
chmod 600 "$SIGNING_FILE"

cat <<INFO
Release signing initialized.
- keystore: $KEYSTORE_FILE
- config:   $SIGNING_FILE

Important:
1. Keep both files safe.
2. Reuse the same keystore for all future app updates.
INFO
