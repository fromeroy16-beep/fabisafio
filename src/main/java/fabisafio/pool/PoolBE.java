package fabisafio.pool;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fabisafio.economia.Cuenta;
import fabisafio.economia.Pago;
import fabisafio.economia.Saldos;
import fabisafio.Fabisafio;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * La mesa de pool (el bloque de arriba a la izquierda de las ocho piezas): guarda las bolas, el reto, la apuesta en
 * custodia, los turnos y las reglas. Todo se decide aquí; el cliente solo dibuja lo que llega y manda el tiro.
 */
public class PoolBE extends BlockEntity {
	public static final int LIBRE = 0;
	public static final int RETO = 1;
	public static final int JUEGO = 2;
	public static final int FIN = 3;
	private static final Gson GSON = new Gson();
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final Set<PoolBE> ACTIVAS = ConcurrentHashMap.newKeySet();
	private static final double DISTANCIA2 = 20.0 * 20.0;
	private static final int N = PoolMedidas.N;

	// lo que ve el cliente
	public final float[] bx = new float[N];
	public final float[] bz = new float[N];
	public int vivas = 0xFFFF;
	public int fieltro;
	public int fase;

	private final PoolFisica fis = new PoolFisica();
	private final UUID[] jug = new UUID[2];
	private final String[] nombre = {"", ""};
	private final long[] apuesta = new long[2];
	private final boolean[] fisico = new boolean[2];
	private final int[] ociosos = new int[2];
	private final int[] ausencia = new int[2];
	private final Map<UUID, Boolean> modo = new HashMap<>();
	private final Map<UUID, String> avisos = new HashMap<>();
	private int turno;
	private int tiempo;
	private int reto;
	private int finTicks;
	private int golpePend = -1;
	private float golpeAim;
	private float golpeFuerza;
	private int antesPropias;
	private boolean saque;
	/** Partida de práctica de un operador: juega contra sí mismo, sin apuesta. */
	private boolean practica;
	private long pozo;
	private long premioFin;
	private String msg = "";
	private int ganador = -1;

	public PoolBE(BlockPos pos, BlockState estado) {
		super(Pool.BE, pos, estado);
		fis.colocar();
		copiar();
	}

	// ---- guardado y sincronía ----

