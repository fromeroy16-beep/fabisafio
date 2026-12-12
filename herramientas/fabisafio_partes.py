#!/usr/bin/env python3
"""Parte el jar completo de Fabisafío (monolítico, compilado por CI) en tres:
  servidor: toda la lógica, sin nada visual (solo textos)
  vista:    jar de CI (registros mínimos) + dibujo/sonido/cinemáticas originales
  panel:    pantallas de operador + catálogos (solo para quien administra)
Uso: fabisafio_partes.py <jar completo> <jar vista de CI> <carpeta salida> <versión>"""
import json, os, re, sys, zipfile

ORIG, CI, SAL, VER = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
# jar con las copias VACÍAS de Catalogo/MobsNuevos/TextosAviso/Momentos para el panel (CI de fabisafio-panel-datos) y versión mínima de la vista
DATOS = sys.argv[5] if len(sys.argv) > 5 else None
VISTA_MIN = sys.argv[6] if len(sys.argv) > 6 else VER
MIXINS_CLIENTE = ["PlayerListEntryMixin", "BackgroundRendererMixin", "InGameHudMixin", "BossBarHudMixin", "WorldRendererMixin", "ArmorFeatureRendererMixin", "PoolCameraMixin", "PoolEntityMixin", "PoolMouseMixin", "PoolClientMixin", "PoolGameRendererMixin", "TridentEntityRendererMixin"]

# clases del panel (original tal cual): pantallas, datos, catálogos y paquetes de operador
PANEL = [
    r"fabisafio/cliente/ui/(Formulario|PantallaAjustes|PantallaVida|Selector|FabisafioPanel|PantallaEditor|PantallaTragamonedas|PantallaApuestas|PantallaPremioEd|PantallaObjeto|PantallaEncant|PantallaAldeanoPanel|PantallaReglas|PantallaClips)(\$.*)?\.class",
    r"fabisafio/economia/casino/ConfigTragamonedas(\$.*)?\.class",
    r"fabisafio/economia/mesa/ConfigApuestas(\$.*)?\.class",
    r"fabisafio/aldeano/ConfigAldeano(\$.*)?\.class",
    r"fabisafio/cliente/ClienteDatos(\$.*)?\.class",
    # Catalogo, MobsNuevos, TextosAviso y Momentos NO van: el panel lleva copias vacías (DATOS) y el servidor manda el contenido
    r"fabisafio/red/(PanelRed|PanelS2C|PanelC2S|LanzarC2S|VidaC2S|CatalogoS2C|CasinoPedirC2S|CasinoGuardarC2S|CasinoDatosS2C|ApuestasPedirC2S|ApuestasGuardarC2S|ApuestasDatosS2C|AldeanoPedirC2S|AldeanoGuardarC2S|AldeanoDatosS2C|ReglasPedirC2S|ReglasEditarC2S|ReglasDatosS2C|ClipsPedirC2S|ClipsDatosS2C|PanelHolaC2S)(\$.*)?\.class",
    r"fabisafio/reglas/ReglasDatos(\$.*)?\.class",
]
PANEL_RE = [re.compile("^" + p + "$") for p in PANEL]
CLIENTE_MIX = {f"fabisafio/mixin/{m}.class" for m in MIXINS_CLIENTE}


def es_panel(n):
    return any(r.match(n) for r in PANEL_RE)


zo = zipfile.ZipFile(ORIG)
zc = zipfile.ZipFile(CI)
os.makedirs(SAL, exist_ok=True)
mod_orig = json.loads(zo.read("fabric.mod.json"))
refmap = json.loads(zo.read("fabisafio-refmap.json"))


def refmap_de(clases):
    r = dict(refmap)
    r["mappings"] = {k: v for k, v in refmap["mappings"].items() if k.split("/")[-1] in clases}
    if "data" in r:
        r["data"] = {k: {kk: vv for kk, vv in v.items() if kk.split("/")[-1] in clases} for k, v in refmap["data"].items()}
    return r


def escribir(dest, entradas):
    with zipfile.ZipFile(dest + ".tmp", "w", zipfile.ZIP_DEFLATED, compresslevel=9) as out:
        vistos = set()
        for n, datos, info in entradas:
            assert n not in vistos, "repetido: " + n
            vistos.add(n)
            out.writestr(n, datos)
    os.replace(dest + ".tmp", dest)


