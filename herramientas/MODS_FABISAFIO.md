# Catálogo de mods de Fabisafío (versión 2.34.2, 10-dic-2026)

Todo es Fabric 1.21.1, creado por Claude para R0m3roUndPanzer (servidor de amigos). Código en GitHub `fromeroy16-beep/fabisafio`: rama `main` = mod principal; rama `mods` = los demás.

## A. FABISAFÍO PRINCIPAL (se construye junto y se reparte en 3 jars)
- **fabisafio-servidor** (solo servidor, id `fabisafio`): toda la lógica. v2.42.0 (incluye PanelAcceso: expulsa paneles antiguos).
- **fabisafio-vista** (todos los jugadores, id `fabisafio_vista`): dibujos, sonidos, cinemáticas, pantallas y el registro de objetos/paquetes en el cliente. v2.43.0 (marca de destino en pantalla, contador y marca en anuncios verde/azul, sin encantamientos, /montana, pilar sin duplicar).
- **fabisafio-panel** (solo operador, id `fabisafio_panel`): panel de administración (tecla P o /panel). v2.42.0: se presenta al servidor al entrar con una clave; el servidor (≥2.42.0) echa a quien tenga un panel sin esa clave (paneles anteriores quedan obsoletos). Necesita la vista ≥ 2.41.0.
Contenido del mod principal:
1. **Ruleta y eventos:** colores = tipo de evento (rojo = Momento Peñis/desafío; amarillo = mob nuevo; naranja = cambio de dificultad; rosa = Momento Chamis con mini misión; morado = sanción expulsar/ban; azul = evento especial de lore; cian = misión del día; verde = anuncio). Ruleta HD y simple (elige cada jugador). Comandos /ruleta, /anuncio, contador regresivo. Momentos: Peñis (cinemáticas, grieta del cielo, destrucción, lluvia de creepers, maldiciones), Chamis (baile con skins de todos), supernova, meteoritos, agujeros negros (calidad Alta/Media/Baja/Mínima).
2. **Panel del operador:** reglas ON/OFF, ruleta, cambios de dificultad (incluye probabilidad de corazones), mobs nuevos (interruptor de aparición, vida y daño), economía, apuestas, aldeano, reglas de objetos, clips.
3. **Economía:** moneda **fabita** (monedas de 1, 10 y 100, y saldo digital), cajero, **tragamonedas** y tragamonedas épicas (Aurorita 500 / negra 1000), puerta VIP con pase, mesas de apuestas (pool 1v1, ruleta de casino 4x4, ruleta rusa, cara o cruz, dados…) con límite de partidas.
4. **Aldeano Fabisafío:** aldeano robot que comercia (minerales solo por tradeo); cobra recarga de tratos y vuelta a bloque.
5. **Minerales y equipo:** Aurorita, Estelita, Silvestrita (fragmento→parte→cristal/lingote), armaduras y herramientas (escala: netherita < silvestrita < aurorita < estelita), corazones comestibles (rojo, absorción, Ecuador), 4 tótems (Ecuador, Fabi, Chamo, Nutritótem).
6. **Hermandad y candados:** equipos; mesas de crafteo, hornos y cofres con candado (cualquiera / hermandad / solo dueño).
7. **Búnker de Chamo:** prefabricado ( /bunker set|build|delete ), zona segura, puerta del búnker.
8. **Caja negra:** clips de 2 min antes y 30 s después de muertes, explosiones y daño fuerte (/clips; se descargan desde HolyHosting).
9. **Reglas de objetos y comandos:** /reglas (bloquear objetos creativos y comandos por grupo, registro de objetos soltados/agarrados), /r tp y /r salir para roleplayers, /apagarfuego, /s y /c atajos, espiar (modo fantasma del operador).
10. **Guía (tecla G)** con crafteos ocultos que se desbloquean cuando la ruleta los anuncia; los objetos de Fabisafío no aparecen en JEI/REI/EMI.
11. **Anti-granjas (2.31.0):** sin saqueo ni fortuna, rematar sin botín, spawners sin botín, zonas que se agotan, aldeanos sin comercio.
12. **Coliseo (2.32.0, solo jefes y palos):** Brute gladiador, Gólem de magma, Rey Wither, esbirros; 5 palos de operador (`palo_brute`, `palo_golem`, `palo_rey`, `palo_penis`, `palo_purga`). La estructura del coliseo y sus comandos NO existen aún.
13. **Peñis gigante (2.33.0):** evento final en la montaña (850 y 1200 de vida), aplauso, ruleta, fase 2; hoy su cuerpo es de BlockDisplay (pendiente reemplazar por entidad con su skin).
14. **Barras de vida propias (2.34.0)** de los 4 jefes (BarrasJefe + BossBarHudMixin).
15. Otros: decoración Galaxias (bloques y alfombras), cielo morado/estrellado opcional, puerta VIP, pool, estelita/aurorita armaduras con brillo, mixins varios.

