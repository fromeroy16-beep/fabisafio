package fabisafio.cliente;

import fabisafio.momento.Momentos;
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
 * Momento Peñis en el cliente: la música encadenada (entrada → tema → tema del cielo, sin huecos), el tinte rojo y el
 * temblor de la entrada, el contador de arriba y la vida oculta. Tiempos del prototipo (AnimacionReviil, CieloReviil,
 * EfectosCliente y TemporizadorHud).
 */
public final class MomentoCliente {
	private static final SoundEvent ENTRADA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.entrada"));
	private static final SoundEvent TEMA = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.tema"));
	private static final SoundEvent TEMA_CIELO = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.tema_cielo"));
	/** La entrada dura 15,25 s; ahí entra el tema. */
	private static final float ENTRADA_DURA = 15.25F;
	/** El tema dura 49,22 s; el del cielo entra 2 s antes con 3 s de fundido. */
	private static final float CIELO_ENTRA = 47.22F;
	private static final float CIELO_FUNDE = 3.0F;
	private static final float SALE = 4.0F;
	/** Temblor: con tema dura lo que el tema (TICKS_TEMA + 20) y sin él lo que la animación (TICKS_ANIMACION + 20). */
	private static final float TEMBLOR_CON_TEMA = (1289.4F + 20.0F) / 20.0F;
	private static final float TEMBLOR_SOLO = (316.0F + 20.0F) / 20.0F;
	private static final float TEMBLOR = 0.28F;
	private static final int TINTE = 0xD92828;

	private static boolean activo;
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

	public static void recibir(PenisS2C p) {
		switch (p.pieza()) {
			case "animacion" -> animacion(p.valor() == 1);
			case "tema" -> tema();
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
			case "contador" -> contador(p.valor());
			case "momentos" -> {
				momentos.clear();
				for (String id : p.texto().split(",")) {
					if (!id.isBlank()) {
						momentos.add(id.trim());
					}
				}
			}
			case "parar" -> parar();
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

	private static void animacion(boolean conTema) {
		pararMusica();
		long ahora = System.nanoTime();
		entrada = new SonidoMovil(ENTRADA, false, () -> entrada != null ? 1.0F : null);
		sonidos().play(entrada);
		temaEn = conTema ? ahora + (long) (ENTRADA_DURA * 1.0E9F) : -1L;
		temblorDesde = ahora;
		temblorHasta = ahora + (long) ((conTema ? TEMBLOR_CON_TEMA : TEMBLOR_SOLO) * 1.0E9F);
		tinteDesde = -1L;
	}

	private static void tema() {
		if (tema != null && sonidos().isPlaying(tema)) {
			return;
		}
		temaEn = -1L;
		temaDesde = System.nanoTime();
		tema = new SonidoMovil(TEMA, false, MomentoCliente::volumenTema);
		sonidos().play(tema);
	}

	private static Float volumenTema() {
		if (tema == null) {
			return null;
		}
		if (finDesde >= 0L) {
			float f = seg(finDesde);
			return f >= SALE ? null : 1.0F - suave(f / SALE);
		}
		return 1.0F;
	}

	private static void empezarTemaCielo() {
		if (temaCielo != null) {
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
		float v = suave(seg(temaCieloDesde) / CIELO_FUNDE);
		if (finDesde >= 0L) {
			float f = seg(finDesde);
			if (f >= SALE) {
				temaCielo = null;
				return null;
			}
			v *= 1.0F - suave(f / SALE);
		}
		return v;
	}

	public static void tick() {
		if (temaEn >= 0L && System.nanoTime() >= temaEn) {
			tema();
		}
		if (activo && temaCielo == null && temaDesde >= 0L && seg(temaDesde) >= CIELO_ENTRA) {
			empezarTemaCielo();
		}
		if (!activo && finDesde >= 0L && seg(finDesde) > SALE + 0.5F) {
			finDesde = -1L;
			tema = null;
			temaDesde = -1L;
			temaCielo = null;
		}
		CieloRojo.tick();
	}

	private static void pararMusica() {
		for (SoundInstance s : new SoundInstance[] {entrada, tema, temaCielo}) {
			if (s != null) {
				sonidos().stop(s);
			}
		}
		entrada = null;
		tema = null;
		temaCielo = null;
		temaDesde = -1L;
		temaEn = -1L;
	}

	public static void parar() {
		pararMusica();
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

	public static boolean activo() {
		return activo;
	}

	public static boolean vidaOculta() {
		for (String id : momentos) {
			if (Momentos.ocultaVida(id)) {
				return true;
			}
		}
		return false;
	}

	// ============ temblor de cámara ============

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

	/** {yaw, pitch, roll} que se suman a la cámara. */
	public static float[] temblor() {
		float f = fuerzaTemblor();
		if (f <= 0.0F) {
			return null;
		}
		double t = System.nanoTime() / 1.0E9;
		float a = TEMBLOR * f;
		return new float[] {
			(float) (Math.sin(t * 9.0) * 0.6 + Math.sin(t * 14.0 + 1.3) * 0.4) * a,
			(float) (Math.sin(t * 11.0 + 2.1) * 0.6 + Math.sin(t * 17.0 + 0.4) * 0.4) * a,
			(float) (Math.sin(t * 7.0 + 0.7) * 0.5 + Math.sin(t * 12.0 + 2.6) * 0.5) * a * 0.6F};
	}

	// ============ tinte rojo (mientras suena la entrada o el tema) ============

	private static boolean musicaMomento() {
		SoundManager sm = sonidos();
		return entrada != null && sm.isPlaying(entrada) || tema != null && finDesde < 0L && sm.isPlaying(tema) || temaEn >= 0L;
	}

	public static void tinte(DrawContext ctx) {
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