# ---------------- servidor ----------------
mixins = json.loads(zo.read("fabisafio.mixins.json"))
servidor_mix = dict(mixins)
servidor_mix.pop("client", None)
servidor_mix["refmap"] = "fabisafio-refmap.json"
mod_s = dict(mod_orig)
mod_s["version"] = VER
mod_s["name"] = "Fabisafío (servidor)"
mod_s["description"] = "Lógica de Fabisafío: ruleta, misiones, momentos, cambios. Solo servidor."
mod_s["environment"] = "server"
mod_s["entrypoints"] = {"main": mod_orig["entrypoints"]["main"]}
nombres_mix_servidor = {m for m in mixins["mixins"]}
ent = []
quitados = 0
for info in zo.infolist():
    n = info.filename
    if n in ("fabric.mod.json", "fabisafio.mixins.json", "fabisafio-refmap.json") or n.endswith("/"):
        continue
    if n.startswith("fabisafio/cliente/") or n in CLIENTE_MIX:
        quitados += 1; continue
    if n.startswith("assets/") and "/lang/" not in n:
        quitados += 1; continue
    ent.append((n, zo.read(n), info))
ent.append(("fabric.mod.json", json.dumps(mod_s, ensure_ascii=False, indent=2), None))
ent.append(("fabisafio.mixins.json", json.dumps(servidor_mix, ensure_ascii=False, indent=2), None))
ent.append(("fabisafio-refmap.json", json.dumps(refmap_de(nombres_mix_servidor), ensure_ascii=False), None))
escribir(os.path.join(SAL, f"fabisafio-servidor-{VER}.jar"), ent)
print("servidor: quitados", quitados, "entradas", len(ent))

# ---------------- vista ----------------
ent = []
nombres_ci = set()
refmap_ci = None  # refmap que genera el CI para los mixins propios de la vista (p. ej. puertas)
for info in zc.infolist():
    n = info.filename
    if n.endswith("/"):
        continue
    if n.endswith("-refmap.json"):
        refmap_ci = json.loads(zc.read(n)); continue
    nombres_ci.add(n)
    datos_ci = zc.read(n)
    if n == "fabric.mod.json":
        # la versión de la vista es la del split, no la del jar de CI (si no, el panel no encuentra la vista que pide)
        mv = json.loads(datos_ci)
        mv["version"] = VER
        datos_ci = json.dumps(mv, ensure_ascii=False, indent=2)
    ent.append((n, datos_ci, info))
agreg = 0
for info in zo.infolist():
    n = info.filename
    if n.endswith("/"):
        continue
    if n.startswith("fabisafio/cliente/") and n.endswith(".class") and not es_panel(n):
        assert n not in nombres_ci, n
        ent.append((n, zo.read(n), info)); agreg += 1
    elif n in CLIENTE_MIX:
        assert n not in nombres_ci, n
        ent.append((n, zo.read(n), info)); agreg += 1
    elif n.startswith("assets/"):
        assert n not in nombres_ci, n
        ent.append((n, zo.read(n), info)); agreg += 1
ref_v = refmap_de(set(MIXINS_CLIENTE))
if refmap_ci:
    ref_v["mappings"].update(refmap_ci.get("mappings", {}))
    for ent_env, dic in refmap_ci.get("data", {}).items():
        ref_v.setdefault("data", {}).setdefault(ent_env, {}).update(dic)
ent.append(("fabisafio_vista-refmap.json", json.dumps(ref_v, ensure_ascii=False), None))
escribir(os.path.join(SAL, f"fabisafio-vista-{VER}.jar"), ent)
print("vista: agregados", agreg, "entradas", len(ent))

# ---------------- panel ----------------
mod_p = {
    "schemaVersion": 1,
    "id": "fabisafio_panel",
    "version": VER,
    "name": "Fabisafío (panel de operador)",
    "description": "Panel de operador de Fabisafío. Solo cliente; necesita la vista. Todo el contenido lo manda el servidor.",
    "authors": ["R0m3roUndPanzer"],
    "license": "CC-BY-NC-SA-4.0",
    "environment": "client",
    "entrypoints": {"main": ["fabisafio.cliente.ui.FabisafioPanel"], "client": ["fabisafio.cliente.ui.FabisafioPanel"]},
    "depends": {"fabricloader": ">=0.16.0", "minecraft": "1.21.1", "java": ">=21", "fabric-api": "*", "fabisafio_vista": ">=" + VISTA_MIN},
}
ent = []
for info in zo.infolist():
    n = info.filename
    if es_panel(n):
        ent.append((n, zo.read(n), info))
if DATOS:
    zd = zipfile.ZipFile(DATOS)
    vistos_p = {e[0] for e in ent}
    for info in zd.infolist():
        n = info.filename
        if n.endswith(".class"):
            assert n not in vistos_p, "repetido en el panel: " + n
            ent.append((n, zd.read(n), info))
for n in ("CREDITS.txt", "LICENSE.txt"):
    if n in zo.namelist():
        ent.append((n, zo.read(n), None))
ent.append(("fabric.mod.json", json.dumps(mod_p, ensure_ascii=False, indent=2), None))
escribir(os.path.join(SAL, f"fabisafio-panel-{VER}.jar"), ent)
print("panel: clases", sum(1 for e in ent if e[0].endswith(".class")))
