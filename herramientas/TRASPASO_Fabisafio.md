# Traspaso del proyecto Fabisafío (10-dic-2026)

Documento para que otro chat de Claude retome el trabajo sin perder el hilo. Responder SIEMPRE en español. Leer además la memoria del usuario (áreas `mod-minecraft-desafio`, `fabisafio-coliseo`, `fabisafio-penis-final`, `fabisafio-antigranjas`, `fabisafio-guia-crafteos`, `fabisafio-hermandad`, `fabisafio-limusina`, `fabisafio-voz-radio-imagenes`): tiene el historial completo de decisiones de diseño.

## 1. Proyecto y usuario
- Usuario: **R0m3roUndPanzer** (GitHub `fromeroy16-beep`). Organiza **Fabisafío**, servidor cooperativo de Minecraft para ~16 amigos (no público, sin fines de lucro). Hosting: **HolyHosting (Chile)**, `online-mode=false` (launchers no oficiales), AutoModpack previsto con whitelist. Debut: fines de diciembre de 2026; el servidor dura ~2 semanas.
- Mod **Fabric 1.21.1** (Yarn 1.21.1+build.3, Fabric API 0.116.7+1.21.1, Java 21, loader 0.16.5; el usuario juega con loader 0.20.0 y API 0.116.17: compatible). Mod prototipo "Ruleta" (fan project de DEDsafío 4) del que se portan ideas; nombres: Reviil→**Peñis**, Eón→**Chamo**, Phora→**Aldeano Fabisafío**, deditas→**fabitas**.
- Preferencias fijas: Claude propone ideas propias; los bocetos de diseño deben ser **interactivos** (no imágenes estáticas); antes de entregar cualquier cosa de Fabisafío, **comparar con el prototipo** (texturas, detalles, efectos, secuencias, tiempos, patrones); **nada se aplica por defecto** (el usuario decide); subir jars solo cuando nadie juega; los jugadores no deben ver recetas (sin JEI/REI/EMI); textos del panel/juego breves, sin aclaraciones.

## 2. Flujo de trabajo (IMPORTANTE)
- El sandbox no compila: **la compilación es CI de GitHub**. Repo monolito `fromeroy16-beep/fabisafio` (rama `main`), clon local `/home/claude/fabisafio`.
  1. `git push origin main`.
  2. `scripts/esperar_ci.sh <sha7>` (primer plano, timeout ≤600000) → jar completo en `/tmp/reg/fabisafio-<ver>.jar`. `estado.txt` suele decir "failure" aunque haya `BUILD SUCCESSFUL` (falla el paso de subir artefacto); el jar vale igual.
  3. Commits terminan con `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` y `Claude-Session: <url de la sesión>`.
- Mods "vista" independientes: rama `mods` del mismo repo (clon `/home/claude/mods_repo`), proyectos: `fabisafio-vista`, `angeles-cliente/servidor`, `creepers-cliente`, `criaturas-cliente`, `creeper-metal-*`, `limusina`, `mercado-negro-*`, `montana-servidor`, `radio`, `fabisafio-panel-datos`. CI en rama `registro-mods`: `scripts/esperar_mods.sh <sha7>`, jars en `/tmp/regm/<mod>/`.
- Entregables en `/home/claude/entrega`, enviados con SendUserFile. Los scripts de `scripts/` (adjuntos aquí) NO están en el repo; si el sandbox es nuevo hay que recrearlos desde esta carpeta.

