#!/bin/sh
# Restaure les fichiers binaires (textures, sons, icônes, gradle-wrapper.jar)
# depuis leurs copies base64 dans assets-encoded/.
# Raison : le premier push du dépôt a été fait via un outil qui ne transporte
# que du texte UTF-8. Une fois les binaires poussés normalement sur GitHub,
# ce script et assets-encoded/ pourront être supprimés.
set -eu
cd "$(dirname "$0")/.."
find assets-encoded -name '*.b64' | while read -r f; do
  dest=${f#assets-encoded/}
  dest=${dest%.b64}
  mkdir -p "$(dirname "$dest")"
  base64 -d "$f" > "$dest"
  echo "restauré : $dest"
done
# gradle-wrapper.jar.b64 est découpé en .part1/.part2 (limite de taille du premier push)
if [ -f assets-encoded/gradle/wrapper/gradle-wrapper.jar.b64.part1 ]; then
  mkdir -p gradle/wrapper
  cat assets-encoded/gradle/wrapper/gradle-wrapper.jar.b64.part1 assets-encoded/gradle/wrapper/gradle-wrapper.jar.b64.part2 | base64 -d > gradle/wrapper/gradle-wrapper.jar
  echo "restauré : gradle/wrapper/gradle-wrapper.jar (parts)"
fi
