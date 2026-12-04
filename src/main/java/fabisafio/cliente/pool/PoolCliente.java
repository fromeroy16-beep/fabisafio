package fabisafio.cliente.pool;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.pool.PoolBloque;
import fabisafio.pool.PoolMedidas;
import fabisafio.pool.PoolRed;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Lo del pool que vive en el cliente: paquetes, estado de la partida, controles del tiro y la pantalla. */
public final class PoolCliente {
	static final Map<BlockPos, MesaCli> MESAS = new HashMap<>();

	// la partida en la que estoy (la mesa más reciente que me habló)
	static BlockPos pos;
	static JsonObject est = new JsonObject();
	static long estT;
	static int fase;
	static int yo = -1;
	static int turno;
	static boolean tiroServidor;
	static boolean mov;
	static int restan;
	static long apuesta;
	static long pozo;
	static long premio;
	static String n0 = "";
	static String n1 = "";
	static String msg = "";
	static String aviso = "";
	static long avisoHasta;
	static int fieltro;
	static int[] lisas = new int[0];
	static int[] rayadas = new int[0];
	static boolean negra = true;

	// controles
	static long espera;
	private static boolean izqPrev;
	private static boolean puedePrev;

	private PoolCliente() {
	}

	public static void registrar() {
		net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(fabisafio.pool.Pool.BE, PoolRender::new);
		ClientPlayNetworking.registerGlobalReceiver(PoolRed.BolasS2C.ID, (p, ctx) -> recibirBolas(p));
		ClientPlayNetworking.registerGlobalReceiver(PoolRed.EstadoS2C.ID, (p, ctx) -> recibirEstado(p));
		ClientTickEvents.START_CLIENT_TICK.register(PoolCliente::tick);
		HudRenderCallback.EVENT.register((ctx, t) -> PoolHud.dibujar(ctx));
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reiniciar());
	}

	static void reiniciar() {
		MESAS.clear();
		pos = null;
		est = new JsonObject();
		fase = 0;
		yo = -1;
		PoolCamara.salir();
	}

	static MesaCli mesa(BlockPos p) {
		return MESAS.computeIfAbsent(p.toImmutable(), k -> new MesaCli());
	}

	private static void recibirBolas(PoolRed.BolasS2C p) {
		mesa(p.pos()).recibir(p, System.currentTimeMillis());
	}

	private static void recibirEstado(PoolRed.EstadoS2C p) {
		MinecraftClient c = MinecraftClient.getInstance();
		JsonObject o;
		try {
			o = JsonParser.parseString(p.json()).getAsJsonObject();
		} catch (RuntimeException e) {
			return;
		}
		int faseAntes = fase;
		pos = p.pos();
		est = o;
		estT = System.currentTimeMillis();
		fase = num(o, "fase");
		yo = num(o, "yo");
		turno = num(o, "turno");
		tiroServidor = bool(o, "tiro");
		mov = bool(o, "mov");
		restan = num(o, "restan");
		apuesta = lng(o, "apuesta");
		pozo = lng(o, "pozo");
		premio = lng(o, "premio");
		n0 = txt(o, "n0");
		n1 = txt(o, "n1");
		msg = txt(o, "msg");
		fieltro = num(o, "fieltro");
		lisas = lista(o, "b0");
		rayadas = lista(o, "b1");
		negra = bool(o, "negra");
		String av = txt(o, "aviso");
		if (!av.isEmpty()) {
			aviso = av;
			avisoHasta = System.currentTimeMillis() + 4500L;
		}
		boolean juego = fase == 2 && yo >= 0;
		if (juego && (p.abrir() || faseAntes != 2) && !PoolCamara.activo()) {
			if (c.currentScreen instanceof PantallaPool) {
				c.setScreen(null);
			}
			if (c.currentScreen == null) {
				PoolCamara.entrar(pos);
			}
		} else if (p.abrir() && !juego && c.currentScreen == null) {
			c.setScreen(new PantallaPool(pos));
		} else if (fase == 3 && faseAntes != 3 && yo >= 0) {
			PoolCamara.salir();
			if (c.currentScreen == null || c.currentScreen instanceof PantallaPool) {
				c.setScreen(new PantallaPool(pos));
			}
		}
		if (!juego && PoolCamara.activo()) {
			PoolCamara.salir();
		}
	}

	static boolean puedeTirar() {
		MesaCli m = pos == null ? null : MESAS.get(pos);
		return fase == 2 && yo >= 0 && yo == turno && tiroServidor && System.currentTimeMillis() > espera && (m == null || !m.mov);
	}

	/** Segundos que le quedan al turno, contando desde que llegó el estado. */
	static int restanAhora() {
		return Math.max(0, restan - (int) ((System.currentTimeMillis() - estT) / 1000L));
	}

	static void tick(MinecraftClient c) {
		if (!PoolCamara.activo()) {
			izqPrev = false;
			puedePrev = false;
			return;
		}
		if (c.player == null || c.world == null || pos == null) {
			PoolCamara.salir();
			return;
		}
		BlockState s = c.world.getBlockState(pos);
		if (!(s.getBlock() instanceof PoolBloque) || fase != 2) {
			PoolCamara.salir();
			return;
		}
		Vec3d centro = PoolBloque.mundo(pos, s, 0.0, 0.9, 0.0);
		if (c.player.squaredDistanceTo(centro) > 24.0 * 24.0) {
			PoolCamara.salir();
			return;
		}
		c.options.forwardKey.setPressed(false);
		c.options.backKey.setPressed(false);
		c.options.leftKey.setPressed(false);
		c.options.rightKey.setPressed(false);
		c.options.jumpKey.setPressed(false);
		c.options.sprintKey.setPressed(false);
		while (c.options.inventoryKey.wasPressed()) {
			if (c.currentScreen == null) {
				c.setScreen(new PantallaPool(pos));
			}
		}
		while (c.options.swapHandsKey.wasPressed() || c.options.dropKey.wasPressed()) {
			// nada: no se cambia ni se tira nada mientras se juega
		}
		boolean libre = c.currentScreen == null;
		boolean puede = puedeTirar();
		if (puede && !puedePrev) {
			PoolCamara.modoTiro();
		} else if (!puede && PoolCamara.modo() == PoolCamara.TIRO) {
			PoolCamara.modoLibre();
		}
		puedePrev = puede;
		boolean der = libre && c.options.useKey.isPressed();
		boolean izq = libre && c.options.attackKey.isPressed();
		PoolCamara.fino = c.options.sneakKey.isPressed();
		if (izq && !izqPrev) {
			if (PoolCamara.modo() == PoolCamara.TIRO) {
				PoolCamara.modoLibre();
			} else if (puede) {
				PoolCamara.modoTiro();
			}
		}
		izqPrev = izq;
		if (PoolCamara.modo() == PoolCamara.TIRO && puede) {
			if (der) {
				PoolCamara.cargar(0.05F / 1.4F);
			} else if (PoolCamara.carga > 0.0F) {
				float f = PoolCamara.carga;
				PoolCamara.carga = 0.0F;
				if (f > 0.03F) {
					disparar(f);
				}
			}
		} else {
			PoolCamara.carga = 0.0F;
		}
	}

	private static void disparar(float fuerza) {
		if (pos == null) {
			return;
		}
		ClientPlayNetworking.send(new PoolRed.TiroC2S(pos, PoolCamara.aim, Math.min(1.0F, fuerza)));
		espera = System.currentTimeMillis() + 1600L;
		MesaCli m = MESAS.get(pos);
		if (m != null) {
			m.golpeT = System.currentTimeMillis();
			m.golpeAim = PoolCamara.aim;
			m.golpeF = fuerza;
		}
		PoolCamara.modoLibre();
	}

	static void accion(String a) {
		if (pos != null) {
			ClientPlayNetworking.send(new PoolRed.AccionC2S(pos, a));
		}
	}

	// ---- lectura del JSON ----

	static int num(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : 0;
	}

	static long lng(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsLong() : 0L;
	}

	static boolean bool(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
	}

	static String txt(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
	}

	private static int[] lista(JsonObject o, String k) {
		if (!o.has(k) || !o.get(k).isJsonArray()) {
			return new int[0];
		}
		JsonArray a = o.getAsJsonArray(k);
		int[] r = new int[a.size()];
		for (int i = 0; i < r.length; i++) {
			r[i] = a.get(i).getAsInt();
		}
		return r;
	}

	/** El nombre del jugador i (0 o 1). */
	static String nombre(int i) {
		return i == 0 ? n0 : n1;
	}

	static double r() {
		return PoolMedidas.R;
	}
}
