#!/usr/bin/env python3
"""Genera la textura y los modelos de la radio (parlante de hombro). Uso: generar.py
Escribe en ../src/main/resources/assets/fabisafio_radio/. Los números de 'display' son lo que se ajusta para la pose."""
import json, math, os
from PIL import Image, ImageDraw

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "fabisafio_radio")
os.makedirs(os.path.join(RAIZ, "textures", "block"), exist_ok=True)
os.makedirs(os.path.join(RAIZ, "models", "block"), exist_ok=True)
os.makedirs(os.path.join(RAIZ, "models", "item"), exist_ok=True)
os.makedirs(os.path.join(RAIZ, "blockstates"), exist_ok=True)

# ---------------- textura 64x64 ----------------
CUERPO = (43, 45, 51, 255)
CUERPO2 = (54, 57, 66, 255)
CUERPO3 = (34, 36, 41, 255)
NEGRO = (21, 23, 27, 255)
ARO = (96, 102, 115, 255)
PUNTO = (58, 62, 72, 255)
LCD = (127, 209, 139, 255)
LCD2 = (92, 168, 106, 255)
ROJO = (192, 57, 43, 255)
AMBAR = (230, 160, 50, 255)
METAL = (154, 160, 168, 255)
PLATA = (201, 206, 214, 255)

im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
d = ImageDraw.Draw(im)

def rect(x1, y1, x2, y2, c):  # x2,y2 exclusivos
    d.rectangle([x1, y1, x2 - 1, y2 - 1], fill=c)

def parlante(cx, cy, r):  # círculo con aro y puntos, centro en píxel (cx, cy) de la región ya desplazado
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            dist = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if dist <= r:
                if dist > r - 1.1:
                    im.putpixel((x, y), ARO)
                elif (x + y) % 2 == 0:
                    im.putpixel((x, y), PUNTO)
                else:
                    im.putpixel((x, y), NEGRO)
            elif dist <= r + 0.9:
                im.putpixel((x, y), CUERPO3)

# frente (0,0)-(14,9)
rect(0, 0, 14, 9, CUERPO2)
rect(0, 0, 14, 1, CUERPO3); rect(0, 8, 14, 9, CUERPO3)
rect(4, 1, 10, 3, NEGRO); rect(5, 1, 9, 2, LCD); rect(5, 2, 9, 3, LCD2)   # pantalla
im.putpixel((1, 1), ROJO); im.putpixel((12, 1), AMBAR)
parlante(3.6, 5.6, 3.2)
parlante(10.4, 5.6, 3.2)
# atrás (16,0)-(30,9)
rect(16, 0, 30, 9, CUERPO)
for y in (2, 4, 6):
    rect(18, y, 28, y + 1, CUERPO3)
rect(26, 7, 29, 8, ROJO)
# costados (32,0)-(38,9) y (40,0)-(46,9)
for x0 in (32, 40):
    rect(x0, 0, x0 + 6, 9, CUERPO)
    rect(x0, 0, x0 + 6, 1, CUERPO3); rect(x0, 8, x0 + 6, 9, CUERPO3)
    for y in (2, 4, 6):
        rect(x0 + 1, y, x0 + 5, y + 1, CUERPO3)
# arriba (0,10)-(14,16)
rect(0, 10, 14, 16, CUERPO)
rect(1, 11, 13, 12, CUERPO3)
for x in (2, 4, 6):
    rect(x, 13, x + 1, 15, METAL)
rect(9, 13, 12, 15, NEGRO); rect(10, 13, 11, 14, ROJO)
# abajo (16,10)-(30,16)
rect(16, 10, 30, 16, CUERPO3)
# parches lisos
rect(48, 0, 52, 4, METAL)
rect(48, 4, 52, 8, PLATA)
rect(54, 0, 58, 4, NEGRO)
rect(54, 4, 58, 8, ROJO)
rect(60, 0, 64, 4, PLATA)
im.save(os.path.join(RAIZ, "textures", "block", "radio.png"))

# ---------------- modelo ----------------
def cara(u1, v1, u2, v2):
    return {"uv": [u1, v1, u2, v2], "texture": "#0"}

def solido(parche):
    x, y = parche
    return {k: cara(x, y, x + 4, y + 4) for k in ("north", "south", "east", "west", "up", "down")}

M_METAL, M_PLATA, M_NEGRO, M_ROJO, M_PERILLA = (48, 0), (48, 4), (54, 0), (54, 4), (60, 0)
elementos = [
    {"name": "cuerpo", "from": [1, 0, 5], "to": [15, 9, 11], "faces": {
        "north": cara(0, 0, 14, 9), "south": cara(16, 0, 30, 9),
        "east": cara(32, 0, 38, 9), "west": cara(40, 0, 46, 9),
        "up": cara(0, 10, 14, 16), "down": cara(16, 10, 30, 16)}},
    {"name": "asa izquierda", "from": [3, 9, 7], "to": [4, 11, 9], "faces": solido(M_METAL)},
    {"name": "asa derecha", "from": [12, 9, 7], "to": [13, 11, 9], "faces": solido(M_METAL)},
    {"name": "asa barra", "from": [3, 11, 7], "to": [13, 12, 9], "faces": solido(M_METAL)},
    {"name": "perilla 1", "from": [5, 9, 5.5], "to": [7, 10, 7.5], "faces": solido(M_PERILLA)},
    {"name": "perilla 2", "from": [9, 9, 5.5], "to": [11, 10, 7.5], "faces": solido(M_ROJO)},
    {"name": "antena", "from": [13.5, 9, 9.5], "to": [14.5, 15, 10.5],
     "rotation": {"angle": 22.5, "axis": "z", "origin": [14, 9, 10]}, "faces": solido(M_PLATA)},
]
bloque = {"texture_size": [64, 64], "textures": {"0": "fabisafio_radio:block/radio", "particle": "fabisafio_radio:block/radio"},
          "elements": elementos}
json.dump(bloque, open(os.path.join(RAIZ, "models", "block", "radio.json"), "w"), indent=1)

# Cómo se ve en la mano, en el inventario, en el suelo... (los números de las manos se ajustan con el boceto)
item = {"parent": "fabisafio_radio:block/radio", "display": {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -1, 0], "scale": [0.8, 0.8, 0.8]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, -3, 0], "scale": [0.9, 0.9, 0.9]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 6, 0], "scale": [0.9, 0.9, 0.9]},
    # medidos en el boceto 3D: con el brazo levantado (cabeceo -2.5, alabeo 0.12) la radio queda derecha sobre el hombro y la mano encima del asa
    "thirdperson_righthand": {"rotation": [-53.2, 6.9, 0], "translation": [1.54, -3.63, 1.8], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_lefthand": {"rotation": [-53.2, -6.9, 0], "translation": [-1.54, -3.63, 1.8], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, -25, 0], "translation": [0, 1, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"rotation": [0, 25, 0], "translation": [0, 1, 0], "scale": [0.55, 0.55, 0.55]},
}}
json.dump(item, open(os.path.join(RAIZ, "models", "item", "radio.json"), "w"), indent=1)

estados = {"variants": {f"facing={f}": {"model": "fabisafio_radio:block/radio", **({"y": y} if y else {})}
                        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
json.dump(estados, open(os.path.join(RAIZ, "blockstates", "radio.json"), "w"), indent=1)
print("listo")