## 3. Cómo se distribuye (3 jars partidos + mods aparte)
El mod grande se construye monolítico y se **parte** con `scripts/fabisafio_partes.py <jar completo> <jar vista de CI> <carpeta salida> <versión> [panel-datos jar] [VISTA_MIN]`:
- `fabisafio-servidor-X` (solo servidor, lógica, sin assets), `fabisafio-vista-X` (jugadores: jar vista de CI + clases cliente + assets; id `fabisafio_vista`), `fabisafio-panel-X` (solo operador, id `fabisafio_panel`, depende de vista ≥ VISTA_MIN).
- Ejemplo 2.34.2: `python3 scripts/fabisafio_partes.py /tmp/reg/fabisafio-2.34.0.jar /tmp/regm/fabisafio-vista/fabisafio-vista-2.34.2.jar out_partesN 2.34.2 /tmp/regm/fabisafio-panel-datos/fabisafio-panel-datos-2.1.0.jar 2.34.0`.
- **Reglas de oro aprendidas (cada olvido = crash o desconexión en el cliente):**
  1. Todo **mixin de cliente nuevo** se registra en TRES sitios: `src/main/resources/fabisafio.mixins.json` ("client"), `mods_repo/fabisafio-vista/src/main/resources/fabisafio_vista.mixins.json`, y `MIXINS_CLIENTE` en `fabisafio_partes.py`.
  2. Todo **tipo de paquete S2C** nuevo que el cliente reciba debe registrarse en `mods_repo/fabisafio-vista/.../vista/FabisafioVista.java` (y copiarse su clase `fabisafio/red/*.java` al proyecto vista). Si no, `registerGlobalReceiver` lanza excepción al abrir el juego (crash).
  3. Todo **objeto/bloque/entidad nuevo del servidor** debe registrarse con el mismo id en la vista (ej. `PalosVista.java`), si no el servidor lo anuncia y el cliente corta con "se han recibido N entradas de registro desconocidas… espacio de nombre fabisafio".
  4. Tras cambiar la vista, subir su versión (`mods_repo/fabisafio-vista/gradle.properties`, `mod_version`) y esperar `esperar_mods.sh`.
  5. Probar siempre contra esta lista antes de entregar: ¿mixin en 3 sitios? ¿paquetes registrados en vista? ¿objetos registrados en vista?
- Los demás mods (radio, limusina, creepers, criaturas, ángeles, mercado negro, montaña) son jars independientes.

## 4. Conjunto vigente (lo que funciona hoy)
Cliente (PC del usuario y jugadores): `fabisafio-vista-2.34.2` (corrige dos crashes, ver §6), creepers-vista 2.1.0, criaturas-vista 2.0.1, angeles-vista 2.1.0, mercado-vista 1.0.0, limusina 1.0.0, radio 1.2.1. **Solo el usuario:** `fabisafio-panel-2.34.0` (y sus mods personales: Carpet, JEI, Jade, Sodium…).
Servidor: servidor 2.34.0, creepers-servidor 2.1.0 (incluye el creeper metálico: NO usar `creeper-metal-*` aparte), criaturas-servidor 2.0.0, angeles-servidor 2.1.0, mercado-servidor 1.0.1, montana-servidor 1.2.0, limusina 1.0.0, radio 1.2.1.
Otros mods del usuario en servidor: Plasmo Voice (+ addons broadcast/mute), Carpet, etc. Se le entregaron `Fabisafio_mods_PC_cliente.zip` (desactualizado: trae vista 2.34.1) y `Fabisafio_mods_servidor.zip`; la vista vigente se envió suelta (2.34.2). Dependencias: panel necesita vista ≥ 2.34.0. Al actualizar hay que borrar versiones viejas (y los jars monolíticos 2.32/2.33) de PC, servidor y AutoModpack.

## 5. Estado del mod (versión 2.34.x)
Contenido ya hecho: ruleta (colores, panel nuevo, HD), Momentos Peñis (rojo), Chamis (rosa), sanción, misión del día/pilar, búnker, meteoritos/agujeros negros/supernova (calidad Alta/Media/Baja/Mínima), cielo morado, economía (fabitas, cajero, tragamonedas, tragamonedas épica, puerta VIP, mesas: pool, ruleta de casino, ruleta rusa…), Aldeano Fabisafío, minerales Aurorita/Estelita/Silvestrita con armaduras y herramientas, corazones comestibles, 4 tótems, hermandad y candados, `/reglas`, caja negra (`/clips`), guía (tecla G) con crafteos ocultos y objetos fuera de JEI/REI/EMI, medidas anti‑granjas (2.31.0), ángeles, creepers, criaturas, mercado negro, montaña del spawn, limusina, radio.
- **2.32.0 Coliseo (Nether):** minijefes **Brute gladiador** y **Gólem de magma**, jefe final **Rey Wither**, esbirros, 5 palos (`palo_brute/golem/rey/penis/purga`, rareza épica, solo operador) para invocar/borrar jefes.
- **2.33.0 Peñis gigante (evento final en la montaña):** palo Peñis, aplauso en rebanada, ruleta y fase 2 (850 y 1200 de vida), final abierto donde pierden los jugadores. Payloads propios `PenisFinalS2C`, `SacudidaS2C`.
- **2.34.0 Barras de vida propias** para los 4 jefes (diseño aprobado v7): Brute (marco bronce, rojo), Gólem (basalto/lava, naranja→amarillo), Rey Wither (gótica morada; azul en "Guardia real"), Peñis (paralelogramo con degradado de la ruleta, retrato de su skin real en diagonal sin corona, barra de acumulación; fase 2 amarilla con ruleta girando). Código: `cliente/BarrasJefe.java`, `mixin/BossBarHudMixin.java` (cancela `BossBarHud.render` y dibuja las 4 barras con texturas `textures/gui/jefes/*.png`, las vainilla igual), `PenisHud.acumulacion()`; `PenisFinal` pone la barra AMARILLA en fase 2.
- Preview/diseños en `/home/claude/entrega/Fabisafio_bossbars_v3…v7.html` (v7 = aprobado).

