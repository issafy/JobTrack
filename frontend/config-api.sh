#!/bin/sh
# Exécuté au démarrage du conteneur nginx : écrit l'adresse de l'API (variable API_URL) dans config.js.
set -eu
printf "window.JOBTRACK_API = '%s';\n" "${API_URL:-http://localhost:8080/api}" > /usr/share/nginx/html/config.js
