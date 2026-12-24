#!/usr/bin/env bash
# Run from the project root (Git Bash on Windows). Prints a 15-minute dev token.
set -euo pipefail
mkdir -p .dev-keys src/main/resources
if [ ! -f .dev-keys/private.pem ]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out .dev-keys/private.pem 2>/dev/null
  openssl pkey -in .dev-keys/private.pem -pubout -out src/main/resources/dev-public.pem
fi
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
header=$(printf '{"alg":"RS256","typ":"JWT"}' | b64)
payload=$(printf '{"sub":"user-1","iss":"https://auth.local","aud":"callback-service","exp":%d}' $(($(date +%s)+900)) | b64)
signature=$(printf '%s.%s' "$header" "$payload" | openssl dgst -sha256 -sign .dev-keys/private.pem -binary | b64)
echo "$header.$payload.$signature"