## 6. Incidentes de hoy (para no repetirlos)
1. **2.34.0 crasheaba al abrir** (log cortado tras "Sending ConfigManager"; sin vista/panel abría normal): `FabisafioCliente` registra receptores de `PenisFinalS2C` y `SacudidaS2C`, que solo se registraban en el servidor. Arreglado en vista **2.34.1** copiando ambas clases al proyecto vista y registrándolas en `FabisafioVista`.
2. **Desconexión "5 entradas de registro desconocidas (fabisafio)":** los 5 palos del coliseo no estaban registrados en la vista. Arreglado en vista **2.34.2** con `vista/PalosVista.java` (Item simple, mismo id, también en pestaña OPERATOR).
- Patrón común: lo que el servidor monolítico registra en `Fabisafio.java`/`Coliseo.java` hay que reflejarlo en la vista porque solo el monolito lo hacía todo junto. Hacer una revisión sistemática (`git diff` desde la última versión partida, 2.31.x) de TODO lo agregado en 2.32–2.34 buscando registros (items, blocks, entities, effects, sounds, payloads, mixins) antes de dar por cerrada la 2.34.x.
- Aún NO confirmado por el usuario que 2.34.2 abra y entre al servidor; nada de lo nuevo (barras, coliseo, Peñis final) se ha probado dentro del juego.

## 7. Pendientes
- Esperar confirmación del usuario de que 2.34.2 funciona; si falla pedirle `crash-reports/crash-*.txt` o `hs_err_pid*.log`, o la captura del error.
- Ajustar `BarrasJefe` (escala 0.9, offsets) según cómo se vea en juego; efectos dinámicos pendientes (Brute parpadeo con poca vida, chispas del Gólem, pulsos).
- **Peñis real:** reemplazar el cuerpo de BlockDisplay anatómico de `PenisFinal` por una entidad con su skin (modelo de jugador, grietas brillantes `penis_brillo.png`, varita pequeña en la espalda solo al girar la ruleta, brazo atrás "viendo qué tocará", postura de guardia, risa sincronizada con los ~12 "ja" de `risa.ogg`, ruleta con el diseño del prototipo), manteniendo aplauso/fases/eventos. Boceto `/tmp/pw6.html` nunca aprobado explícitamente; el usuario NO ha respondido "¿Lo hago ahora?".
- **Coliseo etapa 2:** estructura prefabricada + `/coliseo set|build|list|delete|reiniciar`, cofres con candado (28+6+16), loot, rejas, zonas de spawn y topes, hooks con `Jefes.AL_MORIR`; arena del Peñis en la montaña; ajustar daño del aplauso; en dificultad pacífica no existe el anfitrión Gigante.
- Mod solo-operador pedido y no hecho: ver como fantasma a otro jugador cambiando el punto de vista (sin teletransportarse), con panel.
- Otros pendientes del proyecto en memoria: dungeons, teaser de Peñis, skins de roleplayers (3 enanos), etc.

## 8. Cosas que decir siempre con honestidad
Nada nuevo está probado en el juego; el retrato de Peñis usa los colores reales de su skin (naranja/marrón) y el póster promocional lo muestra con luz roja; el Gólem no tiene brazos; el aura azul del Rey Wither son partículas.

## 9. Archivos útiles (sandbox actual; pueden no existir en otro chat)
`/home/claude/fabisafio` (monolito), `/home/claude/mods_repo` (rama mods), `/home/claude/scripts/*` (adjuntos), `/home/claude/entrega` (entregas), `/home/claude/out_partes12` (último split 2.34.2), texturas de jefes en `src/main/resources/assets/fabisafio/textures/gui/jefes/`, generador `/tmp/exp_bb.py`, diseños `/tmp/bb7.html`/`bb8.html`.