## B. MODS INDEPENDIENTES (cada uno su jar; "vista" = cliente, "servidor" = servidor)
- **fabisafio-creepers** (servidor 2.1.0 `fabisafio_creepers` + vista 2.1.0 `fabisafio_creepers_vista`): creepers nuevos: nuclear (Geiger, irradia), raíz de azalea (enreda, 5 teclas WASD), pastel (te llena la pantalla), matrioska (se abre en minis), resorte (te lanza, BOING), dron (kamikaze FPV), telaraña (te inmoviliza, ESPACIO x10), racimo (mini explosiones con aviso), **metálico** (apaga tu armadura unos segundos, escudo roto). Aparición apagada por defecto, se enciende desde el panel. El jar suelto `creeper-metal-*` está obsoleto (ya va dentro).
- **fabisafio-criaturas** (servidor 2.0.0 + vista 2.0.1): mobs nuevos: araña saltarina, escorpión, escarabajo, ciempiés (12 segmentos), medusa (te agarra la cabeza, 15 s), fantasma, lanzahuesos (esqueleto que lanza huesos), encadenado (zombi caballero con bola y cadena), flashbang (muñeco 2D que explota con pantallazo blanco). Aparición apagada por defecto.
- **fabisafio-angeles** (servidor 2.3.0 `fabisafio_angeles` + vista 2.1.0 `fabisafio_angeles_vista`): al morir eres fantasma/ángel con espera creciente (15 s hasta 1 h y reinicia); el fantasma no explora: acompaña a un jugador vivo a menos de `cercaniaFantasma` (50) bloques, o si no hay nadie espera donde murió en `zonaFantasma` (8×8×8) bloques (rueda o 1-9 para ir con otro jugador, radio `radioFantasma`) y al volver a la vida aparece en el spawn; habilidades con clic izquierdo/derecho (bendiciones, visión de alma, salvar una vida), máquina de ángeles con ruleta, sonido y animación global de muerte.
- **fabisafio-mercado** (servidor 1.0.1 `fabisafio_mercado` + vista 1.0.0): mercado negro: latas energéticas (1 a la vez), ron, vodka, whisky, pisco y tragos, hierba cultivable y cigarro armado (Hambre II, 8 % de mal viaje, /mercado malviaje), traficante. Se compra con fabitas; apagado por defecto.
- **fabisafio-montana** (servidor 1.2.0): montaña del spawn que se genera sola en mundos nuevos, spawn en la cima, borde del mundo a 1500 bloques, protección total (sin romper/poner), sin hostiles naturales en ella.
- **fabisafio-casa-rodante** (1.3.2, cliente+servidor): Memo Móvil, casa rodante única (14 bloques/s, cabina con vidrios para ver desde dentro) y compartida por los roleplayers (/casa la trae): rueda y vuela como la limusina, 8 plazas, techo con baranda para caminar encima (escalera atrás) y la puerta lleva a un interior vacío de 17×8×31 en la dimensión fabisafio_casa:interior; /casa salir.
- **fabisafio-limusina** (1.0.0, cliente+servidor): limusina blanca de 8 plazas que rueda y vuela (W avanza hacia donde miras, Espacio sube, Ctrl baja).
- **fabisafio-radio** (1.2.1, cliente+servidor, 3 MB): radio al hombro o colocada en el suelo que reproduce un enlace MP3/OGG con volumen por distancia; agachado + clic derecho para escribir la URL.
- **fabisafio-roleplay** (2.1.0, servidor + jugadores): los roleplayers (lista de operadores con /roleplay) cambian su tamaño con /tamano y su skin desde un panel (tecla J o /skin) sin salir del juego. Las skins (PNG 64x64, `nombre.png` o `nombre.fina.png`) van en config/fabisafio_roleplay/skins; se asignan con /roleplay skin dar|quitar|dar_todos|poner|recargar|lista. Incluye la forma fija **Panda rojo** (id `panda_rojo`, siempre disponible para roleplayers, no se puede modificar): modelo propio a 2 patas con cola, dibujado por el mod (textura en assets/fabisafio_roleplay/textures/entity/panda_rojo.png, medidas en PandaUV.java) y tamaño 0,72 automático. Quien no lo instala ve la skin normal.
- **fabisafio-panel-datos** (2.1.0): biblioteca de datos que va incluida en el panel; no es un mod suelto.
- Carpeta `nombres`: solo una lista de nombres para el sistema de compilación.

## C. Quién necesita qué
- **Jugadores:** roleplay (para ver y cambiar skins), vista, creepers-vista, criaturas-vista, angeles-vista, mercado-vista, limusina, casa-rodante, radio.
- **Solo el operador:** panel.
- **Servidor:** roleplay, servidor, creepers-servidor, criaturas-servidor, angeles-servidor, mercado-servidor, montana-servidor, limusina, casa-rodante, radio.
- Mods de terceros que usa: Plasmo Voice (+ pv-addon-broadcast y pvaddonmute) en el servidor; el usuario en su PC además Carpet, JEI, Jade, Sodium.
- Obsoletos (no usar): jars monolíticos `fabisafio-2.32.0/2.33.0`, versiones 1.x de ángeles/creepers/criaturas/mobs, datapack `desafio-comandos`.
