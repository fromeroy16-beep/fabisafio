#!/usr/bin/env python3
"""Genera la malla (cuadrilateros), la textura y el icono de la casa rodante.

Marco = el de la entidad: +z es el frente, +x es la izquierda, +y arriba, y=0 el suelo.
Uso: python3 generar.py <raiz_recursos>   (src/main/resources)
"""
import math, os, sys
from PIL import Image, ImageDraw

RAIZ = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources"
NS = "fabisafio_casa"

# ---------------------------------------------------------------- textura
CASILLAS = ["crema", "cafe", "naranja", "cristal", "negro", "cromo", "faro", "piloto",
            "goma", "buje", "gris", "pad", "puerta", "beige", "ambar", "toldo",
            "techo", "lona", "marco", "tapiz", "cuero"]
IDX = {n: i for i, n in enumerate(CASILLAS)}
TEX = 128


def pintar_textura():
    im = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))

    def casilla(nombre, f):
        i = IDX[nombre]
        x0, y0 = (i % 8) * 16, (i // 8) * 16
        for y in range(16):
            for x in range(16):
                im.putpixel((x0 + x, y0 + y), f(x, y) + (255,))

    def mezcla(a, b, t):
        return tuple(int(a[k] + (b[k] - a[k]) * t) for k in range(3))

    casilla("crema", lambda x, y: mezcla((246, 242, 232), (232, 226, 212), y / 15))
    casilla("cafe", lambda x, y: (112, 72, 44))
    casilla("naranja", lambda x, y: (214, 132, 58))
    casilla("cristal", lambda x, y: mezcla((18, 22, 28), (60, 72, 88), 1 - min(1, abs((x + y) - 14) / 6))
            if abs((x + y) - 14) < 6 else (18 + y // 3, 22 + y // 3, 28 + y // 2))
    casilla("negro", lambda x, y: (24, 24, 26))
    casilla("cromo", lambda x, y: mezcla((226, 230, 233), (120, 128, 134), abs(y - 6) / 9))
    casilla("faro", lambda x, y: (255, 246, 216))
    casilla("piloto", lambda x, y: (220, 60, 56))
    casilla("goma", lambda x, y: (28, 28, 30) if (x + y) % 5 else (36, 36, 38))
    casilla("buje", lambda x, y: (150, 154, 160))
    casilla("gris", lambda x, y: (120, 124, 130))
    casilla("pad", lambda x, y: (93, 202, 165))
    casilla("puerta", lambda x, y: mezcla((238, 233, 220), (222, 215, 200), y / 15))
    casilla("beige", lambda x, y: (204, 186, 150))
    casilla("ambar", lambda x, y: (250, 170, 40))
    casilla("toldo", lambda x, y: (196, 120, 60) if (y // 3) % 2 else (240, 232, 214))
    casilla("techo", lambda x, y: (206, 208, 206) if (x + 2 * y) % 7 else (190, 192, 190))
    casilla("lona", lambda x, y: (60, 64, 70))
    casilla("marco", lambda x, y: (70, 70, 74))
    casilla("tapiz", lambda x, y: (150, 104, 66) if (x // 2 + y // 2) % 2 else (138, 94, 58))
    casilla("cuero", lambda x, y: (84, 58, 40))
    pintar_letrero(im)
    os.makedirs(f"{RAIZ}/assets/{NS}/textures/entity", exist_ok=True)
    im.save(f"{RAIZ}/assets/{NS}/textures/entity/casa_rodante.png")


LETRERO_V = (96, 112)   # filas del atlas con el letrero "MEMO MOVIL" (128x16)
FUENTE = "/usr/share/fonts/truetype/google-fonts/Poppins-BoldItalic.ttf"


def pintar_letrero(im):
    """Letrero 'Memo Movil' en cafe con sombra naranja, dibujado grande y reducido a 128x16."""
    from PIL import ImageFont
    E = 8
    grande = Image.new("RGBA", (128 * E, 16 * E), (0, 0, 0, 0))
    d = ImageDraw.Draw(grande)
    f = ImageFont.truetype(FUENTE, 15 * E)
    texto = "Memo Móvil"
    caja = d.textbbox((0, 0), texto, font=f)
    w, h = caja[2] - caja[0], caja[3] - caja[1]
    x, y = (128 * E - w) // 2 - caja[0], (16 * E - h) // 2 - caja[1]
    d.text((x + E, y + E), texto, font=f, fill=(214, 132, 58, 255))
    d.text((x, y), texto, font=f, fill=(112, 72, 44, 255))
    chico = grande.resize((128, 16), Image.LANCZOS)
    # sin semitransparencias: el render usa recorte
    px = chico.load()
    for yy in range(16):
        for xx in range(128):
            r, g, b, a = px[xx, yy]
            px[xx, yy] = (r, g, b, 255) if a >= 110 else (0, 0, 0, 0)
    im.paste(chico, (0, LETRERO_V[0]))


def pintar_icono():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    C, O, CA, NA, G, K = (246, 242, 232, 255), (70, 66, 60, 255), (112, 72, 44, 255), (214, 132, 58, 255), (30, 36, 44, 255), (24, 24, 26, 255)
    d.rectangle((1, 4, 11, 11), fill=C)          # caja
    d.rectangle((11, 4, 14, 6), fill=C)          # sobre la cabina
    d.rectangle((11, 7, 15, 11), fill=C)         # cabina
    d.line((1, 9, 15, 9), fill=CA)
    d.line((1, 10, 15, 10), fill=NA)
    d.rectangle((3, 5, 5, 7), fill=G)
    d.rectangle((7, 5, 9, 7), fill=G)
    d.rectangle((12, 7, 14, 8), fill=G)
    d.line((1, 3, 13, 3), fill=O)
    d.line((0, 4, 0, 11), fill=O)
    for cx in (4, 12):
        d.ellipse((cx - 2, 10, cx + 1, 13), fill=K)
    os.makedirs(f"{RAIZ}/assets/{NS}/textures/item", exist_ok=True)
    im.save(f"{RAIZ}/assets/{NS}/textures/item/casa_rodante.png")


# ---------------------------------------------------------------- geometria
Q = []
GRUPOS = {}
EMIS, UNA_CARA = 1, 2


def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def cruz(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def norm(a):
    l = math.sqrt(dot(a, a)) or 1
    return (a[0] / l, a[1] / l, a[2] / l)


def quad(p, casilla, ref, grupo=0, flags=0):
    n = cruz(sub(p[2], p[0]), sub(p[3], p[1]))
    if dot(n, ref) < 0:
        p = [p[0], p[3], p[2], p[1]]
        n = cruz(sub(p[2], p[0]), sub(p[3], p[1]))
    if dot(n, n) < 1e-12:
        return
    i = IDX[casilla]
    u0, v0 = (i % 8) * 16 + 3, (i // 8) * 16 + 3
    uv = [(u0, v0), (u0 + 10, v0), (u0 + 10, v0 + 10), (u0, v0 + 10)]
    Q.append((grupo, flags, [(q[0], q[1], q[2], uv[k][0] / TEX, uv[k][1] / TEX) for k, q in enumerate(p)], norm(n)))


def quad_uv(p, uvs, ref, grupo=0, flags=0):
    """como quad, con las uv (en pixeles del atlas) dadas para cada punto."""
    n = cruz(sub(p[2], p[0]), sub(p[3], p[1]))
    if dot(n, ref) < 0:
        p = [p[0], p[3], p[2], p[1]]
        uvs = [uvs[0], uvs[3], uvs[2], uvs[1]]
        n = cruz(sub(p[2], p[0]), sub(p[3], p[1]))
    Q.append((grupo, flags, [(q[0], q[1], q[2], uvs[k][0] / TEX, uvs[k][1] / TEX) for k, q in enumerate(p)], norm(n)))


def abanico(pts, casilla, ref, grupo=0, flags=0):
    i = 1
    while i < len(pts) - 1:
        if i + 2 < len(pts):
            quad([pts[0], pts[i], pts[i + 1], pts[i + 2]], casilla, ref, grupo, flags)
        else:
            quad([pts[0], pts[i], pts[i + 1], pts[i + 1]], casilla, ref, grupo, flags)
        i += 2


def centro(pts):
    return tuple(sum(p[k] for p in pts) / len(pts) for k in range(3))


def caja(x0, y0, z0, x1, y1, z1, casilla, grupo=0, flags=0):
    x0, x1 = sorted((x0, x1)); y0, y1 = sorted((y0, y1)); z0, z1 = sorted((z0, z1))
    c = ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
    caras = [
        [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
        [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
        [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)],
        [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
        [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
        [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
    ]
    for f in caras:
        quad(f, casilla, sub(centro(f), c), grupo, flags)


def extruir(perfil, x0, x1, casilla, grupo=0, flags=0):
    """perfil convexo (z,y) extruido entre x0 y x1"""
    n = len(perfil)
    c = ((x0 + x1) / 2, sum(p[1] for p in perfil) / n, sum(p[0] for p in perfil) / n)
    for x in (x0, x1):
        abanico([(x, p[1], p[0]) for p in perfil], casilla, (x - c[0], 0, 0), grupo, flags)
    for i in range(n):
        a, b = perfil[i], perfil[(i + 1) % n]
        f = [(x0, a[1], a[0]), (x1, a[1], a[0]), (x1, b[1], b[0]), (x0, b[1], b[0])]
        quad(f, casilla, sub(centro(f), c), grupo, flags)


def lado(s, casilla, y0, y1, z0, z1, x, grosor=0.012, flags=0):
    """placa pegada al costado s (+1 izquierda, -1 derecha) a distancia |x|"""
    a, b = sorted((s * x, s * (x + grosor)))
    caja(a, y0, z0, b, y1, z1, casilla, 0, flags)


# ---------------------------------------------------------------- la casa rodante
A = 1.25          # semiancho de la caja
AC = 1.12         # semiancho de la cabina
PISO = 0.62       # base de la carroceria
TECHO = 3.4       # techo (se camina encima)
ZT = -4.8         # trasera
ZC = 1.9          # fin de la caja / inicio de la cabina
RUEDA_R = 0.5
RUEDA_D = 3.85    # eje delantero
RUEDA_T = -2.7    # eje trasero

CABINA = [(ZC, PISO), (ZC, 2.3), (3.5, 2.3), (4.15, 1.5), (4.8, 1.36), (5.0, 1.15), (5.0, PISO)]
CAPUCHINA = [(ZC + 0.01, 2.3), (ZC + 0.01, TECHO), (3.35, TECHO), (3.8, 3.05), (3.8, 2.6), (3.5, 2.3)]


CAPO = [(4.15, PISO), (4.15, 1.5), (4.8, 1.36), (5.0, 1.15), (5.0, PISO)]


def cabina_hueca():
    """La cabina por dentro es hueca: el chofer ve por el parabrisas y las ventanas laterales."""
    extruir(CAPO, -AC, AC, "crema")                                        # capo
    caja(-AC, PISO - 0.02, ZC, AC, PISO, 4.15, "lona")                    # piso de la cabina
    for s in (1, -1):
        x = s * AC
        r = (s, 0, 0)
        # costado: bajo la ventana, pilar B, sobre la ventana y pilar A (todo de dos caras)
        quad([(x, PISO, ZC), (x, PISO, 4.15), (x, 1.45, 4.15), (x, 1.45, ZC)], "crema", r)
        quad([(x, 1.45, ZC), (x, 1.45, 2.6), (x, 2.3, 2.6), (x, 2.3, ZC)], "crema", r)
        quad([(x, 2.2, 2.6), (x, 2.2, 3.45), (x, 2.3, 3.5), (x, 2.3, 2.6)], "crema", r)
        quad([(x, 2.2, 3.45), (x, 2.3, 3.5), (x, 1.5, 4.15), (x, 1.45, 4.0)], "crema", r)
        quad([(x, 1.45, 4.0), (x, 1.5, 4.15), (x, 1.45, 4.15), (x, 1.45, 4.15)], "crema", r)
        # marco del parabrisas
        a, b = sorted((s * (AC - 0.1), s * (AC - 0.005)))
        extruir([(3.5, 2.3), (4.15, 1.5), (4.08, 1.5), (3.43, 2.3)], a, b, "crema")
    caja(-AC + 0.012, 2.24, 3.4, AC - 0.012, 2.29, 3.56, "crema")                          # borde de arriba
    caja(-AC + 0.012, 1.48, 4.0, AC - 0.012, 1.56, 4.18, "crema")                         # borde de abajo
    caja(-AC + 0.05, PISO, 3.85, AC - 0.05, 1.5, 4.12, "marco")           # tablero
    caja(0.3, 1.2, 3.55, 0.8, 1.48, 3.62, "negro")                        # volante
    caja(0.5, 1.15, 3.62, 0.6, 1.25, 3.85, "negro")


# asientos (x, z) iguales a los de CasaRodanteEntity.ASIENTOS: chofer, copiloto y seis atras
ASIENTOS = [(0.55, 3.05), (-0.55, 3.05), (0.7, 1.0), (0.7, -0.5), (0.7, -3.2), (-0.7, 1.1), (-0.7, -2.6), (-0.7, -3.7)]


def asientos():
    for x, z in ASIENTOS:
        caja(x - 0.28, PISO + 0.005, z - 0.28, x + 0.28, 0.98, z + 0.24, "cuero")      # base
        caja(x - 0.32, 0.98, z - 0.32, x + 0.32, 1.1, z + 0.3, "tapiz")         # cojin
        caja(x - 0.32, 1.1, z - 0.44, x + 0.32, 1.95, z - 0.32, "tapiz")        # respaldo
        caja(x - 0.2, 1.95, z - 0.42, x + 0.2, 2.12, z - 0.34, "tapiz")         # cabecera


def carroceria():
    caja(-A, PISO, ZT, A, TECHO, ZC, "crema")                               # caja vivienda
    cabina_hueca()                                                         # cabina (hueca, con vidrios)
    extruir(CAPUCHINA, -A, A, "crema")                                     # cama sobre la cabina
    caja(-1.05, 0.42, ZT + 0.2, 1.05, PISO - 0.03, 4.9, "negro")                  # bajos
    caja(-A + 0.01, 0.5, ZT - 0.08, A - 0.01, 0.66, ZT + 0.05, "gris")                   # parachoques trasero
    caja(-AC - 0.02, 0.5, 4.95, AC + 0.02, 0.7, 5.1, "cromo")                            # parachoques delantero
    caja(-A + 0.02, TECHO + 0.01, ZT + 0.02, A - 0.02, TECHO + 0.04, 3.33, "techo")
    # arcos de rueda
    for s in (1, -1):
        for cz, xw in ((RUEDA_D, AC), (RUEDA_T, A)):
            pts = [(s * (xw + 0.03), 0.5 + 0.64 * math.sin(math.pi * k / 12), cz + 0.64 * math.cos(math.pi * k / 12))
                   for k in range(13)]
            abanico(pts, "negro", (s, 0, 0))
    # franjas retro a ambos lados (cafe, naranja, beige)
    for s in (1, -1):
        for cas, y0, y1 in (("cafe", 1.02, 1.2), ("naranja", 1.22, 1.32), ("beige", 1.34, 1.39)):
            lado(s, cas, y0, y1, ZT, ZC, A, 0.02)
            lado(s, cas, y0, y1, ZC, 4.98, AC, 0.02)
        # barrido que sube hacia atras (franjas en diagonal)
        x = s * (A + 0.025)
        for cas, off, h in (("cafe", 0.0, 0.18), ("naranja", 0.2, 0.1)):
            y0, y1 = 1.02 + off, 2.55 + off
            z0, z1 = ZT + 2.3, ZT + 0.02
            quad([(x, y0, z0), (x, y0 + h, z0), (x, y1 + h, z1), (x, y1, z1)], cas, (s, 0, 0))
        lado(s, "cafe", 3.0, 3.12, ZT, 3.2, A, 0.02)                             # filete superior
        lado(s, "naranja", 3.14, 3.19, ZT, 3.2, A, 0.02)
        lado(s, "beige", PISO, 0.78, ZT, ZC, A, 0.02)                            # faldon
    # trasera: luces, ventana, escalera
    for s in (1, -1):
        a, b = sorted((s * (A - 0.32), s * (A - 0.1)))
        caja(a, 0.85, ZT - 0.03, b, 1.55, ZT, "piloto", 0, EMIS)
        caja(a, 1.58, ZT - 0.03, b, 1.75, ZT, "ambar", 0, EMIS)
    caja(-0.75, 2.0, ZT - 0.02, 0.2, 2.75, ZT, "cristal")
    caja(-0.35, 0.72, ZT - 0.02, 0.35, 0.92, ZT, "marco")                  # placa
    for x in (0.55, 0.95):
        caja(x - 0.03, 0.75, ZT - 0.18, x + 0.03, TECHO + 0.45, ZT - 0.12, "cromo")
    for i in range(9):
        y = 0.95 + i * 0.32
        caja(0.55, y, ZT - 0.17, 0.95, y + 0.04, ZT - 0.13, "cromo")
    for x in (0.55, 0.95):
        caja(x - 0.022, 0.9, ZT - 0.12, x + 0.022, 0.96, ZT, "cromo")


def ventanas():
    def ventana(s, z0, z1, y0=1.78, y1=2.55):
        lado(s, "marco", y0 - 0.05, y1 + 0.05, z0 - 0.05, z1 + 0.05, A, 0.04)
        lado(s, "cristal", y0, y1, z0, z1, A, 0.05)
    ventana(1, -3.9, -2.6)
    ventana(1, -1.4, 0.4)
    ventana(-1, -3.9, -2.6)
    ventana(-1, 0.6, 1.5)
    # puerta (lado derecho = -x)
    s = -1
    lado(s, "marco", 0.72, 2.85, -1.55, -0.45, A, 0.04)
    lado(s, "puerta", 0.76, 2.81, -1.51, -0.49, A, 0.05)
    lado(s, "cristal", 2.05, 2.6, -1.35, -0.65, A, 0.06)
    lado(s, "cromo", 1.6, 1.66, -0.68, -0.56, A, 0.09)
    caja(-A - 0.32, 0.45, -1.5, -A, 0.52, -0.5, "cromo")                  # escalon
    # cabina: parabrisas, ventanas laterales, ventana de la capuchina
    quad([(-AC + 0.08, 1.56, 4.13), (AC - 0.08, 1.56, 4.13), (AC - 0.08, 2.25, 3.53), (-AC + 0.08, 2.25, 3.53)],
         "cristal", (0, 0.6, 0.8), 0, UNA_CARA)
    for s in (1, -1):
        x = s * (AC + 0.006)
        quad([(x, 1.45, 2.6), (x, 2.2, 2.6), (x, 2.2, 3.45), (x, 1.45, 4.0)], "cristal", (s, 0, 0), 0, UNA_CARA)
        lado(s, "cromo", 1.4, 1.44, 2.6, 2.75, AC, 0.04)                   # manilla
        a, b = sorted((s * AC, s * (AC + 0.25)))
        caja(a, 1.75, 3.6, b, 2.05, 3.68, "negro")                         # espejo
        caja(s * (AC + 0.2), 1.6, 3.58, s * (AC + 0.26), 2.1, 3.7, "negro")
    quad([(-0.8, 2.65, 3.78), (0.8, 2.65, 3.78), (0.8, 2.98, 3.78), (-0.8, 2.98, 3.78)], "cristal", (0, 0, 1))
    # frente
    caja(-0.55, 0.78, 5.0, 0.55, 1.08, 5.03, "cromo")                      # parrilla
    caja(-0.5, 0.82, 5.02, 0.5, 1.04, 5.04, "negro")
    for s in (1, -1):
        a, b = sorted((s * 0.62, s * 1.02))
        caja(a, 0.82, 5.0, b, 1.04, 5.04, "faro", 0, EMIS)
        a, b = sorted((s * 1.0, s * 1.1))
        caja(a, 0.84, 4.9, b, 0.98, 5.02, "ambar", 0, EMIS)
        # luces de galibo
        for z in (-4.5, -1.8, 1.6):
            lado(s, "ambar", 2.92, 2.98, z, z + 0.12, A, 0.03, EMIS)


def techo():
    """terraza: baranda alrededor (postes bajo un pasamanos un poco mas grueso), aire acondicionado y escotilla"""
    y = TECHO + 0.04
    h = 0.5
    for s in (1, -1):
        x = s * (A - 0.06)
        for z in (ZT + 0.1, -3.0, -1.2, 0.6, 2.4, 3.2):
            caja(x - 0.025, y, z - 0.025, x + 0.025, y + h - 0.05, z + 0.025, "cromo")
        caja(x - 0.035, y + h - 0.05, ZT + 0.065, x + 0.035, y + h, 3.235, "cromo")
        caja(x - 0.015, y + 0.22, ZT + 0.07, x + 0.015, y + 0.26, 3.2, "cromo")
    z = 3.2
    caja(-A + 0.096, y + h - 0.045, z - 0.03, A - 0.096, y + h - 0.005, z + 0.03, "cromo")
    caja(-A + 0.09, y + 0.225, z - 0.015, A - 0.09, y + 0.255, z + 0.015, "cromo")
    # atras: baranda con hueco para la escalera
    z = ZT + 0.1
    caja(-A + 0.096, y + h - 0.045, z - 0.03, 0.45, y + h - 0.005, z + 0.03, "cromo")
    caja(-A + 0.09, y + 0.225, z - 0.015, 0.42, y + 0.255, z + 0.015, "cromo")
    caja(0.425, y, z - 0.025, 0.475, y + h - 0.045, z + 0.025, "cromo")
    caja(-0.5, y, -0.9, 0.5, y + 0.32, 0.1, "crema")                      # aire acondicionado
    caja(-0.45, y + 0.32, -0.85, 0.45, y + 0.34, 0.05, "gris")
    caja(-0.35, y, -3.4, 0.35, y + 0.12, -2.7, "marco")                   # escotilla
    caja(-0.3, y + 0.12, -3.35, 0.3, y + 0.14, -2.75, "cristal")


def letrero():
    """'Memo Movil' pintado a ambos costados, sobre las ventanas de atras."""
    y0, y1 = 2.61, 2.87
    largo = (y1 - y0) * 8
    z0, z1 = -4.3, -4.3 + largo
    v0, v1 = LETRERO_V
    for s in (1, -1):
        x = s * (A + 0.025)
        # desde fuera se lee de adelante hacia atras en el lado izquierdo y al reves en el derecho
        za, zb = (z1, z0) if s > 0 else (z0, z1)
        quad_uv([(x, y1, za), (x, y1, zb), (x, y0, zb), (x, y0, za)],
                [(0, v0), (128, v0), (128, v1), (0, v1)], (s, 0, 0))


def toldo():
    s = -1
    caja(s * (A + 0.03), 2.9, -4.3, s * (A + 0.2), 3.1, 1.4, "toldo")
    caja(s * (A + 0.035), 2.88, -4.35, s * (A + 0.18), 2.92, -4.25, "gris")
    caja(s * (A + 0.035), 2.88, 1.35, s * (A + 0.18), 2.92, 1.45, "gris")


def ruedas():
    N = 20
    hw = 0.17
    ejes = [(1, RUEDA_D, AC - 0.12), (-1, RUEDA_D, AC - 0.12), (1, RUEDA_T, A - 0.12), (-1, RUEDA_T, A - 0.12)]
    for gid, (s, z, xc) in enumerate(ejes, start=1):
        GRUPOS[gid] = (s * xc, RUEDA_R, z)
        ang = lambda k: 2 * math.pi * k / N
        pt = lambda x, r, k: (x, r * math.cos(ang(k)), r * math.sin(ang(k)))
        xo, xi = s * hw, -s * hw
        for k in range(N):
            m = ang(k + 0.5)
            quad([pt(xi, RUEDA_R, k), pt(xo, RUEDA_R, k), pt(xo, RUEDA_R, k + 1), pt(xi, RUEDA_R, k + 1)],
                 "goma", (0, math.cos(m), math.sin(m)), gid)
            quad([pt(xo, 0.32, k), pt(xo, RUEDA_R, k), pt(xo, RUEDA_R, k + 1), pt(xo, 0.32, k + 1)],
                 "goma", (s, 0, 0), gid)
        abanico([pt(xo + s * 0.004, 0.32, k) for k in range(N)], "buje", (s, 0, 0), gid)
        for k in range(6):
            a0 = 2 * math.pi * k / 6
            p = []
            for rr, off in ((0.06, -0.035), (0.29, -0.035), (0.29, 0.035), (0.06, 0.035)):
                p.append((xo + s * 0.008, rr * math.cos(a0) - off * math.sin(a0), rr * math.sin(a0) + off * math.cos(a0)))
            quad(p, "gris", (s, 0, 0), gid)
        abanico([pt(xo + s * 0.012, 0.09, k) for k in range(0, N, 2)], "negro", (s, 0, 0), gid)
        abanico([pt(xi, RUEDA_R, k) for k in range(N)], "goma", (-s, 0, 0), gid)


def pads():
    for s in (1, -1):
        for z in (3.0, -1.0, -3.8):
            a, b = sorted((s * 0.5, s * 1.05))
            caja(a, 0.34, z - 0.3, b, 0.405, z + 0.3, "pad", 5, EMIS)


def quitar_caras_tapadas():
    """Quita las caras interiores de calcomanias y piezas pegadas: coplanares con una cara mas grande que mira
    al lado contrario (son las que parpadean, sobre todo vistas desde dentro)."""
    from collections import defaultdict
    def area(v):
        a = cruz(sub(v[2], v[0]), sub(v[3], v[1]))
        return math.sqrt(dot(a, a)) / 2
    planos = defaultdict(list)
    for i, (g, fl, v, n) in enumerate(Q):
        ax = max(range(3), key=lambda k: abs(n[k]))
        if abs(abs(n[ax]) - 1) < 1e-3:
            planos[(g, ax, round(v[0][ax], 3))].append(i)
    quitar = set()
    for (g, ax, _), ids in planos.items():
        o = [k for k in range(3) if k != ax]
        caja2 = {i: [(min(p[k] for p in Q[i][2]), max(p[k] for p in Q[i][2])) for k in o] for i in ids}
        for a in ids:
            for b in ids:
                if a >= b:
                    continue
                if Q[a][3][ax] * Q[b][3][ax] > 0:
                    continue
                ra, rb = caja2[a], caja2[b]
                if all(min(ra[k][1], rb[k][1]) - max(ra[k][0], rb[k][0]) > 1e-3 for k in range(2)):
                    quitar.add(a if area([p[:3] for p in Q[a][2]]) < area([p[:3] for p in Q[b][2]]) else b)
    Q[:] = [q for i, q in enumerate(Q) if i not in quitar]
    return len(quitar)


def main():
    pintar_textura()
    pintar_icono()
    carroceria()
    asientos()
    ventanas()
    techo()
    letrero()
    toldo()
    ruedas()
    pads()
    print("caras tapadas quitadas:", quitar_caras_tapadas())
    os.makedirs(f"{RAIZ}/assets/{NS}/mesh", exist_ok=True)
    with open(f"{RAIZ}/assets/{NS}/mesh/casa_rodante.txt", "w") as f:
        for g, c in sorted(GRUPOS.items()):
            f.write(f"G {g} {c[0]:.4f} {c[1]:.4f} {c[2]:.4f}\n")
        for g, fl, v, n in Q:
            vals = [f"{n[0]:.4f}", f"{n[1]:.4f}", f"{n[2]:.4f}"]
            for p in v:
                vals += [f"{p[0]:.4f}", f"{p[1]:.4f}", f"{p[2]:.4f}", f"{p[3]:.5f}", f"{p[4]:.5f}"]
            f.write(f"Q {g} {fl} " + " ".join(vals) + "\n")
    xs = [p[0] for _, _, v, _ in Q for p in v]
    ys = [p[1] for _, _, v, _ in Q for p in v]
    zs = [p[2] for _, _, v, _ in Q for p in v]
    print(len(Q), "cuadrilateros; x", min(xs), max(xs), "y", min(ys), max(ys), "z", min(zs), max(zs))


main()
