#!/bin/bash
# Espera a que la rama registro tenga el resultado del commit $1 y lo muestra.
SHA=$1; cd /home/claude
for i in $(seq 1 56); do
  rm -rf /tmp/reg && git clone -q --depth 1 -b registro https://github.com/fromeroy16-beep/fabisafio /tmp/reg 2>/dev/null
  if [ -f /tmp/reg/estado.txt ] && grep -q "$SHA" /tmp/reg/estado.txt; then cat /tmp/reg/estado.txt; cat /tmp/reg/resumen.txt | head -150; exit 0; fi
  sleep 10
done
echo "sin resultado"; cat /tmp/reg/estado.txt 2>/dev/null
