package fabisafio.economia;

import fabisafio.Fabisafio;
import fabisafio.economia.casino.ArchivoCasino;
import fabisafio.economia.casino.ConfigTragamonedas;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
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
		ConfigTragamonedas cfg = ArchivoCasino.get();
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
		be.duracion = TragamonedasBE.DURACION.clone();
		be.inicio = level.getTime();
		be.pagoPendiente = true;
		be.iniciado = true;
		be.sincronizar();
		level.playSound(null, be.getPos(), Tragamonedas.SONIDO_PALANCA, SoundCategory.BLOCKS, 1.0F, 1.0F);
		be.sonidoGiroPendiente = true;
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
			ponerCaras(be, ArchivoCasino.get());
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
		ConfigTragamonedas.Premio p = ArchivoCasino.get().premioPara(a, b, c);
		if (p != null) {
			repartir(level, estado, be, p);
		}
	}

	private static void repartir(ServerWorld level, BlockState estado, TragamonedasBE be, ConfigTragamonedas.Premio p) {
		Direction f = estado.get(TragamonedasBloque.FACING);
		BlockPos bandeja = be.getPos().down();
		Vec3d salida = new Vec3d(bandeja.getX() + 0.5 + f.getOffsetX() * 0.62, bandeja.getY() + 0.45, bandeja.getZ() + 0.5 + f.getOffsetZ() * 0.62);
		List<ConfigTragamonedas.Recompensa> dar = new ArrayList<>();
		if (ConfigTragamonedas.MODO_UNA.equals(p.modo)) {
			int total = 0;
			for (ConfigTragamonedas.Recompensa r : p.recompensas) {
				total += Math.max(1, r.peso);
			}
			int tirada = level.random.nextInt(Math.max(1, total));
			for (ConfigTragamonedas.Recompensa r : p.recompensas) {
				tirada -= Math.max(1, r.peso);
				if (tirada < 0) {
					dar.add(r);
					break;
				}
			}
		} else {
			dar.addAll(p.recompensas);
		}
		long fabitas = 0L;
		for (ConfigTragamonedas.Recompensa r : dar) {
			int max = Math.max(r.cantidad, r.maximo);
			int n = r.cantidad + (max > r.cantidad ? level.random.nextInt(max - r.cantidad + 1) : 0);
			if (r.fabitasPorUnidad() > 0L) {
				fabitas += n * r.fabitasPorUnidad();
			} else {
				darObjeto(level, r, n, salida, f);
			}
		}
		final long ganado = fabitas;
		anotar(level, be, p, ganado);
		if (fabitas > 0L) {
			if (be.pagoFisico) {
				soltarMonedas(level, be, fabitas, salida, f);
			} else if (be.jugador != null) {
				Cuenta.sumar(level.getServer(), be.jugador, fabitas);
			}
		}
		ServerPlayerEntity jugador = be.jugador == null ? null : level.getServer().getPlayerManager().getPlayer(be.jugador);
		if (jugador != null && ganado > 0L) {
			jugador.sendMessage(Text.literal("+" + Economia.formato(ganado) + (ganado == 1L ? " fabita" : " fabitas")).formatted(Formatting.GOLD), true);
			if (ganado >= ANUNCIO_DESDE) {
				level.getServer().getPlayerManager().broadcast(Text.literal(jugador.getName().getString() + " ganó " + Economia.formato(ganado)
					+ " fabitas en el tragamonedas").formatted(Formatting.GOLD), false);
			}
		}
	}

	/** Deja una línea por cada premio en config/fabisafio_tragamonedas.log (quién, cómo pagó, qué cayó y cuántas monedas de cada una). */
	private static void anotar(ServerWorld level, TragamonedasBE be, ConfigTragamonedas.Premio p, long fabitas) {
		ServerPlayerEntity jugador = be.jugador == null ? null : level.getServer().getPlayerManager().getPlayer(be.jugador);
		String nombre = jugador != null ? jugador.getName().getString() : String.valueOf(be.jugador);
		long[] m = Fabitas.partes(fabitas);
		String linea = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " | " + nombre
			+ " | " + (be.pagoFisico ? "monedas" : "saldo")
			+ " | premio " + (ArchivoCasino.get().premios.indexOf(p) + 1)
			+ " | " + fabitas + " fabitas = " + m[0] + "×100 + " + m[1] + "×10 + " + m[2] + "×1" + System.lineSeparator();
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

	private static void darObjeto(ServerWorld level, ConfigTragamonedas.Recompensa r, int n, Vec3d salida, Direction f) {
		Identifier rl = Identifier.tryParse(r.item);
		Item item = rl == null ? null : Registries.ITEM.getOrEmpty(rl).orElse(null);
		if (item == null) {
			return;
		}
		if (item == Items.ENCHANTED_BOOK) {
			for (int i = 0; i < n; i++) {
				ItemStack libro = libroAlAzar(level, r);
				if (!libro.isEmpty()) {
					soltar(level, libro, salida, f);
				}
			}
			return;
		}
		int tope = Math.max(1, new ItemStack(item).getMaxCount());
		while (n > 0) {
			int k = Math.min(n, tope);
			soltar(level, new ItemStack(item, k), salida, f);
			n -= k;
		}
	}

	private static ItemStack libroAlAzar(ServerWorld level, ConfigTragamonedas.Recompensa r) {
		Registry<Enchantment> reg = level.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
		if (r.encantamientos != null && !r.encantamientos.isEmpty()) {
			List<ConfigTragamonedas.Encantamiento> lista = new ArrayList<>(r.encantamientos);
			while (!lista.isEmpty()) {
				ConfigTragamonedas.Encantamiento e = lista.remove(level.random.nextInt(lista.size()));
				Identifier id = Identifier.tryParse(e.id);
				Optional<RegistryEntry.Reference<Enchantment>> h = id == null ? Optional.empty() : reg.getEntry(RegistryKey.of(RegistryKeys.ENCHANTMENT, id));
				if (h.isPresent()) {
					int nivel = e.nivelMin + (e.nivelMax > e.nivelMin ? level.random.nextInt(e.nivelMax - e.nivelMin + 1) : 0);
					return EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(h.get(), nivel));
				}
			}
			return ItemStack.EMPTY;
		}
		List<RegistryEntry.Reference<Enchantment>> todos = new ArrayList<>();
		for (Identifier k : reg.getIds()) {
			reg.getEntry(RegistryKey.of(RegistryKeys.ENCHANTMENT, k)).ifPresent(todos::add);
		}
		if (todos.isEmpty()) {
			return ItemStack.EMPTY;
		}
		RegistryEntry.Reference<Enchantment> e = todos.get(level.random.nextInt(todos.size()));
		int nivel = 1 + level.random.nextInt(Math.max(1, e.value().getMaxLevel()));
		return EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(e, nivel));
	}

	private static void soltar(ServerWorld level, ItemStack pila, Vec3d salida, Direction f) {
		ItemEntity e = new ItemEntity(level, salida.x, salida.y, salida.z, pila);
		e.setVelocity(f.getOffsetX() * 0.12, 0.1, f.getOffsetZ() * 0.12);
		e.setToDefaultPickupDelay();
		level.spawnEntity(e);
	}
}
