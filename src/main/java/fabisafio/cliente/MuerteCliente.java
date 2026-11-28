package fabisafio.cliente;

import fabisafio.cliente.cine.Cine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Animación de muerte (para todos): Peñis aparece y se ríe con la risa del prototipo, y debajo sale en rojo el mensaje
 * de muerte. Va igual que las cinemáticas: en el centro, con el juego visible alrededor.
 */
public final class MuerteCliente {
	private static final SoundEvent RISA = SoundEvent.of(Identifier.of("fabisafio", "muerte.risa"));
	/** La risa empieza a los 0,24 s de la animación (como en el boceto). */
	private static final float SONIDO_DESDE = 0.24F;
	private static final float FIN = 6.85F;
	private static long inicio = -1L;
	private static boolean sono;
	private static boolean conAnimacion;
	private static net.minecraft.text.Text mensaje = net.minecraft.text.Text.empty();

	private MuerteCliente() {
	}

	/** Al entrar al servidor: deja la animación leída (es pequeña) para que salga al instante. */
	public static void precargar() {
		Cine.cachear("muerte");
	}

	public static void empezar(String msg) {
		long ahora = System.nanoTime();
		inicio = ahora;
		sono = false;
		mensaje = leer(msg);
		// si justo se está viendo la cinemática del Momento Peñis, no se tapa: suena la risa y sale el mensaje
		conAnimacion = !Cine.enPantalla() || Cine.esMuerte();
		if (conAnimacion) {
			Cine.empezar("muerte", ahora);
		}
	}

	private static net.minecraft.text.Text leer(String json) {
		if (json == null || json.isEmpty()) {
			return net.minecraft.text.Text.empty();
		}
		try {
			MinecraftClient mc = MinecraftClient.getInstance();
			net.minecraft.text.Text t = mc.world != null ? net.minecraft.text.Text.Serialization.fromJson(json, mc.world.getRegistryManager()) : null;
			if (t != null) {
				return t.copy().styled(s -> s.withColor(0xFF2A2A));
			}
		} catch (RuntimeException ignorado) {
		}
		return net.minecraft.text.Text.literal(json);
	}

	public static void tick() {
		if (inicio < 0L) {
			return;
		}
		float s = seg();
		if (!sono && s >= SONIDO_DESDE) {
			sono = true;
			MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(RISA, 1.0F, 1.0F));
		}
		if (s > FIN + 0.2F) {
			inicio = -1L;
		}
	}

	public static void salir() {
		inicio = -1L;
	}

	private static float seg() {
		return (System.nanoTime() - inicio) / 1.0E9F;
	}

	/** El mensaje de muerte en rojo, justo debajo del recuadro de la animación. */
	public static void dibujar(DrawContext ctx) {
		if (inicio < 0L || mensaje.getString().isEmpty()) {
			return;
		}
		float s = seg();
		float a = Math.min(lim((s - SONIDO_DESDE) / 0.25F), 1.0F - lim((s - 6.75F) / 0.1F));
		if (a < 0.03F) {
			return;
		}
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		float y = conAnimacion ? Cine.bordeAbajo(w, h) + 6.0F : h * 0.8F;
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		float esc = 1.5F;
		int ancho = tr.getWidth(mensaje);
		ctx.getMatrices().push();
		ctx.getMatrices().translate(w / 2.0F, y, 0.0F);
		ctx.getMatrices().scale(esc, esc, 1.0F);
		int alfa = Math.max(4, Math.round(a * 255.0F));
		ctx.drawTextWithShadow(tr, mensaje, -ancho / 2, 0, alfa << 24 | 0xFF2A2A);
		ctx.getMatrices().pop();
	}

	private static float lim(float x) {
		return Math.max(0.0F, Math.min(1.0F, x));
	}
}
