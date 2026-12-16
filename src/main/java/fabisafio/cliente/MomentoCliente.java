package fabisafio.cliente;

import fabisafio.momento.Visuales;
import fabisafio.red.PenisS2C;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Momento Peñis en el cliente: la música encadenada (entrada → tema → tema del cielo, sin huecos), el tinte rojo de la
 * entrada, el contador de arriba y la vida oculta. Tiempos del prototipo (AnimacionReviil, CieloReviil,
 * EfectosCliente y TemporizadorHud).
 */
public final class MomentoCliente {
	private static final SoundEvent ENTRADA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.entrada"));
	private static final SoundEvent TEMA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.tema"));
	private static final SoundEvent TEMA_CIELO = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.tema_cielo"));
	/** Entrada + tema + tema del cielo pegados en una sola pista (no se nota ningún corte entre canciones). La ruleta va aparte. */
	private static final SoundEvent SECUENCIA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.secuencia"));
	/** Entrada + el principio del tema apagándose (cuando el momento es solo para unos jugadores). */
	private static final SoundEvent SECUENCIA_SOLA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.secuencia_sola"));
	/** Lo que dura la pista completa; después el tema del cielo sigue en bucle. */
	private static final float SEC_DURA = 285.8F;
	/** Lo que dura la pista de solo unos jugadores. */
	private static final float SEC_SOLA = 64.4F;
	/** Lo que mandó la ruleta (1 = solo unos, 2 = todos): la pista empieza cuando llega la animación. */
	private static int pendiente;
	/** La entrada dura 15,25 s; ahí entra el tema. */
	private static final float ENTRADA_DURA = 15.25F;
	/** El tema dura 49,22 s; el del cielo entra 2 s antes con 3 s de fundido. */
	private static final float CIELO_ENTRA = 47.22F;
	private static final float CIELO_FUNDE = 3.0F;
	private static final float SALE = 4.0F;
	/** Temblor: con tema dura lo que el tema (TICKS_TEMA + 20) y sin él lo que la animación (TICKS_ANIMACION + 20). */
	private static final float TEMBLOR_CON_TEMA = (1289.4F + 20.0F) / 20.0F;
	private static final float TEMBLOR_SOLO = (316.0F + 20.0F) / 20.0F;
	private static final int TINTE = 0xD92828;

	private static boolean activo;
	/** "Quitar música" del panel: el cielo, la lluvia y los momentos siguen; la música y los efectos de pantalla no vuelven hasta el próximo momento. */
	private static boolean silencio;
	/** Cuándo se quitaron los efectos de pantalla (filtro, tinte, temblor y cinemática) con "Quitar música"; -1 = están. */
	private static long efectosFuera = -1L;
	private static final fabisafio.cliente.baile.FiltroPantalla FALLA = new fabisafio.cliente.baile.FiltroPantalla(
		Identifier.of("fabisafio", "shaders/post/momento_penis_falla.json"));
	private static long fallaDesde = System.nanoTime();
	private static SoundInstance secuencia;
	private static long secuenciaDesde = -1L;
	private static boolean secuenciaCompleta;
	private static int reintentos;
	private static long ultimoReintento;
	private static String cine = "";
	private static long finDesde = -1L;
	private static SoundInstance entrada;
	private static long temaEn = -1L;
	private static SoundInstance tema;
	private static long temaDesde = -1L;
	private static SoundInstance temaCielo;
	private static long temaCieloDesde = -1L;
	private static long temblorDesde = -1L;
	private static long temblorHasta = -1L;
	private static long tinteDesde = -1L;
	private static long tinteApaga = -1L;
	private static long contadorFin = -1L;
	private static boolean contadorSale;
	private static final Fundido contador = new Fundido(0.2F, 1.5F);
	private static final Set<String> momentos = new LinkedHashSet<>();

	private MomentoCliente() {
	}

	/** Los momentos que están en curso (para el panel). */
	public static Set<String> activos() {
		return java.util.Collections.unmodifiableSet(momentos);
	}

	/** Nombres que en el Tab se dibujan normales aunque estén en espectador (el dueño). */
	private static volatile java.util.Set<String> tabBlanco = java.util.Set.of();

