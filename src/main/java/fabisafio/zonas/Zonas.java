package fabisafio.zonas;

import com.mojang.brigadier.arguments.StringArgumentType;
import fabisafio.reglas.Roles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Vector3f;

/**
 * Zonas protegidas: con la Vara de zonas (/zona vara) el dueño hace clic derecho en 4 esquinas y esa zona queda protegida
 * de arriba abajo. Nadie la puede romper ni poner bloques ni vaciar cubos, y las explosiones no la tocan. El dueño y los
 * roleplayers sí pueden. Solo bloquea romper y poner: puertas, cofres y máquinas se siguen usando.
 */
public final class Zonas extends PersistentState {
	private static final PersistentState.Type<Zonas> TIPO = new PersistentState.Type<>(Zonas::new, Zonas::leer, null);
	private static final String MARCA = "fabisafio_vara_zonas";

	/** Una zona: su mundo y las 4 esquinas (x, z) en el orden en que se marcaron. */
	public record Zona(String nombre, String mundo, int[] xs, int[] zs, int minX, int maxX, int minZ, int maxZ) {
		static Zona de(String nombre, String mundo, int[] xs, int[] zs) {
			int a = Integer.MAX_VALUE, b = Integer.MIN_VALUE, c = Integer.MAX_VALUE, d = Integer.MIN_VALUE;
			for (int i = 0; i < xs.length; i++) {
				a = Math.min(a, xs[i]);
				b = Math.max(b, xs[i]);
				c = Math.min(c, zs[i]);
				d = Math.max(d, zs[i]);
			}
			return new Zona(nombre, mundo, xs, zs, a, b, c, d);
		}

		/** Dentro del polígono de las 4 esquinas (los bloques de las esquinas y bordes cuentan). */
		boolean dentro(int x, int z) {
			if (x < minX || x > maxX || z < minZ || z > maxZ) {
				return false;
			}
			if (enBorde(x, z)) {
				return true;
			}
			double px = x + 0.5, pz = z + 0.5;
			boolean in = false;
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				double xi = xs[i] + 0.5, zi = zs[i] + 0.5, xj = xs[j] + 0.5, zj = zs[j] + 0.5;
				if (zi > pz != zj > pz && px < (xj - xi) * (pz - zi) / (zj - zi) + xi) {
					in = !in;
				}
			}
			return in;
		}

