#!/usr/bin/env python3
"""Genera texturas 16x16, modelos, blockstate y textos del mod vista. Uso: python3 tools/generar.py"""
import json, os
from PIL import Image

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "fabisafio_mercado")
TEX_ITEM = os.path.join(RAIZ, "textures", "item")
TEX_BLOQ = os.path.join(RAIZ, "textures", "block")
for d in (TEX_ITEM, TEX_BLOQ, os.path.join(RAIZ, "models", "item"), os.path.join(RAIZ, "models", "block"),
          os.path.join(RAIZ, "blockstates"), os.path.join(RAIZ, "lang")):
    os.makedirs(d, exist_ok=True)


def hx(c):
    c = c.lstrip("#")
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def mezcla(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def lienzo():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), c)


# ---------------- latas ----------------
PLATA = hx("#c9ced6")
PLATA_OSC = hx("#8e95a1")
PLATA_CLARO = hx("#eef1f5")

LATAS = {
    "lata_gol": ("#d4262e", "#7a141a", "#ff7a2e", "bola"),
    "lata_bufalo": ("#2d6fd6", "#17376f", "#9fd0ff", "cuernos"),
    "lata_bestia": ("#2f9a2f", "#10260f", "#b6ff5a", "ojo"),
    "lata_trueno": ("#e0a824", "#5a3d0c", "#fff0a0", "rayo"),
    "lata_colmillo": ("#1d1d22", "#3a1a7a", "#7b3fe4", "colmillos"),
}

EMBLEMAS = {
    "bola": [".XX.", "XXXX", "XXXX", ".XX."],
    "cuernos": ["X..X", "XX.XX"[:4], ".XX.", ".XX."],
    "ojo": [".XX.", "XOOX", "XOOX", ".XX."],
    "rayo": ["..XX", ".XX.", "XXXX", ".XX."],
    "colmillos": ["XXXX", "X..X", ".XX.", ".XX."],
}


def lata(nombre, principal, banda, acento, emblema):
    p, b, a = hx(principal), hx(banda), hx(acento)
    im = lienzo()
    # cuerpo: cilindro recto x4..11
    for x in range(4, 12):
        k = 1.12 if x <= 5 else (0.82 if x >= 10 else 1.0)
        for y in range(3, 14):
            im.putpixel((x, y), mezcla(p, k))
    # franja inferior oscura
    for x in range(4, 12):
        k = 1.12 if x <= 5 else (0.82 if x >= 10 else 1.0)
        for y in (11, 12, 13):
            im.putpixel((x, y), mezcla(b, k))
    # rayas diagonales de acento
    for i in range(0, 8):
        x, y = 4 + i, 10 - i // 2
        if 3 <= y <= 10:
            im.putpixel((x, y), mezcla(a, 1.0 if x < 10 else 0.8))
    # emblema 4x4 al centro
    em = EMBLEMAS[emblema]
    for j, fila in enumerate(em):
        for i, ch in enumerate(fila[:4]):
            if ch in "XO":
                im.putpixel((6 + i, 5 + j), mezcla(a if ch == "X" else b, 1.0))
    # tapa y base planas, mismo ancho que el cuerpo
    for x in range(4, 12):
        k = PLATA_CLARO if x <= 5 else (PLATA_OSC if x >= 10 else PLATA)
        im.putpixel((x, 2), k)
        im.putpixel((x, 14), PLATA_OSC if x >= 10 else PLATA)
    # aro elevado (un solo borde) arriba
    for x in range(5, 11):
        im.putpixel((x, 1), PLATA if x < 9 else PLATA_OSC)
    # anilla y abertura al centro
    im.putpixel((7, 1), hx("#4a4f58"))
    im.putpixel((8, 1), hx("#4a4f58"))
    im.putpixel((9, 2), hx("#4a4f58"))
    im.save(os.path.join(TEX_ITEM, nombre + ".png"))


