#!/usr/bin/env python3
"""Genera la malla (cuadrilateros), la textura y el icono de la limusina.

Marco de coordenadas = el de la entidad en Minecraft: +z es el frente, +x es la
izquierda del coche, +y arriba, y=0 es el suelo (parte baja de las ruedas).
Uso: python3 generar.py <raiz_recursos>   (src/main/resources)
"""
import math, os, sys
from PIL import Image, ImageDraw

RAIZ = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources"
NS = "fabisafio_limusina"

# ---------------------------------------------------------------- textura
# Casillas de 16x16 en una imagen de 128x128; cada cuadrilatero usa el interior de una casilla.
CASILLAS = ["blanco", "negro", "cristal", "cromo", "faro", "piloto", "cuero", "pad",
            "goma", "buje", "alfombra", "tablero", "gris"]
IDX = {n: i for i, n in enumerate(CASILLAS)}
TEX = 128


def pintar_textura():
    im = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    def casilla(nombre, f):
        i = IDX[nombre]
        x0, y0 = (i % 8) * 16, (i // 8) * 16
        for y in range(16):
            for x in range(16):
                im.putpixel((x0 + x, y0 + y), f(x, y) + (255,))

    def mezcla(a, b, t):
        return tuple(int(a[k] + (b[k] - a[k]) * t) for k in range(3))

    casilla("blanco", lambda x, y: mezcla((250, 250, 248), (232, 233, 232), y / 15))
    casilla("negro", lambda x, y: (20, 20, 22))
    # cristal opaco oscuro con un reflejo en diagonal
    casilla("cristal", lambda x, y: mezcla((18, 22, 28), (56, 66, 80), 1 - min(1, abs((x + y) - 14) / 6))
            if abs((x + y) - 14) < 6 else (18 + y // 3, 22 + y // 3, 28 + y // 2))
    casilla("cromo", lambda x, y: mezcla((226, 230, 233), (120, 128, 134), abs(y - 6) / 9))
    casilla("faro", lambda x, y: (255, 246, 216))
    casilla("piloto", lambda x, y: (226, 75, 74))
    casilla("cuero", lambda x, y: mezcla((196, 124, 30), (160, 98, 20), y / 15))
    casilla("pad", lambda x, y: (93, 202, 165))
    casilla("goma", lambda x, y: (28, 28, 30) if (x + y) % 5 else (36, 36, 38))
    casilla("buje", lambda x, y: (58, 60, 64))
    casilla("alfombra", lambda x, y: (62, 62, 68))
    casilla("tablero", lambda x, y: (44, 44, 50))
    casilla("gris", lambda x, y: (96, 100, 106))
    os.makedirs(f"{RAIZ}/assets/{NS}/textures/entity", exist_ok=True)
    im.save(f"{RAIZ}/assets/{NS}/textures/entity/limusina.png")


def pintar_icono():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    P = im.putpixel
    O = (60, 64, 70, 255)
    B = (246, 246, 244, 255)
    S = (214, 216, 218, 255)
    G = (30, 34, 40, 255)
    for x in range(1, 15):
        for y in (8, 9, 10):
            P((x, y), B if y < 10 else S)
    for x in range(2, 14):
        P((x, 7), B)
    for x in range(4, 12):
        P((x, 6), B)
    for x in range(5, 11):
        P((x, 7), G)
    for x in range(1, 15):
        P((x, 11), O)
    P((0, 9), O); P((15, 9), O)
    for x in (3, 4, 11, 12):
        for y in (11, 12):
            P((x, y), (24, 24, 26, 255))
    P((14, 9), (255, 246, 216, 255)); P((1, 9), (226, 75, 74, 255))
    for x in range(4, 12):
        P((x, 5), O)
    P((3, 6), O); P((12, 6), O)
    os.makedirs(f"{RAIZ}/assets/{NS}/textures/item", exist_ok=True)
    im.save(f"{RAIZ}/assets/{NS}/textures/item/limusina.png")


# ---------------------------------------------------------------- geometria
Q = []        # (grupo, flags, [(x,y,z,u,v)*4], (nx,ny,nz))
GRUPOS = {}   # id -> centro
EMIS, UNA_CARA = 1, 2


def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def cruz(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def norm(a):
    l = math.sqrt(dot(a, a)) or 1
    return (a[0] / l, a[1] / l, a[2] / l)


def quad(p, casilla, ref, grupo=0, flags=0):
    """p: 4 puntos; ref: direccion hacia afuera (la cara visible)."""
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


def abanico(pts, casilla, ref, grupo=0, flags=0):
    """poligono convexo -> cuadrilateros"""
    i = 1
    while i < len(pts) - 1:
        if i + 2 < len(pts):
            quad([pts[0], pts[i], pts[i + 1], pts[i + 2]], casilla, ref, grupo, flags)
        else:
            quad([pts[0], pts[i], pts[i + 1], pts[i + 1]], casilla, ref, grupo, flags)
        i += 2


def centro(pts):
    return tuple(sum(p[k] for p in pts) / len(pts) for k in range(3))


def solido_caras(caras, casilla, c, grupo=0, flags=0):
    for f in caras:
        ct = centro(f)
        quad(f, casilla, sub(ct, c), grupo, flags)


def caja(x0, y0, z0, x1, y1, z1, casilla, grupo=0, flags=0):
    c = ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
    P = lambda x, y, z: (x, y, z)
    caras = [
        [P(x0, y0, z0), P(x1, y0, z0), P(x1, y1, z0), P(x0, y1, z0)],
        [P(x0, y0, z1), P(x1, y0, z1), P(x1, y1, z1), P(x0, y1, z1)],
        [P(x0, y0, z0), P(x0, y0, z1), P(x0, y1, z1), P(x0, y1, z0)],
        [P(x1, y0, z0), P(x1, y0, z1), P(x1, y1, z1), P(x1, y1, z0)],
        [P(x0, y0, z0), P(x1, y0, z0), P(x1, y0, z1), P(x0, y0, z1)],
        [P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)],
    ]
    solido_caras(caras, casilla, c, grupo, flags)


def recortar_z(poly, zmin, zmax):
    """recorta un poligono convexo (z,y) a zmin<=z<=zmax"""
    def lado(pol, f, inter):
        out = []
        for i in range(len(pol)):
            a, b = pol[i], pol[(i + 1) % len(pol)]
            fa, fb = f(a), f(b)
            if fa:
                out.append(a)
            if fa != fb:
                out.append(inter(a, b))
        return out
    def cortar(z0, mantener_mayor):
        def f(p): return p[0] >= z0 if mantener_mayor else p[0] <= z0
        def inter(a, b):
            t = (z0 - a[0]) / (b[0] - a[0])
            return (z0, a[1] + (b[1] - a[1]) * t)
        return f, inter
    f1, i1 = cortar(zmin, True)
    f2, i2 = cortar(zmax, False)
    return lado(lado(poly, f1, i1), f2, i2)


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


# ---------------------------------------------------------------- el coche
PERFIL = [(-4.6, 0.5), (-4.6, 1.2), (-4.4, 1.33), (-4.0, 1.4), (3.0, 1.42), (3.6, 1.36),
          (4.1, 1.22), (4.5, 1.05), (4.6, 0.9), (4.6, 0.5)]
A = 1.05            # semiancho de la carroceria
RUEDA_Z = 2.9
RUEDA_R = 0.5


def carroceria():
    extruir(recortar_z(PERFIL, 3.1, 4.6), -A, A, "blanco")                 # capo
    extruir(recortar_z(PERFIL, -4.6, -3.5), -A, A, "blanco")               # maletero
    puerta = recortar_z(PERFIL, -3.5, 3.1)
    extruir(puerta, 0.9, A, "blanco")                                      # puertas
    extruir(puerta, -A, -0.9, "blanco")
    caja(-0.9, 0.5, -3.5, 0.9, 0.58, 3.1, "alfombra")                      # piso
    caja(-1.0, 0.42, -4.5, 1.0, 0.5, 4.5, "negro")                         # bajos
    # arcos de rueda (semidiscos negros pegados al costado)
    for s in (1, -1):
        for cz in (RUEDA_Z, -RUEDA_Z):
            pts = [(s * 1.058, 0.5 + 0.62 * math.sin(math.pi * k / 12), cz + 0.62 * math.cos(math.pi * k / 12))
                   for k in range(13)]
            abanico(pts, "negro", (s, 0, 0))
    # costuras de puertas, manijas y franja cromada
    for s in (1, -1):
        for z in (1.7, 0.4, -0.9, -2.1):
            caja(s * 1.05 if s > 0 else -1.056, 0.55, z - 0.01, s * 1.056 if s > 0 else -1.05, 1.38, z + 0.01, "negro")
        for z in (1.3, -0.2, -1.5):
            a, b = (1.05, 1.07) if s > 0 else (-1.07, -1.05)
            caja(a, 1.22, z, b, 1.26, z + 0.22, "cromo")
        a, b = (1.05, 1.062) if s > 0 else (-1.062, -1.05)
        caja(a, 0.99, -4.45, b, 1.01, 4.45, "cromo")
        a, b = (1.05, 1.25) if s > 0 else (-1.25, -1.05)
        caja(a, 1.5, 2.55, b, 1.62, 2.8, "blanco")                         # espejo
    # frente
    for s in (1, -1):
        a, b = sorted((s * 0.5, s * 0.92))
        caja(a, 0.62, 4.58, b, 0.82, 4.64, "faro", 0, EMIS)
        a, b = sorted((s * 0.45, s * 0.95))
        caja(a, 0.85, -4.64, b, 1.02, -4.58, "piloto", 0, EMIS)
    caja(-0.38, 0.63, 4.6, 0.38, 0.85, 4.63, "negro")
    caja(-0.41, 0.85, 4.6, 0.41, 0.88, 4.64, "cromo")
    caja(-0.41, 0.6, 4.6, 0.41, 0.63, 4.64, "cromo")
    caja(-0.41, 0.63, 4.6, -0.38, 0.85, 4.64, "cromo")
    caja(0.38, 0.63, 4.6, 0.41, 0.85, 4.64, "cromo")
    caja(-1.0, 0.5, 4.55, 1.0, 0.6, 4.7, "cromo")                          # paragolpes
    caja(-1.0, 0.5, -4.7, 1.0, 0.6, -4.55, "cromo")
    caja(-0.04, 1.22, 4.05, 0.04, 1.32, 4.15, "cromo")                     # adorno del capo


def cabina():
    # techo y rieles
    caja(-1.0, 2.06, -3.0, 1.0, 2.13, 2.6, "blanco")
    for s in (1, -1):
        a, b = sorted((s * 0.93, s * 1.02))
        caja(a, 1.99, -3.0, b, 2.07, 2.6, "blanco")
        # pilares verticales
        for z in (1.5, -0.2, -1.9):
            caja(a, 1.4, z - 0.08, b, 2.0, z + 0.08, "blanco")
        # pilares A y C (inclinados)
        for pol in ([(2.6, 2.06), (3.1, 1.4), (2.98, 1.4), (2.48, 2.06)],
                    [(-3.0, 2.06), (-3.5, 1.4), (-3.38, 1.4), (-2.88, 2.06)]):
            extruir(pol, a, b, "blanco")
        # cristales laterales opacos, una sola cara (desde dentro se ve el exterior)
        x = s * 0.96
        vidrio = [(x, 1.42, -3.36), (x, 2.0, -2.9), (x, 2.0, 2.5), (x, 1.42, 2.96)]
        quad(vidrio, "cristal", (s, 0, 0), 0, UNA_CARA)
    # parabrisas y luneta
    quad([(-0.92, 1.43, 3.07), (0.92, 1.43, 3.07), (0.92, 2.05, 2.6), (-0.92, 2.05, 2.6)], "cristal", (0, 0.47, 0.62), 0, UNA_CARA)
    quad([(-0.92, 1.43, -3.47), (0.92, 1.43, -3.47), (0.92, 2.05, -3.0), (-0.92, 2.05, -3.0)], "cristal", (0, 0.47, -0.62), 0, UNA_CARA)
    # tablero y volante
    caja(-0.88, 0.95, 2.85, 0.88, 1.25, 3.08, "tablero")
    caja(0.32, 1.05, 2.6, 0.68, 1.12, 2.67, "negro")
    caja(0.48, 0.9, 2.64, 0.52, 1.05, 2.68, "negro")
    # asientos delanteros
    for c in (0.5, -0.5):
        caja(c - 0.28, 0.58, 1.62, c + 0.28, 0.82, 2.2, "cuero")
        caja(c - 0.28, 0.82, 1.52, c + 0.28, 1.5, 1.64, "cuero")
    # bancas laterales enfrentadas
    for s in (1, -1):
        a, b = sorted((s * 0.42, s * 0.88))
        caja(a, 0.58, -2.55, b, 0.82, 0.55, "cuero")
        a, b = sorted((s * 0.8, s * 0.9))
        caja(a, 0.82, -2.55, b, 1.45, 0.55, "cuero")


def ruedas():
    N = 20
    hw = 0.16
    for gid, (s, z) in enumerate([(1, RUEDA_Z), (-1, RUEDA_Z), (1, -RUEDA_Z), (-1, -RUEDA_Z)], start=1):
        GRUPOS[gid] = (s * 0.96, RUEDA_R, z)
        ang = lambda k: 2 * math.pi * k / N
        pt = lambda x, r, k: (x, r * math.cos(ang(k)), r * math.sin(ang(k)))
        xo, xi = s * hw, -s * hw
        for k in range(N):
            m = ang(k + 0.5)
            quad([pt(xi, RUEDA_R, k), pt(xo, RUEDA_R, k), pt(xo, RUEDA_R, k + 1), pt(xi, RUEDA_R, k + 1)],
                 "goma", (0, math.cos(m), math.sin(m)), gid)
            quad([pt(xo, 0.33, k), pt(xo, RUEDA_R, k), pt(xo, RUEDA_R, k + 1), pt(xo, 0.33, k + 1)],
                 "goma", (s, 0, 0), gid)
        abanico([pt(xo + s * 0.004, 0.33, k) for k in range(N)], "cromo", (s, 0, 0), gid)
        for k in range(5):  # rayos
            a0 = 2 * math.pi * k / 5
            for w in (0.045,):
                p = []
                for rr, off in ((0.04, -w), (0.31, -w), (0.31, w), (0.04, w)):
                    p.append((xo + s * 0.008, rr * math.cos(a0) - off * math.sin(a0), rr * math.sin(a0) + off * math.cos(a0)))
                quad(p, "buje", (s, 0, 0), gid)
        abanico([pt(xo + s * 0.012, 0.08, k) for k in range(8, 8 + N, 2)], "negro", (s, 0, 0), gid)
        abanico([pt(xi, RUEDA_R, k) for k in range(N)], "goma", (-s, 0, 0), gid)


def pads():
    for s in (1, -1):
        for z in (3.4, -3.4):
            a, b = sorted((s * 0.55, s * 1.05))
            caja(a, 0.34, z - 0.3, b, 0.41, z + 0.3, "pad", 5, EMIS)


def main():
    pintar_textura()
    pintar_icono()
    carroceria()
    cabina()
    ruedas()
    pads()
    os.makedirs(f"{RAIZ}/assets/{NS}/mesh", exist_ok=True)
    with open(f"{RAIZ}/assets/{NS}/mesh/limusina.txt", "w") as f:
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
