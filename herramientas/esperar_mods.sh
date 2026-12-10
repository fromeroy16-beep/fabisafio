#!/bin/bash
# Espera el resultado de la rama registro-mods para el commit $1 y lo muestra (deja los jars en /tmp/regm/<mod>/).
SHA=$1
for i in $(seq 1 56); do
  rm -rf /tmp/regm && git clone -q --depth 1 -b registro-mods https://github.com/fromeroy16-beep/fabisafio /tmp/regm 2>/dev/null
  if [ -f /tmp/regm/estado.txt ] && grep -q "$SHA" /tmp/regm/estado.txt; then cat /tmp/regm/estado.txt; head -200 /tmp/regm/resumen.txt; exit 0; fi
  sleep 10
done
echo "sin resultado"; cat /tmp/regm/estado.txt 2>/dev/null
