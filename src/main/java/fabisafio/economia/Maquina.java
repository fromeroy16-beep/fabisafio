package fabisafio.economia;

import fabisafio.Fabisafio;
import fabisafio.economia.casino.ArchivoCasino;
import fabisafio.economia.casino.ConfigTragamonedas;
import fabisafio.economia.epica.Epica;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Lo que decide el tragamonedas: cobra, sortea los rodillos y paga. Todo en el servidor. */
public final class Maquina {
	/** Desde cuántas fabitas ganadas se avisa a todo el servidor. */
	public static final long ANUNCIO_DESDE = 100L;
	/** Lo más que suelta la bandeja en monedas de una vez (9 pilas); el resto va al saldo. */
	public static final long MAX_MONEDAS = 576L;

	private Maquina() {
	}

	/** Un jugador tira de la palanca. */
	public static void jugar(ServerPlayerEntity jugador, ServerWorld level, TragamonedasBE be) {
		if (be.ocupada(level)) {
			return;
		}
		if (be.nivel() > 0 && !Epica.tienePase(jugador)) {
			jugador.sendMessage(Text.literal("Necesitas un pase épico").formatted(Formatting.RED), true);
			return;
		}
		ConfigTragamonedas cfg = ArchivoCasino.get(be.nivel());
		// con una moneda en la mano se paga con monedas; si no, con el saldo
		boolean fisico = Pago.monedaEnMano(jugador);
		long tiene = fisico ? Pago.enInventario(jugador) : Cuenta.saldo(jugador);
		if (tiene < cfg.cobro) {
			jugador.sendMessage(Text.literal(fisico ? "No te alcanzan las fabitas" : "Saldo insuficiente").formatted(Formatting.RED), true);
			return;
		}
		// primero se sortea y se deja la máquina girando; recién entonces se cobra (así nunca se cobra sin girar)
		be.jugador = jugador.getUuid();
		be.pagoFisico = fisico;
		girar(level, be, cfg);
		if (fisico) {
			Pago.cobrar(jugador, cfg.cobro);
		} else {
			Cuenta.restar(jugador, cfg.cobro);
		}
	}

	private static void girar(ServerWorld level, TragamonedasBE be, ConfigTragamonedas cfg) {
		be.previo = be.resultado.clone();
		ponerCaras(be, cfg);
		List<ConfigTragamonedas.Simbolo> simbolos = cfg.simbolos;
		int total = 0;
		for (ConfigTragamonedas.Simbolo s : simbolos) {
			total += Math.max(0, s.peso);
		}
		for (int r = 0; r < TragamonedasBE.RODILLOS; r++) {
			int idx = 0;
			if (total > 0) {
				int tirada = level.random.nextInt(total);
				for (int i = 0; i < simbolos.size(); i++) {
					tirada -= Math.max(0, simbolos.get(i).peso);
					if (tirada < 0) {
						idx = i;
						break;
					}
				}
			} else {
				idx = level.random.nextInt(simbolos.size());
			}
			// el rodillo tiene 8 caras que repiten los símbolos: se elige al azar una cara de ese símbolo
			List<Integer> candidatas = new ArrayList<>();
			for (int f = idx; f < TragamonedasBE.CARAS; f += simbolos.size()) {
				candidatas.add(f);
			}
			be.resultado[r] = candidatas.get(level.random.nextInt(candidatas.size()));
		}
		if (cfg.casa > 0 && simbolos.size() >= 3 && level.random.nextInt(100) < cfg.casa) {
			sinPremio(level, be, simbolos.size());
		}
		be.duracion = TragamonedasBE.DURACION.clone();
		be.inicio = level.getTime();
		be.pagoPendiente = true;
		be.iniciado = true;
		be.sincronizar();
		level.playSound(null, be.getPos(), Tragamonedas.SONIDO_PALANCA, SoundCategory.BLOCKS, 1.0F, 1.0F);
		be.sonidoGiroPendiente = true;
	}

