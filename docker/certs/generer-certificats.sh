#!/usr/bin/env bash
# Génère l'autorité de certification (AC) de développement et le certificat TLS de l'API Spring Boot.
#
#   docker/certs/generer-certificats.sh          crée ce qui manque
#   docker/certs/generer-certificats.sh --force  régénère le certificat de l'API (l'AC est conservée)
#
# Produit dans docker/certs/dev/ (ignoré par git) :
#   ca.crt / ca.key            AC JobTrack de développement (ca.key ne quitte jamais la machine, n'est monté nulle part)
#   backend.crt                certificat de l'API, signé par l'AC (SAN : backend, localhost, host.docker.internal, 127.0.0.1)
#   backend.key                clé privée PEM PKCS#8, chiffrée AES-256 ; mot de passe : SSL_KEY_PASSWORD dans .env
#
# En production, remplacer ces fichiers par un certificat délivré par une vraie AC (mêmes noms, même format PEM).
set -euo pipefail

ICI="$(cd "$(dirname "$0")" && pwd)"
RACINE="$(cd "$ICI/../.." && pwd)"
SORTIE="$ICI/dev"
ENV_FICHIER="$RACINE/.env"
FORCE="${1:-}"

mkdir -p "$SORTIE"
umask 077

# Mot de passe de la clé privée : lu dans .env, créé s'il n'y est pas
if [ -f "$ENV_FICHIER" ] && grep -q '^SSL_KEY_PASSWORD=.' "$ENV_FICHIER"; then
  SSL_KEY_PASSWORD="$(grep '^SSL_KEY_PASSWORD=' "$ENV_FICHIER" | tail -1 | cut -d= -f2-)"
else
  SSL_KEY_PASSWORD="$(openssl rand -hex 24)"
  printf '\n# Mot de passe de docker/certs/dev/backend.key (généré par docker/certs/generer-certificats.sh)\nSSL_KEY_PASSWORD=%s\n' "$SSL_KEY_PASSWORD" >> "$ENV_FICHIER"
  echo "SSL_KEY_PASSWORD ajouté à .env"
fi
export SSL_KEY_PASSWORD

# 1. Autorité de certification (5 ans), clé EC P-384
if [ ! -f "$SORTIE/ca.key" ]; then
  openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-384 -out "$SORTIE/ca.key"
  openssl req -x509 -new -key "$SORTIE/ca.key" -sha384 -days 1825 \
    -subj "/O=JobTrack/OU=Développement/CN=JobTrack Dev CA" \
    -addext "basicConstraints=critical,CA:TRUE,pathlen:0" \
    -addext "keyUsage=critical,keyCertSign,cRLSign" \
    -addext "subjectKeyIdentifier=hash" \
    -out "$SORTIE/ca.crt"
  echo "AC créée : $SORTIE/ca.crt"
fi

# 2. Certificat de l'API (397 jours, la durée maximale acceptée par les navigateurs), clé EC P-256 chiffrée
#    Signatures ECDSA : ni Java ni Caddy n'acceptent encore les certificats ML-DSA en TLS ; le post-quantique
#    porte sur l'échange de clés (X25519MLKEM768, voir README).
if [ ! -f "$SORTIE/backend.crt" ] || [ "$FORCE" = "--force" ]; then
  openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 \
    -aes-256-cbc -pass env:SSL_KEY_PASSWORD -out "$SORTIE/backend.key"
  openssl req -new -key "$SORTIE/backend.key" -passin env:SSL_KEY_PASSWORD \
    -subj "/O=JobTrack/CN=backend" -out "$SORTIE/backend.csr"
  cat > "$SORTIE/backend.ext" <<'EXT'
basicConstraints=critical,CA:FALSE
keyUsage=critical,digitalSignature
extendedKeyUsage=serverAuth
subjectKeyIdentifier=hash
authorityKeyIdentifier=keyid
subjectAltName=DNS:backend,DNS:localhost,DNS:host.docker.internal,IP:127.0.0.1
EXT
  openssl x509 -req -in "$SORTIE/backend.csr" -CA "$SORTIE/ca.crt" -CAkey "$SORTIE/ca.key" -CAcreateserial \
    -days 397 -sha256 -extfile "$SORTIE/backend.ext" -out "$SORTIE/backend.crt" 2>/dev/null
  rm -f "$SORTIE/backend.csr" "$SORTIE/backend.ext"
  echo "Certificat de l'API créé : $SORTIE/backend.crt"
fi

chmod 600 "$SORTIE/ca.key" "$SORTIE/backend.key"
chmod 644 "$SORTIE/ca.crt" "$SORTIE/backend.crt"
openssl verify -CAfile "$SORTIE/ca.crt" "$SORTIE/backend.crt"
openssl x509 -in "$SORTIE/backend.crt" -noout -enddate -ext subjectAltName | tr -s ' \n' ' '; echo