	@Override
	protected void writeNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(t, registros);
		t.putInt("Fieltro", fieltro);
		int[] a = new int[N];
		int[] b = new int[N];
		for (int i = 0; i < N; i++) {
			a[i] = Float.floatToIntBits(bx[i]);
			b[i] = Float.floatToIntBits(bz[i]);
		}
		t.putIntArray("Bx", a);
		t.putIntArray("Bz", b);
		t.putInt("Vivas", vivas);
	}

	@Override
	protected void readNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(t, registros);
		fieltro = Math.max(0, Math.min(3, t.getInt("Fieltro")));
		int[] a = t.getIntArray("Bx");
		int[] b = t.getIntArray("Bz");
		if (a.length == N && b.length == N) {
			for (int i = 0; i < N; i++) {
				bx[i] = Float.intBitsToFloat(a[i]);
				bz[i] = Float.intBitsToFloat(b[i]);
			}
			vivas = t.getInt("Vivas");
			fis.cargar(bx, bz, vivas);
		}
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registros) {
		return createNbt(registros);
	}

	private void copiar() {
		int m = 0;
		for (int i = 0; i < N; i++) {
			bx[i] = (float) fis.x[i];
			bz[i] = (float) fis.z[i];
			if (fis.viva[i]) {
				m |= 1 << i;
			}
		}
		vivas = m;
	}

	/** Guarda y avisa a los clientes que cargan la mesa más tarde (las bolas en reposo). */
	private void guardar() {
		markDirty();
		if (world != null) {
			BlockState s = getCachedState();
			world.updateListeners(pos, s, s, Block.NOTIFY_LISTENERS);
		}
	}

	@Override
	public void markRemoved() {
		super.markRemoved();
		ACTIVAS.remove(this);
		if (world instanceof ServerWorld && fase != LIBRE) {
			try {
				cancelar("La mesa se descargó o se quitó: se devolvieron las apuestas.", false);
			} catch (RuntimeException e) {
				Fabisafio.LOG.error("No se pudieron devolver las apuestas de una mesa de pool", e);
			}
		}
	}

	// ---- utilidades ----

	private ServerWorld mundo() {
		return world instanceof ServerWorld w ? w : null;
	}

	private MinecraftServer servidor() {
		return world.getServer();
	}

	private Vec3d centro() {
		return PoolBloque.mundo(pos, getCachedState(), 0.0, 0.0, 0.0);
	}

	private int indice(UUID id) {
		if (practica && id.equals(jug[0])) {
			return turno;
		}
		for (int i = 0; i < 2; i++) {
			if (id.equals(jug[i])) {
				return i;
			}
		}
		return -1;
	}

	private ServerPlayerEntity jugador(int i) {
		return jug[i] == null ? null : servidor().getPlayerManager().getPlayer(jug[i]);
	}

	private boolean modoDe(ServerPlayerEntity p) {
		int i = indice(p.getUuid());
		if (i >= 0 && fase != LIBRE) {
			return fisico[i];
		}
		return modo.computeIfAbsent(p.getUuid(), k -> Pago.monedaEnMano(p));
	}

	private void aviso(ServerPlayerEntity p, String texto) {
		avisos.put(p.getUuid(), texto);
	}

	private static long comisionDe(long pozo) {
		int pct = ArchivoPool.get().comision;
		return pct <= 0 ? 0L : Math.max(1L, pozo * pct / 100L);
	}

	private int vivasDeTipo(int tipo) {
		int n = 0;
		for (int i = 1; i < N; i++) {
			if (fis.viva[i] && PoolMedidas.tipo(i) == tipo) {
				n++;
			}
		}
		return n;
	}

	private int turnoTicks() {
		return ArchivoPool.get().turnoSegundos * 20;
	}

	private void cerca(Text texto) {
		ServerWorld w = mundo();
		if (w != null) {
			for (ServerPlayerEntity q : PlayerLookup.around(w, centro(), 24.0)) {
				q.sendMessage(texto, false);
			}
		}
	}

	private void barra(int i, String texto, Formatting color) {
		ServerPlayerEntity p = jugador(i);
		if (p != null) {
			p.sendMessage(Text.literal(texto).formatted(color), true);
		}
	}

	// ---- plata ----

	private boolean cobrar(ServerPlayerEntity p, long monto, boolean fisica) {
		boolean ok = fisica ? Pago.enInventario(p) >= monto && Pago.cobrar(p, monto) : Cuenta.restar(p, monto);
		if (!ok) {
			aviso(p, fisica ? "No te alcanzan las monedas" : "Saldo insuficiente");
			return false;
		}
		Saldos.get(servidor()).sumarPendiente(p.getUuid(), monto);
		return true;
	}

	private void pagarA(int i, long monto) {
		if (monto <= 0L || jug[i] == null) {
			return;
		}
		ServerPlayerEntity p = jugador(i);
		if (fisico[i] && p != null && !p.isDisconnected()) {
			Pago.dar(p, monto);
		} else if (!Cuenta.sumar(servidor(), jug[i], monto) && p != null) {
			Pago.dar(p, monto);
		}
	}

	private void devolver(int i) {
		if (jug[i] == null || apuesta[i] <= 0L) {
			return;
		}
		Saldos.get(servidor()).sumarPendiente(jug[i], -apuesta[i]);
		pagarA(i, apuesta[i]);
		apuesta[i] = 0L;
	}

	private static synchronized void anotar(String quien, long puso, long recibio) {
		java.nio.file.Path ruta = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("fabisafio_apuestas.log");
		String linea = LocalDateTime.now().format(HORA) + " | " + quien + " | pool | puso " + puso + " | recibió " + recibio + " | "
			+ (recibio - puso >= 0 ? "+" : "") + (recibio - puso) + System.lineSeparator();
		try {
			Files.writeString(ruta, linea, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo escribir {}", ruta, e);
		}
	}

	// ---- lo que llega del jugador ----

	/** Alguien tocó la mesa: se le manda el estado; el cliente decide si es para tirar o para ver la pantalla. */
	public void usar(ServerPlayerEntity p) {
		enviarEstado(p, true);
	}

	public void accion(ServerPlayerEntity p, String a) {
		if (mundo() == null || a == null || p.squaredDistanceTo(centro()) > DISTANCIA2) {
			return;
		}
		int yo = indice(p.getUuid());
		if (a.equals("modo")) {
			if (fase == LIBRE || (fase == RETO && yo < 0)) {
				modo.put(p.getUuid(), !modoDe(p));
			} else {
				aviso(p, "No se puede cambiar ahora");
			}
		} else if (a.startsWith("retar:")) {
			long monto = monto(a.substring(6));
			if (monto > 0L) {
				retar(p, monto);
			}
		} else if (a.equals("practica")) {
			if (p.hasPermissionLevel(2) && fase == LIBRE) {
				empezarPractica(p);
			}
		} else if (a.equals("aceptar")) {
			aceptar(p);
		} else if (a.equals("cancelar")) {
			if (fase == RETO && yo == 0) {
				cancelar("Reto cancelado: se devolvió tu apuesta.", true);
			}
		} else if (a.equals("abandonar")) {
			if (fase == JUEGO && yo >= 0) {
				terminar(1 - yo, nombre[yo] + " abandonó");
			}
		} else if (a.equals("reiniciar")) {
			if (p.hasPermissionLevel(2) && fase != LIBRE) {
				cancelar("Un operador reinició la mesa: se devolvieron las apuestas.", true);
			}
		} else if (a.startsWith("fieltro:")) {
			if (p.hasPermissionLevel(2)) {
				long v = monto(a.substring(8));
				if (v >= 0L && v <= 3L) {
					fieltro = (int) v;
					guardar();
				}
			}
		}
		enviarEstado(p, false);
	}

	private static long monto(String s) {
		if (s == null || s.isEmpty() || s.length() > 9) {
			return -1L;
		}
		for (int i = 0; i < s.length(); i++) {
			if (s.charAt(i) < '0' || s.charAt(i) > '9') {
				return -1L;
			}
		}
		return Long.parseLong(s);
	}

	private void retar(ServerPlayerEntity p, long monto) {
		ConfigPool c = ArchivoPool.get();
		if (fase != LIBRE) {
			aviso(p, "La mesa está ocupada");
			return;
		}
		if (monto < c.apuestaMin) {
			aviso(p, "Apuesta mínima: " + c.apuestaMin);
			return;
		}
		if (monto > c.apuestaMax) {
			aviso(p, "Apuesta máxima: " + c.apuestaMax);
			return;
		}
		boolean f = modoDe(p);
		if (!cobrar(p, monto, f)) {
			return;
		}
		fase = RETO;
		jug[0] = p.getUuid();
		nombre[0] = p.getName().getString();
		fisico[0] = f;
		apuesta[0] = monto;
		jug[1] = null;
		nombre[1] = "";
		apuesta[1] = 0L;
		pozo = monto;
		reto = c.retoSegundos * 20;
		ganador = -1;
		msg = nombre[0] + " espera rival";
		ACTIVAS.add(this);
		cerca(Text.literal(nombre[0] + " reta a una partida de pool por " + monto + " fabitas. Toca la mesa para aceptar.").formatted(Formatting.GOLD));
		enviarATodos();
	}

	/** Un operador prueba la mesa solo: tira por los dos lados y no se cobra ni se paga nada. */
	private void empezarPractica(ServerPlayerEntity p) {
		practica = true;
		jug[0] = p.getUuid();
		jug[1] = p.getUuid();
		nombre[0] = p.getName().getString();
		nombre[1] = nombre[0] + " (2)";
		fisico[0] = false;
		fisico[1] = false;
		apuesta[0] = 0L;
		apuesta[1] = 0L;
		pozo = 0L;
		ACTIVAS.add(this);
		iniciar();
	}

	private void aceptar(ServerPlayerEntity p) {
		if (fase != RETO || p.getUuid().equals(jug[0])) {
			return;
		}
		boolean f = modoDe(p);
		if (!cobrar(p, apuesta[0], f)) {
			return;
		}
		jug[1] = p.getUuid();
		nombre[1] = p.getName().getString();
		fisico[1] = f;
		apuesta[1] = apuesta[0];
		pozo = apuesta[0] * 2L;
		iniciar();
	}

	private void iniciar() {
		fase = JUEGO;
		fis.colocar();
		copiar();
		turno = 0;
		tiempo = turnoTicks();
		ociosos[0] = 0;
		ociosos[1] = 0;
		ausencia[0] = 0;
		ausencia[1] = 0;
		golpePend = -1;
		saque = true;
		ganador = -1;
		msg = "Empieza " + nombre[0] + " (lisas). " + nombre[1] + " lleva las rayadas";
		if (practica) {
			msg = "Práctica sin apuesta: tiras por los dos. Empiezan las lisas";
		} else {
			cerca(Text.literal("Pool: " + nombre[0] + " contra " + nombre[1] + " por " + pozo + " fabitas. " + nombre[0] + " saca.").formatted(Formatting.GOLD));
		}
		guardar();
		enviarBolas(false, 0.0F, 0.0F);
		enviarATodos();
		barra(0, "Tu turno: toca la mesa para tirar", Formatting.GREEN);
	}

	/** El jugador tira: se valida todo y la blanca sale unos ticks después (mientras el taco golpea). */
	public void tiro(ServerPlayerEntity p, float aim, float fuerza) {
		int yo = indice(p.getUuid());
		if (fase != JUEGO || yo < 0 || yo != turno || fis.mov || golpePend >= 0 || p.squaredDistanceTo(centro()) > DISTANCIA2) {
			return;
		}
		if (Float.isNaN(aim) || Float.isInfinite(aim) || Float.isNaN(fuerza) || Float.isInfinite(fuerza) || fuerza < 0.02F) {
			return;
		}
		golpeAim = aim;
		golpeFuerza = Math.min(1.0F, fuerza);
		golpePend = 3;
		ociosos[yo] = 0;
		antesPropias = vivasDeTipo(yo == 0 ? 1 : 2);
		enviarBolas(false, golpeAim, golpeFuerza);
		enviarATodos();
	}

	// ---- cada tick ----

	public void tick() {
		ServerWorld w = mundo();
		if (w == null) {
			return;
		}
		if (fase == RETO) {
			if (--reto <= 0) {
				cancelar("El reto venció: se devolvió tu apuesta.", true);
				return;
			}
		} else if (fase == FIN) {
			if (--finTicks <= 0) {
				volverLibre();
			}
			return;
		} else if (fase == JUEGO) {
			tickJuego(w);
		}
		if (fase != LIBRE && w.getTime() % 20L == 0L) {
			presencia();
		}
	}

	private void tickJuego(ServerWorld w) {
		if (golpePend > 0) {
			if (--golpePend == 0) {
				golpePend = -1;
				fis.lanzar(golpeAim, golpeFuerza);
				sonar(w, 3, fis.x[0], fis.z[0], 1.0);
			}
			return;
		}
		if (fis.mov) {
			fis.tick();
			sonidos(w);
			copiar();
			enviarBolas(fis.mov, 0.0F, 0.0F);
			if (!fis.mov) {
				guardar();
				resolverTiro();
			}
			return;
		}
		if (--tiempo <= 0) {
			agotado();
		}
	}

	private void sonidos(ServerWorld w) {
		int n = 0;
		for (double[] e : fis.eventos) {
			if (n++ >= 6) {
				break;
			}
			sonar(w, (int) e[0], e[1], e[2], e[3]);
		}
		fis.eventos.clear();
	}

	private void sonar(ServerWorld w, int tipo, double lx, double lz, double fuerza) {
		SoundEvent ev = switch (tipo) {
			case 0 -> Pool.SONIDO_BOLA;
			case 1 -> Pool.SONIDO_BANDA;
			case 2 -> Pool.SONIDO_TRONERA;
			default -> Pool.SONIDO_TACO;
		};
		Vec3d m = PoolBloque.mundo(pos, getCachedState(), lx, PoolMedidas.Y_PANO, lz);
		w.playSound(null, m.x, m.y, m.z, ev, SoundCategory.BLOCKS, (float) (0.3 + 0.7 * fuerza), 0.92F + w.random.nextFloat() * 0.16F);
	}

	private void resolverTiro() {
		int yo = turno;
		int rival = 1 - yo;
		int mio = yo == 0 ? 1 : 2;
		int suyo = rival == 0 ? 1 : 2;
		List<Integer> emb = new ArrayList<>(fis.embocadas);
		boolean blanca = emb.contains(0);
		boolean ocho = emb.contains(8);
		int propias = 0;
		for (int b : emb) {
			if (PoolMedidas.tipo(b) == mio) {
				propias++;
			}
		}
		int quedan = vivasDeTipo(mio);
		boolean debeOcho = antesPropias == 0;
		boolean falta = blanca;
		String motivo = blanca ? "la blanca cayó" : "";
		int pc = fis.primerContacto;
		if (!falta && !saque) {
			if (pc < 0) {
				falta = true;
				motivo = "no tocó ninguna bola";
			} else {
				int t = PoolMedidas.tipo(pc);
				if (debeOcho ? t != 3 : t != mio) {
					falta = true;
					motivo = "tocó primero una bola que no era la suya";
				}
			}
		} else if (!falta && pc < 0) {
			falta = true;
			motivo = "no tocó ninguna bola";
		}
		saque = false;
		if (ocho) {
			if (quedan == 0 && !falta) {
				terminar(yo, nombre[yo] + " embocó la negra");
			} else {
				terminar(rival, nombre[yo] + " embocó la negra antes de tiempo");
			}
			return;
		}
		if (blanca) {
			fis.reponerBlanca();
		}
		String texto;
		if (falta) {
			texto = "Falta de " + nombre[yo] + ": " + motivo + ". Juega " + nombre[rival];
			turno = rival;
		} else if (propias > 0) {
			texto = nombre[yo] + " embocó " + propias + (propias == 1 ? " bola" : " bolas") + " y sigue";
		} else {
			texto = nombre[yo] + " no embocó ninguna. Juega " + nombre[rival];
			turno = rival;
		}
		msg = texto;
		tiempo = turnoTicks();
		copiar();
		guardar();
		enviarBolas(false, 0.0F, 0.0F);
		enviarATodos();
		barra(turno, "Tu turno: toca la mesa para tirar", Formatting.GREEN);
		barra(1 - turno, texto, Formatting.GRAY);
	}

	private void agotado() {
		int yo = turno;
		ociosos[yo]++;
		if (ociosos[yo] >= 2) {
			terminar(1 - yo, nombre[yo] + " no tiró a tiempo");
			return;
		}
		turno = 1 - yo;
		tiempo = turnoTicks();
		msg = nombre[yo] + " se pasó de tiempo. Juega " + nombre[turno];
		enviarATodos();
		barra(turno, "Tu turno: toca la mesa para tirar", Formatting.GREEN);
		barra(yo, "Te pasaste de tiempo. Si pasa otra vez, pierdes", Formatting.RED);
	}

	/** Una vez por segundo: el que se desconectó o se fue lejos mucho rato pierde (o se cancela el reto). */
	private void presencia() {
		int hasta = fase == RETO ? 1 : 2;
		for (int i = 0; i < hasta; i++) {
			if (jug[i] == null) {
				continue;
			}
			ServerPlayerEntity p = jugador(i);
			if (p == null) {
				perdio(i, nombre[i] + " se desconectó");
				return;
			}
			boolean lejos = p.getWorld() != world || p.squaredDistanceTo(centro()) > 48.0 * 48.0;
			ausencia[i] = lejos ? ausencia[i] + 1 : 0;
			if (ausencia[i] >= 30) {
				perdio(i, nombre[i] + " se fue de la mesa");
				return;
			}
		}
	}

	private void perdio(int i, String motivo) {
		if (fase == JUEGO) {
			terminar(1 - i, motivo);
		} else if (fase == RETO) {
			cancelar("Reto cancelado (" + motivo + "): se devolvió la apuesta.", true);
		}
	}

	/** Un jugador se desconectó. */
	static void alDesconectar(UUID id) {
		for (PoolBE be : new ArrayList<>(ACTIVAS)) {
			int i = be.indice(id);
			if (i >= 0 && be.mundo() != null) {
				be.perdio(i, be.nombre[i] + " se desconectó");
			}
		}
	}

	// ---- final de la partida ----

	private void terminar(int gan, String motivo) {
		if (fase != JUEGO) {
			return;
		}
		fase = FIN;
		ganador = gan;
		finTicks = 120;
		golpePend = -1;
		fis.mov = false;
		long premio = practica ? 0L : pozo - comisionDe(pozo);
		premioFin = premio;
		for (int i = 0; i < 2; i++) {
			if (jug[i] != null && apuesta[i] > 0L) {
				Saldos.get(servidor()).sumarPendiente(jug[i], -apuesta[i]);
				anotar(nombre[i], apuesta[i], i == gan ? premio : 0L);
			}
		}
		pagarA(gan, premio);
		if (practica) {
			msg = "Fin de la práctica (" + motivo + ")";
		} else {
			msg = nombre[gan] + " gana " + premio + " fabitas (" + motivo + ")";
			cerca(Text.literal("Pool: " + msg).formatted(Formatting.GOLD));
		}
		copiar();
		guardar();
		enviarBolas(false, 0.0F, 0.0F);
		enviarATodos();
	}

	private void volverLibre() {
		UUID a = jug[0];
		UUID b = jug[1];
		fase = LIBRE;
		practica = false;
		jug[0] = null;
		jug[1] = null;
		nombre[0] = "";
		nombre[1] = "";
		apuesta[0] = 0L;
		apuesta[1] = 0L;
		pozo = 0L;
		premioFin = 0L;
		ganador = -1;
		msg = "";
		fis.colocar();
		copiar();
		guardar();
		enviarBolas(false, 0.0F, 0.0F);
		ACTIVAS.remove(this);
		for (UUID id : new UUID[] {a, b}) {
			ServerPlayerEntity p = id == null ? null : servidor().getPlayerManager().getPlayer(id);
			if (p != null) {
				enviarEstado(p, false);
			}
		}
	}

	/** Devuelve lo apostado a quien lo puso y deja la mesa libre. */
	private void cancelar(String texto, boolean persistir) {
		if (fase == LIBRE) {
			return;
		}
		UUID a = jug[0];
		UUID b = jug[1];
		boolean pagado = fase == FIN;
		if (!pagado) {
			for (int i = 0; i < 2; i++) {
				devolver(i);
			}
		}
		for (UUID id : new UUID[] {a, b}) {
			ServerPlayerEntity p = id == null || pagado ? null : servidor().getPlayerManager().getPlayer(id);
			if (p != null) {
				p.sendMessage(Text.literal(texto).formatted(Formatting.YELLOW), false);
			}
		}
		fase = LIBRE;
		practica = false;
		jug[0] = null;
		jug[1] = null;
		nombre[0] = "";
		nombre[1] = "";
		pozo = 0L;
		ganador = -1;
		msg = "";
		golpePend = -1;
		ACTIVAS.remove(this);
		if (persistir) {
			fis.colocar();
			copiar();
			guardar();
			enviarBolas(false, 0.0F, 0.0F);
			for (UUID id : new UUID[] {a, b}) {
				ServerPlayerEntity p = id == null ? null : servidor().getPlayerManager().getPlayer(id);
				if (p != null) {
					enviarEstado(p, false);
				}
			}
		}
	}

	// ---- hacia los clientes ----

	private void enviarBolas(boolean mov, float aim, float fuerza) {
		ServerWorld w = mundo();
		if (w == null) {
			return;
		}
		PoolRed.BolasS2C paquete = new PoolRed.BolasS2C(pos, mov, vivas, bx.clone(), bz.clone(), aim, fuerza);
		for (ServerPlayerEntity q : PlayerLookup.around(w, centro(), 80.0)) {
			if (ServerPlayNetworking.canSend(q, PoolRed.BolasS2C.ID)) {
				ServerPlayNetworking.send(q, paquete);
			}
		}
	}

	private void enviarATodos() {
		for (int i = 0; i < 2; i++) {
			ServerPlayerEntity p = jugador(i);
			if (p != null) {
				enviarEstado(p, false);
			}
		}
	}

	private JsonArray lista(int tipo) {
		JsonArray a = new JsonArray();
		for (int i = 1; i < N; i++) {
			if (fis.viva[i] && PoolMedidas.tipo(i) == tipo) {
				a.add(i);
			}
		}
		return a;
	}

	private void enviarEstado(ServerPlayerEntity p, boolean abrir) {
		if (!ServerPlayNetworking.canSend(p, PoolRed.EstadoS2C.ID)) {
			return;
		}
		ConfigPool c = ArchivoPool.get();
		int yo = indice(p.getUuid());
		JsonObject o = new JsonObject();
		o.addProperty("fase", fase);
		o.addProperty("yo", fase == LIBRE ? -1 : yo);
		o.addProperty("turno", turno);
		o.addProperty("mov", fis.mov || golpePend >= 0);
		o.addProperty("n0", nombre[0]);
		o.addProperty("n1", nombre[1]);
		o.addProperty("apuesta", apuesta[0]);
		o.addProperty("pozo", pozo);
		o.addProperty("premio", fase == FIN ? premioFin : pozo - comisionDe(pozo));
		o.addProperty("comision", c.comision);
		o.addProperty("min", c.apuestaMin);
		o.addProperty("max", c.apuestaMax);
		o.addProperty("saldo", Cuenta.saldo(p));
		o.addProperty("monedas", Pago.enInventario(p));
		o.addProperty("fisico", modoDe(p));
		o.addProperty("op", p.hasPermissionLevel(2));
		o.addProperty("restan", fase == RETO ? reto / 20 : tiempo / 20);
		o.addProperty("msg", msg);
		o.addProperty("ganador", ganador);
		o.addProperty("fieltro", fieltro);
		String av = avisos.remove(p.getUuid());
		o.addProperty("aviso", av == null ? "" : av);
		o.addProperty("tiro", fase == JUEGO && yo >= 0 && yo == turno && !fis.mov && golpePend < 0);
		o.add("b0", lista(1));
		o.add("b1", lista(2));
		o.addProperty("negra", fis.viva[8]);
		ServerPlayNetworking.send(p, new PoolRed.EstadoS2C(pos, abrir, GSON.toJson(o)));
	}
}