		private boolean enBorde(int x, int z) {
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				int dx = xs[i] - xs[j], dz = zs[i] - zs[j], n = Math.max(Math.abs(dx), Math.abs(dz));
				for (int k = 0; k <= n; k++) {
					if (Math.round(xs[j] + dx * (float) k / Math.max(1, n)) == x && Math.round(zs[j] + dz * (float) k / Math.max(1, n)) == z) {
						return true;
					}
				}
			}
			return false;
		}
	}

	private final List<Zona> lista = new ArrayList<>();
	private static volatile List<Zona> zonas = List.of();
	private static MinecraftServer servidor;
	/** Esquinas que va marcando cada dueño con la vara. */
	private static final Map<UUID, List<int[]>> marcando = new HashMap<>();

	public static void registrar() {
		ServerWorldEvents.LOAD.register((s, w) -> {
			if (w.getRegistryKey() == World.OVERWORLD) {
				servidor = s;
				zonas = List.copyOf(get(s).lista);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			zonas = List.of();
			servidor = null;
			marcando.clear();
		});
		PlayerBlockBreakEvents.BEFORE.register((w, p, pos, estado, be) -> !(protegido(w, pos) && !exento(p)));
		UseBlockCallback.EVENT.register(Zonas::usarBloque);
		UseItemCallback.EVENT.register(Zonas::usarObjeto);
		ServerTickEvents.END_SERVER_TICK.register(Zonas::tick);
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(CommandManager.literal("zona")
			.requires(f -> f.hasPermissionLevel(2))
			.then(CommandManager.literal("vara").executes(c -> vara(c.getSource())))
			.then(CommandManager.literal("lista").executes(c -> lista(c.getSource())))
			.then(CommandManager.literal("cancelar").executes(c -> {
				marcando.remove(c.getSource().getPlayerOrThrow().getUuid());
				c.getSource().sendFeedback(() -> Text.literal("Esquinas borradas."), false);
				return 1;
			}))
			.then(CommandManager.literal("borrar")
				.then(CommandManager.literal("aqui").executes(c -> borrarAqui(c.getSource())))
				.then(CommandManager.argument("nombre", StringArgumentType.word()).executes(c -> borrar(c.getSource(), StringArgumentType.getString(c, "nombre")))))));
	}

	// ---- quién puede y qué está protegido ----

	public static boolean exento(PlayerEntity p) {
		return p != null && (Roles.esDueno(p) || Roles.esRoleplayer(p));
	}

	public static boolean protegido(World w, BlockPos pos) {
		List<Zona> z = zonas;
		if (z.isEmpty() || w.isClient()) {
			return false;
		}
		String m = w.getRegistryKey().getValue().toString();
		for (Zona zona : z) {
			if (zona.mundo().equals(m) && zona.dentro(pos.getX(), pos.getZ())) {
				return true;
			}
		}
		return false;
	}

	private static ActionResult usarBloque(PlayerEntity jugador, World w, net.minecraft.util.Hand mano, BlockHitResult golpe) {
		if (w.isClient() || !(jugador instanceof ServerPlayerEntity p)) {
			return ActionResult.PASS;
		}
		ItemStack s = p.getStackInHand(mano);
		if (esVara(s)) {
			if (Roles.esDueno(p)) {
				marcar(p, golpe.getBlockPos());
			}
			return ActionResult.SUCCESS;
		}
		if (exento(p) || s.isEmpty()) {
			return ActionResult.PASS;
		}
		if (s.getItem() instanceof BlockItem || s.getItem() instanceof BucketItem || s.isOf(Items.FLINT_AND_STEEL) || s.isOf(Items.FIRE_CHARGE)) {
			BlockPos donde = golpe.getBlockPos(), lado = donde.offset(golpe.getSide());
			if (protegido(w, donde) || protegido(w, lado)) {
				return ActionResult.FAIL;
			}
		}
		return ActionResult.PASS;
	}

	/** Cubos con líquido apuntando a la zona sin tocar un bloque (al aire sobre la zona). */
	private static TypedActionResult<ItemStack> usarObjeto(PlayerEntity jugador, World w, net.minecraft.util.Hand mano) {
		ItemStack s = jugador.getStackInHand(mano);
		if (w.isClient() || !(jugador instanceof ServerPlayerEntity p) || exento(p) || !(s.getItem() instanceof BucketItem)) {
			return TypedActionResult.pass(s);
		}
		HitResult h = p.raycast(5.0, 0.0F, false);
		if (h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK
			&& (protegido(w, b.getBlockPos()) || protegido(w, b.getBlockPos().offset(b.getSide())))) {
			return TypedActionResult.fail(s);
		}
		return TypedActionResult.pass(s);
	}

	// ---- la vara ----

	private static int vara(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		if (p == null || !Roles.esDueno(p)) {
			f.sendError(Text.literal("Solo el dueño puede usar la vara."));
			return 0;
		}
		ItemStack v = new ItemStack(Items.BLAZE_ROD);
		v.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Vara de zonas").formatted(Formatting.GOLD));
		NbtCompound n = new NbtCompound();
		n.putBoolean(MARCA, true);
		v.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(n));
		v.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
		p.giveItemStack(v);
		return 1;
	}

	private static boolean esVara(ItemStack s) {
		NbtComponent c = s.get(DataComponentTypes.CUSTOM_DATA);
		return s.isOf(Items.BLAZE_ROD) && c != null && c.copyNbt().getBoolean(MARCA);
	}

	private static void marcar(ServerPlayerEntity p, BlockPos pos) {
		List<int[]> esq = marcando.computeIfAbsent(p.getUuid(), k -> new ArrayList<>());
		esq.add(new int[] {pos.getX(), pos.getZ()});
		p.getServerWorld().playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 0.8F, 0.8F + esq.size() * 0.2F);
		if (esq.size() < 4) {
			p.sendMessage(Text.literal("Esquina " + esq.size() + "/4").formatted(Formatting.GOLD), true);
			return;
		}
		int[] xs = new int[4], zs = new int[4];
		for (int i = 0; i < 4; i++) {
			xs[i] = esq.get(i)[0];
			zs[i] = esq.get(i)[1];
		}
		marcando.remove(p.getUuid());
		Zonas d = get(p.getServer());
		String nombre = nombreLibre(d);
		Zona z = Zona.de(nombre, p.getServerWorld().getRegistryKey().getValue().toString(), xs, zs);
		d.lista.add(z);
		d.markDirty();
		zonas = List.copyOf(d.lista);
		p.sendMessage(Text.literal("Zona " + nombre + " protegida").formatted(Formatting.GREEN), true);
		p.getServerWorld().playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8F, 1.2F);
	}

	private static String nombreLibre(Zonas d) {
		for (int i = 1; ; i++) {
			String n = "zona" + i;
			boolean usado = false;
			for (Zona z : d.lista) {
				usado |= z.nombre().equals(n);
			}
			if (!usado) {
				return n;
			}
		}
	}

	// ---- comandos ----

	private static int lista(ServerCommandSource f) {
		List<Zona> z = zonas;
		if (z.isEmpty()) {
			f.sendFeedback(() -> Text.literal("No hay zonas protegidas."), false);
			return 0;
		}
		for (Zona zona : z) {
			f.sendFeedback(() -> Text.literal(zona.nombre() + ": " + zona.minX() + " " + zona.minZ() + " → " + zona.maxX() + " " + zona.maxZ()
				+ " (" + zona.mundo().replace("minecraft:", "") + ")"), false);
		}
		return z.size();
	}

	private static int borrar(ServerCommandSource f, String nombre) {
		Zonas d = get(f.getServer());
		if (!d.lista.removeIf(z -> z.nombre().equalsIgnoreCase(nombre))) {
			f.sendError(Text.literal("No existe la zona " + nombre + "."));
			return 0;
		}
		d.markDirty();
		zonas = List.copyOf(d.lista);
		f.sendFeedback(() -> Text.literal("Zona " + nombre + " borrada."), false);
		return 1;
	}

	private static int borrarAqui(ServerCommandSource f) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayerEntity p = f.getPlayerOrThrow();
		String m = p.getServerWorld().getRegistryKey().getValue().toString();
		for (Zona z : zonas) {
			if (z.mundo().equals(m) && z.dentro(p.getBlockX(), p.getBlockZ())) {
				return borrar(f, z.nombre());
			}
		}
		f.sendError(Text.literal("No estás dentro de una zona."));
		return 0;
	}

	// ---- bordes visibles para el dueño con la vara en la mano ----

	private static long tick;
	private static final DustParticleEffect BORDE = new DustParticleEffect(new Vector3f(1.0F, 0.75F, 0.1F), 1.2F);
	private static final DustParticleEffect PUNTO = new DustParticleEffect(new Vector3f(0.2F, 1.0F, 0.4F), 1.6F);

	private static void tick(MinecraftServer s) {
		if (++tick % 10L != 0L) {
			return;
		}
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			if (!esVara(p.getMainHandStack()) && !esVara(p.getOffHandStack())) {
				continue;
			}
			ServerWorld w = p.getServerWorld();
			String m = w.getRegistryKey().getValue().toString();
			double y = p.getY() + 0.3;
			for (Zona z : zonas) {
				if (!z.mundo().equals(m) || p.squaredDistanceTo((z.minX() + z.maxX()) / 2.0, y, (z.minZ() + z.maxZ()) / 2.0) > 160.0 * 160.0) {
					continue;
				}
				for (int i = 0, j = 3; i < 4; j = i++) {
					linea(w, p, z.xs()[j] + 0.5, z.zs()[j] + 0.5, z.xs()[i] + 0.5, z.zs()[i] + 0.5, y, BORDE);
				}
			}
			List<int[]> esq = marcando.get(p.getUuid());
			if (esq != null) {
				for (int[] e : esq) {
					w.spawnParticles(p, PUNTO, true, e[0] + 0.5, y + 0.5, e[1] + 0.5, 6, 0.1, 0.6, 0.1, 0.0);
				}
			}
		}
	}

	private static void linea(ServerWorld w, ServerPlayerEntity p, double x0, double z0, double x1, double z1, double y, DustParticleEffect e) {
		double largo = Math.hypot(x1 - x0, z1 - z0);
		int n = (int) Math.min(200, Math.max(2, largo));
		for (int k = 0; k <= n; k++) {
			double f = (double) k / n, x = x0 + (x1 - x0) * f, z = z0 + (z1 - z0) * f;
			if (p.squaredDistanceTo(x, y, z) < 64.0 * 64.0) {
				w.spawnParticles(p, e, true, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
	}

	// ---- guardado ----

	private static Zonas get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_zonas");
	}

	private static Zonas leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		Zonas s = new Zonas();
		NbtList a = nbt.getList("Zonas", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < a.size(); i++) {
			NbtCompound c = a.getCompound(i);
			int[] xs = c.getIntArray("X"), zs = c.getIntArray("Z");
			if (xs.length == 4 && zs.length == 4) {
				s.lista.add(Zona.de(c.getString("Nombre"), c.getString("Mundo"), xs, zs));
			}
		}
		return s;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList a = new NbtList();
		for (Zona z : lista) {
			NbtCompound c = new NbtCompound();
			c.putString("Nombre", z.nombre());
			c.putString("Mundo", z.mundo());
			c.putIntArray("X", z.xs());
			c.putIntArray("Z", z.zs());
			a.add(c);
		}
		nbt.put("Zonas", a);
		return nbt;
	}
}