	/** La casa se queda esta tirada: si salió una repetición, se cambian rodillos para que las tres caras sean distintas. */
	private static void sinPremio(ServerWorld level, TragamonedasBE be, int n) {
		int[] s = new int[3];
		for (int r = 0; r < 3; r++) {
			s[r] = be.resultado[r] % n;
		}
		for (int r = 1; r < 3; r++) {
			int a = s[(r + 1) % 3];
			int b = s[(r + 2) % 3];
			if (s[r] != a && s[r] != b) {
				continue;
			}
			List<Integer> libres = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				if (i != a && i != b) {
					libres.add(i);
				}
			}
			int nuevo = libres.get(level.random.nextInt(libres.size()));
			List<Integer> caras = new ArrayList<>();
			for (int f = nuevo; f < TragamonedasBE.CARAS; f += n) {
				caras.add(f);
			}
			s[r] = nuevo;
			be.resultado[r] = caras.get(level.random.nextInt(caras.size()));
		}
	}

	private static void ponerCaras(TragamonedasBE be, ConfigTragamonedas cfg) {
		List<ConfigTragamonedas.Simbolo> s = cfg.simbolos;
		for (int i = 0; i < TragamonedasBE.CARAS; i++) {
			be.caras[i] = s.get(i % s.size()).item;
		}
	}

	public static void tick(World level, BlockPos pos, BlockState estado, TragamonedasBE be) {
		if (!(level instanceof ServerWorld nivel)) {
			return;
		}
		if (!be.iniciado) {
			be.iniciado = true;
			ponerCaras(be, ArchivoCasino.get(be.nivel()));
			be.sincronizar();
		}
		if (be.sonidoGiroPendiente && nivel.getTime() >= be.inicio + TragamonedasBE.RETRASO) {
			be.sonidoGiroPendiente = false;
			nivel.playSound(null, pos, Tragamonedas.SONIDO_GIRO, SoundCategory.BLOCKS, 0.8F, 1.0F);
		}
		if (be.pagoPendiente && nivel.getTime() >= be.inicio + be.ticksTotales()) {
			be.pagoPendiente = false;
			pagar(nivel, estado, be);
			be.markDirty();
		}
	}

	private static void pagar(ServerWorld level, BlockState estado, TragamonedasBE be) {
		String a = be.caras[be.resultado[0]];
		String b = be.caras[be.resultado[1]];
		String c = be.caras[be.resultado[2]];
		ConfigTragamonedas.Resultado r = ArchivoCasino.get(be.nivel()).resultadoPara(a, b, c);
		if (r != null) {
			repartir(level, estado, be, r);
		}
	}

	/** El premio es el objeto que se repite en la pantalla; solo si es una moneda de fabitas da fabitas. */
	private static void repartir(ServerWorld level, BlockState estado, TragamonedasBE be, ConfigTragamonedas.Resultado r) {
		ConfigTragamonedas.Simbolo simbolo = r.simbolo();
		int n = simbolo.cantidad(r.iguales(), level.random::nextInt);
		if (n <= 0) {
			return;
		}
		Direction f = estado.get(TragamonedasBloque.FACING);
		BlockPos bandeja = be.getPos().down();
		Vec3d salida = new Vec3d(bandeja.getX() + 0.5 + f.getOffsetX() * 0.62, bandeja.getY() + 0.45, bandeja.getZ() + 0.5 + f.getOffsetZ() * 0.62);
		ServerPlayerEntity jugador = be.jugador == null ? null : level.getServer().getPlayerManager().getPlayer(be.jugador);
		long valor = simbolo.valorMoneda();
		if (valor > 0L) {
			long fabitas = n * valor;
			anotar(level, be, r, n, fabitas);
			if (be.pagoFisico) {
				soltarMonedas(level, be, fabitas, salida, f);
			} else if (be.jugador != null) {
				Cuenta.sumar(level.getServer(), be.jugador, fabitas);
			}
			if (jugador != null) {
				jugador.sendMessage(Text.literal("+" + Economia.formato(fabitas) + (fabitas == 1L ? " fabita" : " fabitas")).formatted(Formatting.GOLD), true);
				if (fabitas >= ANUNCIO_DESDE) {
					level.getServer().getPlayerManager().broadcast(Text.literal(jugador.getName().getString() + " ganó " + Economia.formato(fabitas)
						+ " fabitas en el tragamonedas").formatted(Formatting.GOLD), false);
				}
			}
			return;
		}
		Identifier rl = Identifier.tryParse(simbolo.item);
		Item item = rl == null ? null : Registries.ITEM.getOrEmpty(rl).orElse(null);
		if (item == null) {
			return;
		}
		anotar(level, be, r, n, 0L);
		darObjeto(level, item, n, salida, f);
		if (jugador != null) {
			jugador.sendMessage(Text.literal("+" + n + " ").append(new ItemStack(item).getName()).formatted(Formatting.GOLD), true);
		}
	}

	/** Deja una línea por cada premio en config/fabisafio_tragamonedas.log (quién, cómo pagó, qué se repitió y qué cayó). */
	private static void anotar(ServerWorld level, TragamonedasBE be, ConfigTragamonedas.Resultado r, int cantidad, long fabitas) {
		ServerPlayerEntity jugador = be.jugador == null ? null : level.getServer().getPlayerManager().getPlayer(be.jugador);
		String nombre = jugador != null ? jugador.getName().getString() : String.valueOf(be.jugador);
		String cae;
		if (fabitas > 0L) {
			long[] m = Fabitas.partes(fabitas);
			cae = fabitas + " fabitas = " + m[0] + "×100 + " + m[1] + "×10 + " + m[2] + "×1";
		} else {
			cae = cantidad + " × " + r.simbolo().item;
		}
		String linea = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " | " + nombre
			+ " | " + Tragamonedas.NOMBRES[Math.min(2, be.nivel())] + " | " + (be.pagoFisico ? "monedas" : "saldo")
			+ " | " + r.iguales() + " iguales de " + r.simbolo().item
			+ " | " + cae + System.lineSeparator();
		Path ruta = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_tragamonedas.log");
		try {
			Files.writeString(ruta, linea, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			Fabisafio.LOG.error("No se pudo escribir {}", ruta, e);
		}
	}

	/** Las monedas del premio salen por la bandeja. Lo que pasa del tope (muchas pilas) va al saldo de quien jugó. */
	private static void soltarMonedas(ServerWorld level, TragamonedasBE be, long fabitas, Vec3d salida, Direction f) {
		long[] partes = Fabitas.partes(fabitas);
		Item[] fichas = Fabitas.fichas();
		long presupuesto = MAX_MONEDAS;
		long sobrante = 0L;
		for (int i = 0; i < 3; i++) {
			long n = Math.min(partes[i], presupuesto);
			presupuesto -= n;
			sobrante += (partes[i] - n) * Fabitas.VALOR[i];
			while (n > 0L) {
				int k = (int) Math.min(n, 64L);
				soltar(level, new ItemStack(fichas[i], k), salida, f);
				n -= k;
			}
		}
		if (sobrante > 0L && (be.jugador == null || !Cuenta.sumar(level.getServer(), be.jugador, sobrante))) {
			// no hay a quién abonarle: sale todo en monedas
			long[] resto = Fabitas.partes(sobrante);
			for (int i = 0; i < 3; i++) {
				long n = resto[i];
				while (n > 0L) {
					int k = (int) Math.min(n, 64L);
					soltar(level, new ItemStack(fichas[i], k), salida, f);
					n -= k;
				}
			}
		}
	}

	private static void darObjeto(ServerWorld level, Item item, int n, Vec3d salida, Direction f) {
		int tope = Math.max(1, new ItemStack(item).getMaxCount());
		while (n > 0) {
			int k = Math.min(n, tope);
			soltar(level, new ItemStack(item, k), salida, f);
			n -= k;
		}
	}

	private static void soltar(ServerWorld level, ItemStack pila, Vec3d salida, Direction f) {
		ItemEntity e = new ItemEntity(level, salida.x, salida.y, salida.z, pila);
		e.setVelocity(f.getOffsetX() * 0.12, 0.1, f.getOffsetZ() * 0.12);
		e.setToDefaultPickupDelay();
		level.spawnEntity(e);
	}
}
