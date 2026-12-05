package fabisafio.economia.epica;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fabisafio.economia.Cuenta;
import fabisafio.economia.Economia;
import fabisafio.economia.Pago;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;

/**
 * La zona épica: un recinto con las tragamonedas Aurorita y Negra al que se entra con un pase de tiempo. El pase se compra con clic
 * derecho en la taquilla; quien está dentro sin pase (o cuando se le acaba) vuelve a la salida. Todo se decide en el servidor y se
 * guarda en el mundo.
 */
public final class Epica extends PersistentState {
	public static final Identifier ID_TAQUILLA = Identifier.of("fabisafio", "taquilla");
	public static final TaquillaBloque TAQUILLA = new TaquillaBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.PURPLE)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL));
	public static final Item ITEM_TAQUILLA = new BlockItem(TAQUILLA, new Item.Settings());
	private static final PersistentState.Type<Epica> TIPO = new PersistentState.Type<>(Epica::new, Epica::leer, null);

	/** Cuánto cuesta el pase y cuántos minutos dura. */
	public long precio = 250L;
	public int minutos = 15;
	/** La zona: dimensión y las dos esquinas (null mientras no se definan). */
	public String dimension = "";
	public BlockPos esquina1;
	public BlockPos esquina2;
	/** A dónde vuelve quien entra sin pase (null: el borde más cercano de la zona). */
	public Vec3d salida;
	public float salidaGiro;
	/** Hasta cuándo vale el pase de cada jugador (reloj real, en milisegundos). */
	private final Map<UUID, Long> pases = new HashMap<>();

	private Epica() {
	}

	public static Epica get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_epica");
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID_TAQUILLA, TAQUILLA);
		Registry.register(Registries.ITEM, ID_TAQUILLA, ITEM_TAQUILLA);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM_TAQUILLA));
		ServerTickEvents.END_SERVER_TICK.register(Epica::tick);
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	// ---- estado ----

	public boolean hayZona() {
		return !dimension.isEmpty() && esquina1 != null && esquina2 != null;
	}

	/** La zona completa (con el bloque de cada esquina incluido). */
	public Box caja() {
		return new Box(Math.min(esquina1.getX(), esquina2.getX()), Math.min(esquina1.getY(), esquina2.getY()), Math.min(esquina1.getZ(), esquina2.getZ()),
			Math.max(esquina1.getX(), esquina2.getX()) + 1.0, Math.max(esquina1.getY(), esquina2.getY()) + 1.0, Math.max(esquina1.getZ(), esquina2.getZ()) + 1.0);
	}

	/** Milisegundos que le quedan de pase (0 si no tiene). */
	public long restante(UUID jugador) {
		Long hasta = pases.get(jugador);
		return hasta == null ? 0L : Math.max(0L, hasta - System.currentTimeMillis());
	}

	public static boolean tienePase(ServerPlayerEntity p) {
		MinecraftServer s = p.getServer();
		return s != null && get(s).restante(p.getUuid()) > 0L;
	}

	public void darPase(UUID jugador, long milis) {
		pases.put(jugador, System.currentTimeMillis() + milis);
		markDirty();
	}

	public void quitarPase(UUID jugador) {
		if (pases.remove(jugador) != null) {
			markDirty();
		}
	}

	public static String tiempo(long milis) {
		long s = (milis + 999L) / 1000L;
		return (s / 60L) + ":" + String.format("%02d", s % 60L);
	}

	// ---- comprar el pase (clic derecho en la taquilla) ----

	public static void comprar(ServerPlayerEntity p) {
		Epica e = get(p.getServer());
		long resta = e.restante(p.getUuid());
		if (resta > 0L) {
			p.sendMessage(Text.literal("Pase épico: " + tiempo(resta)).formatted(Formatting.LIGHT_PURPLE), true);
			return;
		}
		// con una moneda en la mano se paga con monedas; si no, con el saldo
		boolean fisico = Pago.monedaEnMano(p);
		long tiene = fisico ? Pago.enInventario(p) : Cuenta.saldo(p);
		if (tiene < e.precio) {
			p.sendMessage(Text.literal(fisico ? "No te alcanzan las fabitas" : "Saldo insuficiente").formatted(Formatting.RED), true);
			return;
		}
		if (fisico) {
			Pago.cobrar(p, e.precio);
		} else {
			Cuenta.restar(p, e.precio);
		}
		e.darPase(p.getUuid(), e.minutos * 60_000L);
		p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.6F, 1.4F);
		p.sendMessage(Text.literal("Pase épico: " + e.minutos + ":00").formatted(Formatting.LIGHT_PURPLE), true);
	}

	// ---- vigilar la zona ----

	private static void tick(MinecraftServer server) {
		if (server.getTicks() % 10 != 0) {
			return;
		}
		Epica e = get(server);
		if (!e.hayZona()) {
			return;
		}
		ServerWorld mundo = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.tryParse(e.dimension)));
		if (mundo == null) {
			return;
		}
		Box caja = e.caja();
		for (ServerPlayerEntity p : mundo.getPlayers()) {
			if (p.isCreative() || p.isSpectator() || !caja.contains(p.getPos())) {
				continue;
			}
			long resta = e.restante(p.getUuid());
			if (resta > 0L) {
				if (resta <= 60_000L) {
					p.sendMessage(Text.literal("Pase épico: " + tiempo(resta)).formatted(Formatting.LIGHT_PURPLE), true);
				}
				continue;
			}
			boolean vencido = e.pases.containsKey(p.getUuid());
			e.quitarPase(p.getUuid());
			e.echar(p, mundo, caja);
			p.sendMessage(Text.literal(vencido ? "Se acabó tu pase" : "Necesitas un pase épico").formatted(Formatting.RED), true);
		}
	}

	private void echar(ServerPlayerEntity p, ServerWorld mundo, Box caja) {
		p.stopRiding();
		Vec3d pos = p.getPos();
		double x;
		double y;
		double z;
		float giro = p.getYaw();
		if (salida != null) {
			x = salida.x;
			y = salida.y;
			z = salida.z;
			giro = salidaGiro;
		} else {
			// sin salida definida: el borde más cercano, un poco afuera
			double[] d = {pos.x - caja.minX, caja.maxX - pos.x, pos.z - caja.minZ, caja.maxZ - pos.z};
			int k = 0;
			for (int i = 1; i < 4; i++) {
				if (d[i] < d[k]) {
					k = i;
				}
			}
			x = k == 0 ? caja.minX - 1.5 : k == 1 ? caja.maxX + 1.5 : pos.x;
			z = k == 2 ? caja.minZ - 1.5 : k == 3 ? caja.maxZ + 1.5 : pos.z;
			y = pos.y;
		}
		p.teleport(mundo, x, y, z, giro, p.getPitch());
		p.setVelocity(Vec3d.ZERO);
		p.fallDistance = 0.0F;
		mundo.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.5F, 1.2F);
	}

	// ---- comandos de operador ----

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("epica").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("estado").executes(Epica::estado))
			.then(CommandManager.literal("precio")
				.then(CommandManager.argument("fabitas", LongArgumentType.longArg(1L, 1_000_000L)).executes(c -> {
					Epica e = get(c.getSource().getServer());
					e.precio = LongArgumentType.getLong(c, "fabitas");
					e.markDirty();
					c.getSource().sendFeedback(() -> Text.literal("Pase: " + Economia.formato(e.precio) + " fabitas"), true);
					return 1;
				})))
			.then(CommandManager.literal("minutos")
				.then(CommandManager.argument("minutos", IntegerArgumentType.integer(1, 720)).executes(c -> {
					Epica e = get(c.getSource().getServer());
					e.minutos = IntegerArgumentType.getInteger(c, "minutos");
					e.markDirty();
					c.getSource().sendFeedback(() -> Text.literal("El pase dura " + e.minutos + " minutos"), true);
					return 1;
				})))
			.then(CommandManager.literal("esquina")
				.then(CommandManager.argument("numero", IntegerArgumentType.integer(1, 2)).executes(Epica::esquina)))
			.then(CommandManager.literal("zona")
				.then(CommandManager.argument("desde", BlockPosArgumentType.blockPos())
					.then(CommandManager.argument("hasta", BlockPosArgumentType.blockPos()).executes(Epica::zona))))
			.then(CommandManager.literal("salida").executes(Epica::salida))
			.then(CommandManager.literal("borrar").executes(c -> {
				Epica e = get(c.getSource().getServer());
				e.dimension = "";
				e.esquina1 = null;
				e.esquina2 = null;
				e.salida = null;
				e.markDirty();
				c.getSource().sendFeedback(() -> Text.literal("Zona borrada"), true);
				return 1;
			}))
			.then(CommandManager.literal("ver").executes(Epica::ver))
			.then(CommandManager.literal("pase")
				.then(CommandManager.literal("dar").then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> darPase(c, 0))
					.then(CommandManager.argument("minutos", IntegerArgumentType.integer(1, 720)).executes(c -> darPase(c, IntegerArgumentType.getInteger(c, "minutos"))))))
				.then(CommandManager.literal("quitar").then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> {
					ServerPlayerEntity j = EntityArgumentType.getPlayer(c, "jugador");
					get(c.getSource().getServer()).quitarPase(j.getUuid());
					c.getSource().sendFeedback(() -> Text.literal("Pase quitado a " + j.getName().getString()), true);
					return 1;
				})))));
	}

	private static int darPase(CommandContext<ServerCommandSource> c, int minutos) throws CommandSyntaxException {
		ServerPlayerEntity j = EntityArgumentType.getPlayer(c, "jugador");
		Epica e = get(c.getSource().getServer());
		int m = minutos > 0 ? minutos : e.minutos;
		e.darPase(j.getUuid(), m * 60_000L);
		j.sendMessage(Text.literal("Pase épico: " + m + ":00").formatted(Formatting.LIGHT_PURPLE), true);
		c.getSource().sendFeedback(() -> Text.literal("Pase de " + m + " minutos para " + j.getName().getString()), true);
		return 1;
	}

	private static int estado(CommandContext<ServerCommandSource> c) {
		Epica e = get(c.getSource().getServer());
		c.getSource().sendFeedback(() -> Text.literal("Pase: " + Economia.formato(e.precio) + " fabitas, " + e.minutos + " min"), false);
		if (e.hayZona()) {
			BlockPos a = e.esquina1;
			BlockPos b = e.esquina2;
			c.getSource().sendFeedback(() -> Text.literal("Zona (" + e.dimension + "): " + a.toShortString() + " a " + b.toShortString()
				+ (e.salida == null ? " · sin salida (usa el borde)" : " · salida lista")), false);
		} else {
			c.getSource().sendFeedback(() -> Text.literal("Sin zona: mira una esquina y usa /epica esquina 1, luego la opuesta con /epica esquina 2"), false);
		}
		return 1;
	}

	/** Las esquinas se marcan mirando un bloque (o, si no hay ninguno cerca, donde está parado). */
	private static int esquina(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
		int n = IntegerArgumentType.getInteger(c, "numero");
		HitResult h = p.raycast(30.0, 0.0F, false);
		BlockPos pos = h instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? b.getBlockPos() : p.getBlockPos();
		Epica e = get(c.getSource().getServer());
		String dim = p.getServerWorld().getRegistryKey().getValue().toString();
		if (!e.dimension.equals(dim)) {
			e.esquina1 = null;
			e.esquina2 = null;
			e.dimension = dim;
		}
		if (n == 1) {
			e.esquina1 = pos;
		} else {
			e.esquina2 = pos;
		}
		e.markDirty();
		c.getSource().sendFeedback(() -> Text.literal("Esquina " + n + ": " + pos.toShortString() + (e.hayZona() ? " · zona lista" : "")), true);
		return 1;
	}

	private static int zona(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		Epica e = get(c.getSource().getServer());
		e.dimension = c.getSource().getWorld().getRegistryKey().getValue().toString();
		e.esquina1 = BlockPosArgumentType.getBlockPos(c, "desde");
		e.esquina2 = BlockPosArgumentType.getBlockPos(c, "hasta");
		e.markDirty();
		c.getSource().sendFeedback(() -> Text.literal("Zona lista: " + e.esquina1.toShortString() + " a " + e.esquina2.toShortString()), true);
		return 1;
	}

	private static int salida(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
		Epica e = get(c.getSource().getServer());
		e.salida = p.getPos();
		e.salidaGiro = p.getYaw();
		e.markDirty();
		c.getSource().sendFeedback(() -> Text.literal("Salida guardada aquí"), true);
		return 1;
	}

	/** Dibuja el contorno de la zona con partículas, solo para quien lo pide. */
	private static int ver(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
		Epica e = get(c.getSource().getServer());
		if (!e.hayZona()) {
			c.getSource().sendError(Text.literal("Todavía no hay zona"));
			return 0;
		}
		Box b = e.caja();
		ServerWorld w = p.getServerWorld();
		double largo = (b.maxX - b.minX) * 4 + (b.maxY - b.minY) * 4 + (b.maxZ - b.minZ) * 4;
		double paso = Math.max(1.0, largo / 500.0);
		double[] xs = {b.minX, b.maxX};
		double[] ys = {b.minY, b.maxY};
		double[] zs = {b.minZ, b.maxZ};
		for (double y : ys) {
			for (double z : zs) {
				for (double x = b.minX; x <= b.maxX; x += paso) {
					w.spawnParticles(p, ParticleTypes.END_ROD, true, x, y, z, 1, 0, 0, 0, 0);
				}
			}
		}
		for (double x : xs) {
			for (double z : zs) {
				for (double y = b.minY; y <= b.maxY; y += paso) {
					w.spawnParticles(p, ParticleTypes.END_ROD, true, x, y, z, 1, 0, 0, 0, 0);
				}
			}
		}
		for (double x : xs) {
			for (double y : ys) {
				for (double z = b.minZ; z <= b.maxZ; z += paso) {
					w.spawnParticles(p, ParticleTypes.END_ROD, true, x, y, z, 1, 0, 0, 0, 0);
				}
			}
		}
		return 1;
	}

	// ---- guardado ----

	private static Epica leer(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		Epica e = new Epica();
		if (tag.contains("precio")) {
			e.precio = Math.max(1L, tag.getLong("precio"));
		}
		if (tag.contains("minutos")) {
			e.minutos = Math.max(1, tag.getInt("minutos"));
		}
		e.dimension = tag.getString("dimension");
		int[] a = tag.getIntArray("esquina1");
		int[] b = tag.getIntArray("esquina2");
		if (a.length == 3) {
			e.esquina1 = new BlockPos(a[0], a[1], a[2]);
		}
		if (b.length == 3) {
			e.esquina2 = new BlockPos(b[0], b[1], b[2]);
		}
		if (tag.contains("salidaX")) {
			e.salida = new Vec3d(tag.getDouble("salidaX"), tag.getDouble("salidaY"), tag.getDouble("salidaZ"));
			e.salidaGiro = tag.getFloat("salidaGiro");
		}
		NbtCompound p = tag.getCompound("pases");
		for (String k : p.getKeys()) {
			try {
				e.pases.put(UUID.fromString(k), p.getLong(k));
			} catch (IllegalArgumentException ignorado) {
				// una entrada rota no tumba las demás
			}
		}
		return e;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		tag.putLong("precio", precio);
		tag.putInt("minutos", minutos);
		tag.putString("dimension", dimension);
		if (esquina1 != null) {
			tag.putIntArray("esquina1", new int[] {esquina1.getX(), esquina1.getY(), esquina1.getZ()});
		}
		if (esquina2 != null) {
			tag.putIntArray("esquina2", new int[] {esquina2.getX(), esquina2.getY(), esquina2.getZ()});
		}
		if (salida != null) {
			tag.putDouble("salidaX", salida.x);
			tag.putDouble("salidaY", salida.y);
			tag.putDouble("salidaZ", salida.z);
			tag.putFloat("salidaGiro", salidaGiro);
		}
		NbtCompound p = new NbtCompound();
		long ahora = System.currentTimeMillis();
		for (Map.Entry<UUID, Long> en : pases.entrySet()) {
			if (en.getValue() > ahora) {
				p.putLong(en.getKey().toString(), en.getValue());
			}
		}
		tag.put("pases", p);
		return tag;
	}
}