for n, (p, b, a, e) in LATAS.items():
    lata(n, p, b, a, e)

# ---------------- sodas y botellas ----------------
def botella(nombre, vidrio, liquido, etiqueta, tapa, cuello_largo=False):
    g, l, e, t = hx(vidrio), hx(liquido), hx(etiqueta), hx(tapa)
    im = lienzo()
    # cuello
    rect(im, 7, 2, 8, 5, g)
    rect(im, 7, 1, 8, 1, t)
    # hombros y cuerpo
    rect(im, 6, 6, 9, 6, g)
    rect(im, 5, 7, 10, 14, g)
    # liquido dentro
    rect(im, 6, 8, 9, 13, l)
    rect(im, 7, 5, 8, 5, l) if not cuello_largo else None
    # etiqueta
    rect(im, 5, 9, 10, 11, e)
    rect(im, 6, 10, 9, 10, mezcla(e, 0.6))
    # brillo
    for y in range(7, 14):
        im.putpixel((5, y), mezcla(g, 1.4))
    for y in range(7, 14):
        im.putpixel((10, y), mezcla(g, 0.7))
    im.putpixel((6, 8), hx("#ffffff"))
    im.save(os.path.join(TEX_ITEM, nombre + ".png"))


botella("soda_negra", "#2b1a12", "#1a0e08", "#e8e0d0", "#b02020")
botella("soda_blanca", "#e8f0e8", "#f4f4ea", "#2f9a5a", "#e8e8e8")
botella("botella_ron", "#6b4a24", "#a8651c", "#f0e2b8", "#222222")
botella("botella_vodka", "#dfe8ee", "#eef4f8", "#2a5fa8", "#b8c0c8")
botella("botella_whisky", "#7a5a2a", "#c98a28", "#1e1e1e", "#6b3a14")
botella("botella_pisco", "#cfd8d0", "#e4ead8", "#8a2a6a", "#d8b03a")

# ---------------- tragos ----------------
VIDRIO = (200, 228, 240, 255)
VIDRIO_B = (235, 248, 255, 255)
VIDRIO_O = (140, 170, 188, 255)


def vaso_alto(im, ancho0, ancho1, y0, y1):
    """Contorno de un vaso recto; devuelve las filas interiores."""
    for y in range(y0, y1 + 1):
        rect(im, ancho0, y, ancho1, y, VIDRIO)
        im.putpixel((ancho0, y), VIDRIO_B)
        im.putpixel((ancho1, y), VIDRIO_O)
    rect(im, ancho0, y1, ancho1, y1, VIDRIO_O)


