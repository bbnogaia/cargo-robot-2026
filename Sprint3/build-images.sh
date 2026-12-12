#!/usr/bin/env bash
# Costruisce le distribuzioni Gradle e le immagini Docker di CargoCompany.
# Da lanciare dalla cartella Sprint3 sulla macchina di sviluppo (serve Java 17).
set -euo pipefail
cd "$(dirname "$0")"

(cd cargobot3    && ./gradlew --no-daemon clean distTar)
(cd cc_webserver && ./gradlew --no-daemon clean distTar)

docker compose -f cargocompany.yaml build

echo
echo "Immagini pronte. Avvio:  docker compose -f cargocompany.yaml up"