	public static net.minecraft.world.GameMode modoEnTab(net.minecraft.client.network.PlayerListEntry e) {
		net.minecraft.world.GameMode g = e.getGameMode();
		return g == net.minecraft.world.GameMode.SPECTATOR && tabBlanco.contains(e.getProfile().getName()) ? net.minecraft.world.GameMode.SURVIVAL : g;
	}

	public static void recibir(PenisS2C p) {
		switch (p.pieza()) {
			case "animacion" -> {
				if (p.valor() == 2) {
					soloCinematica(p.texto());
				} else {
					animacion(p.valor() == 1, p.texto());
				}
			}
			case "tema" -> {
				if (p.valor() == 1) {
					temaDeNuevo();
				} else {
					tema();
				}
			}
			case "musica" -> {
				if (p.valor() < 49) {
					tema();
				} else {
					empezarTemaCielo();
				}
			}
			case "activo" -> {
				if (p.valor() == 1) {
					activo = true;
					finDesde = -1L;
					LluviaRoja.poner(true);
				} else {
					activo = false;
					finDesde = System.nanoTime();
					temaEn = -1L;
					LluviaRoja.poner(false);
				}
			}
			case "cielo" -> CieloRojo.recibir(p.valor());
			case "meteoritos" -> fabisafio.cliente.meteoritos.MeteoritosCliente.recibir(p.valor());
			case "meteorito_impacto" -> fabisafio.cliente.meteoritos.MeteoritosCliente.impacto(p.valor(), p.texto());
			case "contador" -> contador(p.valor());
			case "marca" -> MarcaCliente.recibir(p.valor(), p.texto());
			case "momentos" -> {
				momentos.clear();
				for (String id : p.texto().split(",")) {
					if (!id.isBlank()) {
						momentos.add(id.trim());
					}
				}
			}
			case "activos" -> fabisafio.cliente.guia.ActivosCliente.recibir(p.texto());
			case "fabitas" -> fabisafio.cliente.economia.CajeroCliente.bloqueadas = p.valor();
			case "tab_blanco" -> tabBlanco = java.util.Set.of(p.texto().isEmpty() ? new String[0] : p.texto().split(","));
			case "cine_exterior" -> fabisafio.cliente.cine.CineExterior.empezar(p.valor(), p.texto());
			case "geiger" -> fabisafio.cliente.bomba.NukeCliente.geiger(p.valor());
			case "parar" -> parar();
			case "acabar" -> acabar();
			case "silencio" -> silenciar();
			case "muerte" -> MuerteCliente.empezar(p.texto());
			case "totem" -> {
				net.minecraft.item.Item it = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of(p.texto()));
				MinecraftClient.getInstance().gameRenderer.showFloatingItem(new net.minecraft.item.ItemStack(it));
			}
			default -> {
			}
		}
	}

	private static SoundManager sonidos() {
		return MinecraftClient.getInstance().getSoundManager();
	}

	private static float seg(long desde) {
		return (System.nanoTime() - desde) / 1.0E9F;
	}

	private static float suave(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return x * x * (3.0F - 2.0F * x);
	}

	/** Llega con la ruleta (que suena aparte, como las demás): se apunta la pista y se va cargando la cinemática. */
	public static void secuencia(int tipo, String cinematica) {
		if (tipo <= 0) {
			return;
		}
		cine = cinematica == null ? "" : cinematica;
		fabisafio.cliente.cine.Cine.precargar(cine);
		if (tipo == 3) {
			// encima de un Momento Peñis en marcha: la música sigue como está
			return;
		}
		silencio = false;
		efectosFuera = -1L;
		pendiente = tipo;
	}

	/** Otro Momento Peñis encima del que está: solo la cinemática, sin tocar la música. */
	private static void soloCinematica(String cinematica) {
		String c = cinematica == null || cinematica.isEmpty() ? cine : cinematica;
		pendiente = 0;
		if (fabisafio.momento.MomentoPenis.VIDEOS && !c.isEmpty() && efectosFuera < 0L) {
			fabisafio.cliente.cine.Cine.empezar(c, System.nanoTime());
		}
	}

	/** Llega la animación: la pista (entrada → tema → tema del cielo) empieza ya, junto con la cinemática. */
	private static void empezarPista(int tipo, long ahora) {
		soltarMusica();
		secuenciaDesde = ahora;
		secuenciaCompleta = tipo == 2;
		reintentos = 0;
		ultimoReintento = 0L;
		if (!silencio) {
			secuencia = new SonidoMovil(secuenciaCompleta ? SECUENCIA : SECUENCIA_SOLA, false, MomentoCliente::volumenSecuencia);
			sonidos().play(secuencia);
		}
	}

	/** La pista de la secuencia marca el tiempo (aunque se haya quitado la música). */
	private static boolean secuenciaSonando() {
		return secuenciaDesde >= 0L && (secuencia != null || silencio);
	}

	/**
	 * Quitar la música y los efectos de pantalla, como al terminar el Momento Peñis (la música baja suave y el filtro y el
	 * tinte se van solos); el cielo, la lluvia, el contador y los momentos siguen.
	 */
	private static void silenciar() {
		silencio = true;
		efectosFuera = System.nanoTime();
		for (SoundInstance s : new SoundInstance[] {entrada, tema, temaCielo, secuencia}) {
			if (s instanceof SonidoMovil m) {
				m.salir(SALE * 0.7F);
			} else if (s != null) {
				sonidos().stop(s);
			}
		}
		fabisafio.cliente.cine.Cine.parar();
		temblorDesde = -1L;
		temblorHasta = -1L;
		entrada = null;
		tema = null;
		temaCielo = null;
		secuencia = null;
		temaEn = -1L;
	}

	private static Float volumenSecuencia() {
		if (secuencia == null) {
			return null;
		}
		if (finDesde >= 0L && finDesde > secuenciaDesde) {
			return alFinal(1.0F);
		}
		return 1.0F;
	}

	/**
	 * Al terminar, la música se apaga con el cielo que se despeja, como en el prototipo: en ~2,7 s y con el retumbo del
	 * cielo entrando debajo, así no se nota ningún corte (null = ya se apagó).
	 */
	private static Float alFinal(float v) {
		if (finDesde < 0L) {
			return v;
		}
		float k = CieloRojo.apagaMusica(seg(finDesde));
		return k <= 0.0F ? null : v * k;
	}

	/** La música que suena se va en medio segundo, sin corte (para la que entra encima). */
	private static void soltarMusica() {
		for (SoundInstance s : new SoundInstance[] {entrada, tema, temaCielo, secuencia}) {
			if (s instanceof SonidoMovil m) {
				m.salir(0.6F);
			} else if (s != null) {
				sonidos().stop(s);
			}
		}
		entrada = null;
		tema = null;
		temaCielo = null;
		secuencia = null;
		secuenciaDesde = -1L;
		temaDesde = -1L;
		temaEn = -1L;
	}

	/** Otro Momento Peñis encima (sin animación): el cielo sigue y la canción vuelve a empezar. */
	private static void temaDeNuevo() {
		silencio = false;
		efectosFuera = -1L;
		soltarMusica();
		tema();
	}

	/** Terminar desde el panel: como el final normal (el cielo se despeja en reversa y la música se apaga sola). */
	private static void acabar() {
		pendiente = 0;
		fabisafio.cliente.cine.Cine.parar();
		temblorDesde = -1L;
		temblorHasta = -1L;
		temaEn = -1L;
		if (finDesde < 0L) {
			finDesde = System.nanoTime();
		}
	}

	public static void pararSecuencia() {
		pendiente = 0;
		if (secuencia != null) {
			sonidos().stop(secuencia);
		}
		secuencia = null;
		secuenciaDesde = -1L;
		fabisafio.cliente.cine.Cine.parar();
	}

	private static void animacion(boolean conTema, String cinematica) {
		String c = cinematica == null || cinematica.isEmpty() ? cine : cinematica;
		long ahora = System.nanoTime();
		float dura = fabisafio.momento.Cinematicas.ticks(c) / 20.0F;
		if (pendiente > 0) {
			// la pista y la cinemática empiezan juntas
			empezarPista(pendiente, ahora);
			pendiente = 0;
			if (efectosFuera < 0L) {
				if (fabisafio.momento.MomentoPenis.VIDEOS) {
					fabisafio.cliente.cine.Cine.empezar(c, ahora);
				}
				temblorDesde = ahora;
				temblorHasta = ahora + (long) ((dura + 1.0F) * 1.0E9F);
				tinteDesde = -1L;
			}
			return;
		}
		if (silencio) {
			// sin música ni efectos de pantalla (los quitó el panel): la animación no sale
			return;
		}
		soltarMusica();
		if (fabisafio.momento.MomentoPenis.VIDEOS && !c.isEmpty()) {
			fabisafio.cliente.cine.Cine.empezar(c, ahora);
		}
		entrada = new SonidoMovil(ENTRADA, false, () -> entrada == null ? null : finDesde > ahora ? alFinal(1.0F) : 1.0F);
		sonidos().play(entrada);
		temaEn = conTema ? ahora + (long) (ENTRADA_DURA * 1.0E9F) : -1L;
		temblorDesde = ahora;
		temblorHasta = ahora + (long) ((conTema ? TEMBLOR_CON_TEMA : TEMBLOR_SOLO) * 1.0E9F);
		tinteDesde = -1L;
	}

	private static void tema() {
		if (silencio || tema != null && sonidos().isPlaying(tema) || secuenciaSonando()) {
			return;
		}
		temaEn = -1L;
		temaDesde = System.nanoTime();
		tema = new SonidoMovil(TEMA, false, MomentoCliente::volumenTema);
		sonidos().play(tema);
	}

	private static Float volumenTema() {
		return tema == null ? null : alFinal(1.0F);
	}

	private static void empezarTemaCielo() {
		if (silencio || temaCielo != null || secuenciaSonando()) {
			return;
		}
		temaCieloDesde = System.nanoTime();
		temaCielo = new SonidoMovil(TEMA_CIELO, true, MomentoCliente::volumenTemaCielo);
		sonidos().play(temaCielo);
	}

	private static Float volumenTemaCielo() {
		if (temaCielo == null) {
			return null;
		}
		Float v = alFinal(suave(seg(temaCieloDesde) / CIELO_FUNDE));
		if (v == null) {
			temaCielo = null;
		}
		return v;
	}

	public static void tick() {
		if (secuenciaDesde >= 0L && secuencia == null && seg(secuenciaDesde) > (secuenciaCompleta ? SEC_DURA : SEC_SOLA) + 1.0F) {
			secuenciaDesde = -1L;
		}
		if (secuencia != null) {
			float s = seg(secuenciaDesde);
			if (secuenciaCompleta && activo && finDesde < 0L && temaCielo == null && s >= SEC_DURA - 0.02F) {
				// la pista se acaba justo al final del tema del cielo: sigue en bucle como en el prototipo
				temaCieloDesde = System.nanoTime() - (long) (CIELO_FUNDE * 1.0E9F);
				temaCielo = new SonidoMovil(TEMA_CIELO, true, MomentoCliente::volumenTemaCielo);
				sonidos().play(temaCielo);
			}
			// la pista se suelta por tiempo, nunca por "no está sonando": eso a veces falla y cortaba la música
			if (s > (secuenciaCompleta ? SEC_DURA : SEC_SOLA) + 1.0F) {
				secuencia = null;
				secuenciaDesde = -1L;
			} else if (s > 1.0F && s < (secuenciaCompleta ? SEC_DURA : SEC_SOLA) - 2.0F && finDesde < secuenciaDesde
				&& !sonidos().isPlaying(secuencia) && reintentos < 8 && System.nanoTime() - ultimoReintento > 1_000_000_000L) {
				// Minecraft soltó la pista (suele pasar con un tirón del juego, sobre todo la primera vez): vuelve a entrar
				// en el segundo exacto donde iba, así la ruleta, la entrada y la animación siguen cuadrando
				reintentos++;
				ultimoReintento = System.nanoTime();
				fabisafio.Fabisafio.LOG.warn("[momento] la pista se cortó a los {} s: vuelve a entrar ahí", s);
				sonidos().stop(secuencia);
				secuencia = new SonidoMovil(secuenciaCompleta ? SECUENCIA : SECUENCIA_SOLA, false, MomentoCliente::volumenSecuencia,
					() -> secuenciaDesde >= 0L ? seg(secuenciaDesde) : null);
				sonidos().play(secuencia);
			}
		}
		if (temaEn >= 0L && System.nanoTime() >= temaEn) {
			tema();
		}
		if (activo && temaCielo == null && temaDesde >= 0L && seg(temaDesde) >= CIELO_ENTRA) {
			empezarTemaCielo();
		}
		if (!activo && finDesde >= 0L && seg(finDesde) > SALE + 0.5F) {
			finDesde = -1L;
			silencio = false;
			efectosFuera = -1L;
			tema = null;
			temaDesde = -1L;
			temaCielo = null;
			secuencia = null;
			secuenciaDesde = -1L;
		}
		CieloRojo.tick();
	}

	private static void pararMusica() {
		for (SoundInstance s : new SoundInstance[] {entrada, tema, temaCielo, secuencia}) {
			if (s != null) {
				sonidos().stop(s);
			}
		}
		entrada = null;
		tema = null;
		temaCielo = null;
		secuencia = null;
		secuenciaDesde = -1L;
		temaDesde = -1L;
		temaEn = -1L;
	}

	public static void parar() {
		fabisafio.cliente.meteoritos.MeteoritosCliente.limpiar();
		pendiente = 0;
		pararMusica();
		fabisafio.cliente.cine.Cine.parar();
		// terminar a mano: todo se corta de inmediato (cielo, tinte, lluvia, contador)
		CieloRojo.limpiar();
		LluviaRoja.poner(false);
		tinteDesde = -1L;
		tinteApaga = -1L;
		contadorFin = -1L;
		contadorSale = false;
		contador.cero();
		temblorDesde = -1L;
		temblorHasta = -1L;
	}

	public static void salir() {
		parar();
		activo = false;
		finDesde = -1L;
		tinteDesde = -1L;
		tinteApaga = -1L;
		contadorFin = -1L;
		contadorSale = false;
		contador.cero();
		momentos.clear();
		LluviaRoja.poner(false);
		CieloRojo.limpiar();
	}

	/**
	 * Antes del HUD, mientras dura el Momento Peñis: de vez en cuando, en sitios al azar, unas franjas pequeñas de la
	 * pantalla se corren hacia el lado (con los colores un poco separados), como si la imagen estuviera algo corrompida.
	 */
	public static void filtro(float parcial) {
		float fuerza = 0.0F;
		if (activo) {
			fuerza = 1.0F;
		} else if (finDesde >= 0L) {
			fuerza = 1.0F - suave(seg(finDesde) / SALE);
		}
		if (efectosFuera >= 0L) {
			fuerza *= 1.0F - suave(seg(efectosFuera) / SALE);
		}
		if (fuerza <= 0.0F || fabisafio.cliente.cine.Cine.enPantalla() || !FALLA.preparar()) {
			return;
		}
		FALLA.fijar("Tiempo", (System.nanoTime() - fallaDesde) / 1.0E9F % 10000.0F);
		FALLA.fijar("Fuerza", fuerza);
		FALLA.pasar(parcial);
	}

	public static boolean activo() {
		return activo;
	}

	public static boolean vidaOculta() {
		for (String id : momentos) {
			if (Visuales.ocultaVida(id)) {
				return true;
			}
		}
		return false;
	}

	// ============ tiempo del efecto de la entrada (sin temblor de cámara) ============

	private static float fuerzaTemblor() {
		if (temblorDesde < 0L) {
			return 0.0F;
		}
		long ahora = System.nanoTime();
		if (ahora >= temblorHasta) {
			temblorDesde = -1L;
			return 0.0F;
		}
		float pasado = seg(temblorDesde);
		float queda = (temblorHasta - ahora) / 1.0E9F;
		return Math.min(1.0F, pasado / 0.5F) * Math.min(1.0F, queda / 2.0F);
	}

	// ============ tinte rojo (mientras suena la entrada o el tema) ============

	private static boolean musicaMomento() {
		SoundManager sm = sonidos();
		return entrada != null && sm.isPlaying(entrada) || tema != null && finDesde < 0L && sm.isPlaying(tema) || temaEn >= 0L
			|| secuencia != null && finDesde < secuenciaDesde && sm.isPlaying(secuencia);
	}

	public static void tinte(DrawContext ctx) {
		if (fabisafio.cliente.cine.Cine.enPantalla()) {
			// durante la cinemática no hay tinte; entra suave al acabar
			tinteDesde = -1L;
			return;
		}
		long ahora = System.nanoTime();
		boolean efecto = fuerzaTemblor() > 0.0F;
		if (tinteDesde < 0L) {
			if (!efecto) {
				return;
			}
			tinteDesde = ahora;
			tinteApaga = -1L;
		}
		if (efecto || musicaMomento()) {
			tinteApaga = -1L;
		} else if (tinteApaga < 0L) {
			tinteApaga = ahora;
		}
		float f = Math.min(1.0F, seg(tinteDesde) / 0.5F);
		if (tinteApaga >= 0L) {
			float x = Math.min(1.0F, seg(tinteApaga) / 3.0F);
			if (x >= 1.0F) {
				tinteDesde = -1L;
				tinteApaga = -1L;
				return;
			}
			f *= 1.0F - x * x * (3.0F - 2.0F * x);
		}
		int a = Math.round(64.0F * f);
		if (a <= 0) {
			return;
		}
		int w = ctx.getScaledWindowWidth();
		int h = ctx.getScaledWindowHeight();
		ctx.fill(0, 0, w, h, Math.round(a * 0.22F) << 24 | TINTE);
		int fuerte = a << 24 | TINTE;
		int gx = Math.round(w * 0.34F);
		int gy = Math.round(h * 0.34F);
		ctx.fillGradient(0, 0, w, gy, fuerte, TINTE);
		ctx.fillGradient(0, h - gy, w, h, TINTE, fuerte);
		int tiras = 24;
		for (int i = 0; i < tiras; i++) {
			float k = 1.0F - (i + 0.5F) / tiras;
			int c = Math.round(a * k * k) << 24 | TINTE;
			int x0 = Math.round((float) gx * i / tiras);
			int x1 = Math.round((float) gx * (i + 1) / tiras);
			ctx.fill(x0, 0, x1, h, c);
			ctx.fill(w - x1, 0, w - x0, h, c);
		}
	}

	// ============ contador ============

	private static void contador(int segundos) {
		if (segundos < 0) {
			if (contadorFin >= 0L) {
				contadorSale = true;
			}
		} else {
			contadorFin = System.nanoTime() + segundos * 1_000_000_000L;
			contadorSale = false;
		}
	}

	/** Si hay un contador corriendo (la sirena de la bomba suena mientras tanto). */
	public static boolean contadorActivo() {
		return contadorFin >= 0L && !contadorSale && System.nanoTime() < contadorFin;
	}

	public static void dibujarContador(DrawContext ctx) {
		if (contadorFin < 0L) {
			return;
		}
		if (!contadorSale && System.nanoTime() >= contadorFin) {
			contadorSale = true;
		}
		float k = contador.avanzar(!contadorSale);
		if (contadorSale && contador.apagado()) {
			contadorFin = -1L;
			contadorSale = false;
			return;
		}
		int alfa = Math.round(k * 255.0F);
		if (alfa < 4) {
			return;
		}
		long quedanNs = contadorFin - System.nanoTime();
		int quedan = (int) Math.max(0L, (quedanNs + 999_999_999L) / 1_000_000_000L);
		String txt = quedan >= 3600 ? String.format("%d:%02d:%02d", quedan / 3600, quedan / 60 % 60, quedan % 60)
			: String.format("%02d:%02d", quedan / 60, quedan % 60);
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		ctx.getMatrices().push();
		ctx.getMatrices().translate(0.0F, 0.0F, 300.0F);
		ctx.drawCenteredTextWithShadow(tr, txt, ctx.getScaledWindowWidth() / 2, 6, alfa << 24 | (quedan <= 10 ? 0xFF5555 : 0xFFFFFF));
		ctx.getMatrices().pop();
	}
}