def llenar(im, x0, x1, y0, y1, capas):
    """Rellena de abajo arriba con una o varias capas (lista de colores)."""
    n = y1 - y0 + 1
    for j in range(n):
        y = y1 - j
        c = capas[min(len(capas) - 1, j * len(capas) // n)]
        rect(im, x0, y, x1, y, hx(c))


def hielo(im, x0, x1, y):
    for x in range(x0, x1 + 1, 3):
        rect(im, x, y, min(x + 1, x1), y + 1, (235, 245, 255, 235))


def trago(nombre, tipo, capas, espuma=None, adorno=None, con_hielo=False, pajita=None):
    im = lienzo()
    if tipo == "alto":
        vaso_alto(im, 5, 10, 4, 14)
        llenar(im, 6, 9, 6, 13, capas)
        if con_hielo:
            hielo(im, 6, 9, 7)
        top = 5
        x0, x1 = 5, 10
    elif tipo == "bajo":
        vaso_alto(im, 4, 11, 8, 14)
        llenar(im, 5, 10, 9, 13, capas)
        if con_hielo:
            hielo(im, 5, 10, 10)
        top = 8
        x0, x1 = 4, 11
    elif tipo == "huracan":
        for y in range(3, 15):
            ancho = 2 if y in (3, 4) else (3 if y in (5, 6) else 3)
            x0_, x1_ = (8 - 3, 7 + 3) if 6 <= y <= 11 else (8 - 2, 7 + 2)
            rect(im, x0_, y, x1_, y, VIDRIO)
            im.putpixel((x0_, y), VIDRIO_B)
            im.putpixel((x1_, y), VIDRIO_O)
        rect(im, 5, 14, 10, 14, VIDRIO_O)
        llenar(im, 6, 9, 6, 13, capas)
        top = 4
        x0, x1 = 6, 9
    elif tipo == "copa":  # coupe
        rect(im, 3, 5, 12, 5, VIDRIO_B)
        rect(im, 4, 6, 11, 7, VIDRIO)
        rect(im, 5, 8, 10, 8, VIDRIO)
        rect(im, 7, 9, 8, 12, VIDRIO)
        rect(im, 5, 13, 10, 13, VIDRIO_O)
        for y, (a, b) in {6: (5, 10), 7: (5, 10), 8: (6, 9)}.items():
            rect(im, a, y, b, y, hx(capas[0]) if len(capas) == 1 else hx(capas[(y - 6) % len(capas)]))
        top = 5
        x0, x1 = 3, 12
    elif tipo == "taza":  # mula
        vaso_alto(im, 4, 10, 6, 14)
        rect(im, 11, 8, 12, 8, hx("#b8764a"))
        rect(im, 12, 9, 12, 11, hx("#b8764a"))
        rect(im, 11, 12, 12, 12, hx("#b8764a"))
        for y in range(6, 15):
            rect(im, 4, y, 10, y, hx("#c8885a"))
            im.putpixel((4, y), hx("#e0a878"))
            im.putpixel((10, y), hx("#8a5532"))
        llenar(im, 5, 9, 7, 13, capas)
        top = 6
        x0, x1 = 4, 10
    elif tipo == "chico":
        rect(im, 5, 6, 10, 6, VIDRIO_B)
        rect(im, 6, 7, 9, 8, VIDRIO)
        rect(im, 7, 9, 8, 12, VIDRIO)
        rect(im, 5, 13, 10, 13, VIDRIO_O)
        rect(im, 6, 7, 9, 8, hx(capas[0]))
        top = 6
        x0, x1 = 5, 10
    if espuma:
        rect(im, x0 + 1, top + 1, x1 - 1, top + 1, hx(espuma))
    if adorno:
        col, px, py = adorno
        im.putpixel((px, py), hx(col))
        im.putpixel((px + 1, py), hx(col))
        im.putpixel((px, py - 1), hx(col))
    if pajita:
        for k in range(4):
            im.putpixel((9 + k // 2, 3 - k // 2 + 1), hx(pajita))
    im.save(os.path.join(TEX_ITEM, nombre + ".png"))


trago("trago_piscola", "alto", ["#3b2013"], con_hielo=True)
trago("trago_pisco_sour", "copa", ["#ecdf9a"], espuma="#fbf6dc", adorno=("#7a1a1a", 7, 4))
trago("trago_chilcano", "alto", ["#e8e08a"], adorno=("#5fb83a", 9, 4), con_hielo=True)
trago("trago_terremoto", "huracan", ["#f4f0e4"], adorno=("#d83a3a", 8, 3))
trago("trago_cubata", "alto", ["#4a2a1a"], adorno=("#5fb83a", 9, 4), con_hielo=True)
trago("trago_mojito", "alto", ["#d8f0c8"], adorno=("#2f9a2f", 8, 3), con_hielo=True)
trago("trago_pina_colada", "huracan", ["#fff3c0"], adorno=("#f2c030", 9, 3), pajita="#e84a8a")
trago("trago_daiquiri", "copa", ["#f6b3c0"], adorno=("#d83a3a", 11, 4))
trago("trago_whisky_sour", "bajo", ["#e0a030"], espuma="#fbf3d0", adorno=("#d83a3a", 10, 6))
trago("trago_old_fashioned", "bajo", ["#b8681f"], adorno=("#f08a1c", 9, 7), con_hielo=True)
trago("trago_whisky_negro", "bajo", ["#2a160d"], con_hielo=True)
trago("trago_mula", "taza", ["#e8dca0"], adorno=("#5fb83a", 7, 5))
trago("trago_bloody_mary", "alto", ["#b3201a"], adorno=("#5fb83a", 9, 2), pajita="#6aa84a")
trago("trago_fantasma", "copa", ["#e8f0ff"], espuma="#ffffff")
trago("trago_amanecer", "alto", ["#d82a2a", "#ff8a1c", "#ffd23d"], adorno=("#f08a1c", 9, 4))
trago("trago_tormenta", "alto", ["#2a1a4a", "#6a3fc4", "#ffd23d"], adorno=("#fff0a0", 8, 3))
trago("trago_remedio", "chico", ["#8fd48f"], adorno=("#ffffff", 9, 5))

# ---------------- hierba y armado ----------------
def hierba():
    im = lienzo()
    verdes = ["#2d6a1f", "#3c8a2a", "#58b03c", "#7fd35a"]
    cogollo = [(7, 3), (8, 3), (6, 4), (7, 4), (8, 4), (9, 4), (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5),
               (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7),
               (6, 8), (7, 8), (8, 8), (9, 8), (6, 9), (7, 9), (8, 9), (9, 9), (7, 10), (8, 10), (7, 11), (8, 11)]
    for i, (x, y) in enumerate(cogollo):
        c = hx(verdes[(x * 3 + y * 5) % 4])
        im.putpixel((x, y), c)
    for x, y in [(7, 5), (9, 7), (6, 7), (8, 9), (8, 4)]:
        im.putpixel((x, y), hx("#e8832a"))
    for y in range(12, 14):
        im.putpixel((7, y), hx("#4a3a1a"))
        im.putpixel((8, y), hx("#4a3a1a"))
    im.save(os.path.join(TEX_ITEM, "hierba.png"))


def armado():
    im = lienzo()
    papel = hx("#f2ecdc")
    sombra = hx("#cfc6ae")
    for i in range(11):
        x, y = 3 + i, 12 - i
        im.putpixel((x, y), papel)
        im.putpixel((x + 1, y), papel)
        im.putpixel((x, y + 1), sombra)
        im.putpixel((x + 1, y + 1), sombra)
    # punta retorcida
    im.putpixel((2, 13), sombra)
    im.putpixel((3, 13), sombra)
    # relleno verde en el extremo ancho
    im.putpixel((12, 3), hx("#58b03c"))
    im.putpixel((13, 3), hx("#3c8a2a"))
    # trazos de hierba por la mitad
    im.putpixel((8, 7), hx("#7fd35a"))
    im.putpixel((7, 8), hx("#58b03c"))
    im.save(os.path.join(TEX_ITEM, "armado.png"))


hierba()
armado()

# ---------------- cultivo: 4 etapas ----------------
def planta(etapa):
    im = lienzo()
    tallo = hx("#2f7a22")
    hoja = [hx("#3c8a2a"), hx("#58b03c"), hx("#7fd35a")]
    alto = [4, 8, 12, 15][etapa]
    for cx in (3, 12):
        for y in range(16 - alto, 16):
            im.putpixel((cx, y), tallo)
        for k in range(etapa + 1):
            y = 15 - alto + 2 + k * 3
            if 0 <= y < 15:
                for dx in (-1, 1):
                    x = cx + dx
                    if 0 <= x < 16:
                        im.putpixel((x, y), hoja[(k + cx) % 3])
                        if etapa >= 2 and 0 <= x + dx < 16:
                            im.putpixel((x + dx, y + 1), hoja[(k + 1) % 3])
    for cx in (7, 8):
        for y in range(16 - alto, 16):
            im.putpixel((cx, y), tallo if cx == 7 else mezcla(tallo, 0.8))
        for k in range(etapa + 1):
            y = 15 - alto + 1 + k * 3
            if 0 <= y < 15:
                im.putpixel((cx - 1 if cx == 7 else cx + 1, y), hoja[(k) % 3])
                im.putpixel((cx - 2 if cx == 7 else cx + 2, y + 1), hoja[(k + 2) % 3])
    if etapa == 3:
        for x, y in [(7, 0), (8, 0), (7, 1), (8, 1), (6, 2), (9, 2)]:
            im.putpixel((x, y), hx("#7fd35a"))
        for x, y in [(7, 1), (8, 2)]:
            im.putpixel((x, y), hx("#e8832a"))
    im.save(os.path.join(TEX_BLOQ, "planta_hierba_%d.png" % etapa))


for e in range(4):
    planta(e)

# ---------------- modelos ----------------
ITEMS = [n for n in LATAS] + ["soda_negra", "soda_blanca", "botella_ron", "botella_vodka", "botella_whisky", "botella_pisco"] + [
    "trago_" + t for t in ["piscola", "pisco_sour", "chilcano", "terremoto", "cubata", "mojito", "pina_colada", "daiquiri",
                           "whisky_sour", "old_fashioned", "whisky_negro", "mula", "bloody_mary", "fantasma", "amanecer",
                           "tormenta", "remedio"]] + ["hierba", "armado"]

for n in ITEMS:
    with open(os.path.join(RAIZ, "models", "item", n + ".json"), "w") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fabisafio_mercado:item/" + n}}, f, indent=2)

for e in range(4):
    with open(os.path.join(RAIZ, "models", "block", "planta_hierba_%d.json" % e), "w") as f:
        json.dump({"parent": "minecraft:block/crop", "textures": {"crop": "fabisafio_mercado:block/planta_hierba_%d" % e}}, f, indent=2)

etapas = [0, 0, 1, 1, 2, 2, 2, 3]
with open(os.path.join(RAIZ, "blockstates", "planta_hierba.json"), "w") as f:
    json.dump({"variants": {"age=%d" % a: {"model": "fabisafio_mercado:block/planta_hierba_%d" % etapas[a]} for a in range(8)}}, f, indent=2)

# ---------------- textos ----------------
NOMBRES = {
    "lata_gol": "Lata Gol", "lata_bufalo": "Lata Búfalo", "lata_bestia": "Lata Bestia", "lata_trueno": "Lata Trueno", "lata_colmillo": "Lata Colmillo",
    "soda_negra": "Bebida Negra", "soda_blanca": "Bebida Blanca",
    "botella_ron": "Ron", "botella_vodka": "Vodka", "botella_whisky": "Whisky", "botella_pisco": "Pisco",
    "trago_piscola": "Piscola", "trago_pisco_sour": "Pisco sour", "trago_chilcano": "Chilcano", "trago_terremoto": "Terremoto",
    "trago_cubata": "Cubata", "trago_mojito": "Mojito", "trago_pina_colada": "Piña colada", "trago_daiquiri": "Daiquiri",
    "trago_whisky_sour": "Whisky sour", "trago_old_fashioned": "Old fashioned", "trago_whisky_negro": "Whisky negro",
    "trago_mula": "Mula", "trago_bloody_mary": "Bloody Mary", "trago_fantasma": "Fantasma", "trago_amanecer": "Amanecer",
    "trago_tormenta": "Tormenta", "trago_remedio": "Remedio", "hierba": "Hierba", "armado": "Armado",
}
for idioma in ("es_es", "en_us"):
    d = {"item.fabisafio_mercado." + k: v for k, v in NOMBRES.items()}
    d["block.fabisafio_mercado.planta_hierba"] = "Planta de hierba"
    with open(os.path.join(RAIZ, "lang", idioma + ".json"), "w", encoding="utf-8") as f:
        json.dump(d, f, indent=2, ensure_ascii=False)

print("listo:", len(ITEMS), "objetos")
