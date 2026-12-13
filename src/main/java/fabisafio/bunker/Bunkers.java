package fabisafio.bunker;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Los búnkers del mundo: se apuntan con /bunker set, se construyen con /bunker build (preparando el terreno alrededor),
 * se listan y se demuelen. La estructura prefabricada es la del prototipo (46×32×46 tras recortarla para unas 20 personas, cuatro puertas).
 */
public final class Bunkers {
	public static final int SX = 46, SY = 32, SZ = 46;
	public static final String NOMBRE_DEFECTO = "Búnker de Chamo";
	private static final Identifier ESTRUCTURA = Identifier.of("fabisafio", "bunker");
	/** Las cuatro puertas, desde la esquina del búnker. */
	public static final BlockPos[] PUERTAS = {new BlockPos(3, 3, 26), new BlockPos(19, 3, 3), new BlockPos(26, 3, 42), new BlockPos(42, 3, 19)};
	/** Entre dos búnkers tiene que haber al menos esto (bloques). */
	private static final int DISTANCIA_MIN = 1500;
	/** Nivel de permisos para construir dentro de un búnker (los de creativo siempre pueden). */
	private static final int NIVEL_CONSTRUIR = 2;
	private static final PersistentState.Type<Datos> TIPO = new PersistentState.Type<>(Datos::new, Datos::cargar, null);

	private static final Map<UUID, Pendiente> PENDIENTES = new HashMap<>();
	private static final List<Object[]> OBRAS = new ArrayList<>();
	private static final List<Demolicion> DEMOLICIONES = new ArrayList<>();
	private static final Map<UUID, Long> AVISOS = new HashMap<>();
	private static BitSet interior;
	private static BitSet ocupado;
	private static BitSet solidoEstructura;

	private Bunkers() {
	}

	private static int i(int x, int y, int z) {
		return (y * SZ + z) * SX + x;
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
		ServerTickEvents.END_SERVER_TICK.register(Bunkers::alTickServidor);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> alApagar());
		PlayerBlockBreakEvents.BEFORE.register((mundo, jugador, pos, estado, be) -> !(esBloqueDeBunker(estado) && enCaja(mundo, pos)));
		AttackBlockCallback.EVENT.register((jugador, mundo, mano, pos, cara) ->
			esBloqueDeBunker(mundo.getBlockState(pos)) && enCaja(mundo, pos) ? ActionResult.FAIL : ActionResult.PASS);
		UseBlockCallback.EVENT.register(Bunkers::alUsarBloque);
		UseItemCallback.EVENT.register(Bunkers::alUsarObjeto);
		// nada nace dentro del búnker
		ServerEntityEvents.ENTITY_LOAD.register((entidad, mundo) -> {
			if (entidad instanceof MobEntity && entidad.age == 0 && interiorDe(mundo, entidad.getBlockPos()) != null) {
				entidad.discard();
			}
		});
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("bunker").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("set").executes(ctx -> set(ctx, NOMBRE_DEFECTO))
				.then(CommandManager.argument("nombre", StringArgumentType.greedyString()).executes(ctx -> set(ctx, StringArgumentType.getString(ctx, "nombre")))))
			.then(CommandManager.literal("build").executes(Bunkers::build))
			.then(CommandManager.literal("list").executes(Bunkers::list))
			.then(CommandManager.literal("delete")
				.then(CommandManager.argument("nombre", StringArgumentType.greedyString())
					.suggests((ctx, b) -> net.minecraft.command.CommandSource.suggestMatching(
						datos(ctx.getSource().getServer()).lista.stream().map(Bunker::nombre).toList(), b))
					.executes(Bunkers::delete))));
	}

	private static String limpiar(String s) {
		String r = s.trim();
		while (r.length() >= 2 && (r.startsWith("\"") && r.endsWith("\"") || r.startsWith("'") && r.endsWith("'"))) {
			r = r.substring(1, r.length() - 1).trim();
		}
		return r;
	}

	private static int set(CommandContext<ServerCommandSource> ctx, String crudo) throws CommandSyntaxException {
		ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
		String nombre = limpiar(crudo);
		if (nombre.isEmpty() || nombre.length() > 32) {
			ctx.getSource().sendError(Text.literal("El nombre tiene que tener entre 1 y 32 letras."));
			return 0;
		}
		BlockPos esquina = p.getBlockPos().add(-SX / 2, 0, -SZ / 2);
		String malo = motivoCerca(p.getServer(), p.getWorld().getRegistryKey().getValue().toString(), esquina);
		if (malo != null) {
			ctx.getSource().sendError(Text.literal(malo));
			return 0;
		}
		PENDIENTES.put(p.getUuid(), new Pendiente(nombre, p.getWorld().getRegistryKey(), esquina));
		BlockPos otra = esquina.add(SX - 1, SY - 1, SZ - 1);
		ctx.getSource().sendFeedback(() -> Text.literal("«" + nombre + "» apuntado aquí. Ocupará de " + texto(esquina) + " a " + texto(otra) + ". Usa ")
			.formatted(Formatting.YELLOW)
			.append(Text.literal("/bunker build").styled(s -> s.withColor(Formatting.GOLD).withUnderline(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/bunker build"))))
			.append(Text.literal(" para construirlo.").formatted(Formatting.YELLOW)), false);
		return 1;
	}

	private static int build(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
		Pendiente pe = PENDIENTES.get(p.getUuid());
		if (pe == null) {
			ctx.getSource().sendError(Text.literal("Primero apunta dónde va con /bunker set [nombre]."));
			return 0;
		}
		MinecraftServer server = p.getServer();
		ServerWorld nivel = server.getWorld(pe.dimension());
		if (nivel == null) {
			return 0;
		}
		if (nivel.getStructureTemplateManager().getTemplate(ESTRUCTURA).isEmpty() || !mascaras(nivel)) {
			ctx.getSource().sendError(Text.literal("No se encontró la estructura del búnker."));
			return 0;
		}
		String malo = motivoCerca(server, nivel.getRegistryKey().getValue().toString(), pe.esquina());
		if (malo != null) {
			ctx.getSource().sendError(Text.literal(malo));
			return 0;
		}
		ctx.getSource().sendFeedback(() -> Text.literal("Construyendo «" + pe.nombre() + "» y preparando el terreno... (unos segundos)")
			.formatted(Formatting.GRAY), false);
		ServerCommandSource fuente = ctx.getSource();
		Bunker b = construir(nivel, pe.esquina(), pe.nombre(), hecho -> {
			if (hecho != null) {
				fuente.sendFeedback(() -> Text.literal("«" + hecho.nombre() + "» construido.").formatted(Formatting.GREEN), true);
			} else {
				fuente.sendError(Text.literal("No se pudo construir el búnker ahí."));
			}
		});
		if (b == null) {
			ctx.getSource().sendError(Text.literal("No se pudo construir el búnker ahí."));
			return 0;
		}
		PENDIENTES.remove(p.getUuid());
		return 1;
	}

	public static BlockPos puerta(Bunker b, int i) {
		return new BlockPos(b.ex(), b.ey(), b.ez()).add(PUERTAS[i]);
	}

	@Nullable
	public static ServerWorld nivel(MinecraftServer server, Bunker b) {
		return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(b.dimension())));
	}

	/** Uno de los búnkers que hay, o uno nuevo a unos 1000 bloques del operador si no hay ninguno. */
	@Nullable
	public static Bunker elegirOConstruir(ServerPlayerEntity admin) {
		MinecraftServer server = admin.getServer();
		List<Bunker> l = datos(server).lista;
		if (!l.isEmpty()) {
			return l.get(admin.getRandom().nextInt(l.size()));
		}
		ServerWorld nivel = server.getOverworld();
		if (!mascaras(nivel)) {
			return null;
		}
		double ang = admin.getRandom().nextDouble() * Math.PI * 2.0;
		int cx = (int) Math.floor(admin.getX() + Math.cos(ang) * 1000.0);
		int cz = (int) Math.floor(admin.getZ() + Math.sin(ang) * 1000.0);
		int cy = nivel.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, cx, cz);
		BlockPos esquina = new BlockPos(cx - SX / 2, Math.max(cy, nivel.getSeaLevel()), cz - SZ / 2);
		return construir(nivel, esquina, NOMBRE_DEFECTO, null);
	}

	@Nullable
	static Bunker construir(ServerWorld nivel, BlockPos esquina, String nombre, @Nullable Consumer<Bunker> alTerminar) {
		if (nivel.getStructureTemplateManager().getTemplate(ESTRUCTURA).isEmpty() || !mascaras(nivel)) {
			return null;
		}
		if (motivoCerca(nivel.getServer(), nivel.getRegistryKey().getValue().toString(), esquina) != null) {
			return null;
		}
		Bunker b = new Bunker(nombre, nivel.getRegistryKey().getValue().toString(), esquina.getX(), esquina.getY(), esquina.getZ());
		OBRAS.add(new Object[] {new Terreno.Obra(nivel, esquina, ocupado), b, alTerminar});
		return b;
	}

	@SuppressWarnings("unchecked")
	private static void alTickServidor(MinecraftServer servidor) {
		ZonaSegura.alTick(servidor);
		if (!DEMOLICIONES.isEmpty()) {
			avanzarDemoliciones(servidor);
		}
		if (OBRAS.isEmpty()) {
			return;
		}
		Object[] o = OBRAS.get(0);
		Terreno.Obra obra = (Terreno.Obra) o[0];
		if (!obra.paso()) {
			return;
		}
		OBRAS.remove(0);
		Bunker b = (Bunker) o[1];
		Consumer<Bunker> fin = (Consumer<Bunker>) o[2];
		ServerWorld nivel = obra.nivel();
		Optional<StructureTemplate> t = nivel.getStructureTemplateManager().getTemplate(ESTRUCTURA);
		BlockPos esquina = new BlockPos(b.ex(), b.ey(), b.ez());
		StructurePlacementData ajustes = new StructurePlacementData().setIgnoreEntities(false);
		obra.respaldo.anotarCaja(nivel, esquina, SX, SY, SZ);
		boolean ok = t.isPresent() && t.get().place(nivel, esquina, esquina, ajustes, nivel.getRandom(), 18);
		if (ok) {
			Datos d = datos(nivel.getServer());
			d.lista.add(b);
			d.markDirty();
			obra.respaldo.guardar(nivel.getServer(), b);
		}
		if (fin != null) {
			fin.accept(ok ? b : null);
		}
	}

	private static int list(CommandContext<ServerCommandSource> ctx) {
		List<Bunker> l = datos(ctx.getSource().getServer()).lista;
		if (l.isEmpty()) {
			ctx.getSource().sendFeedback(() -> Text.literal("No hay ningún búnker construido.").formatted(Formatting.GRAY), false);
			return 0;
		}
		ctx.getSource().sendFeedback(() -> Text.literal("Búnkers (" + l.size() + "):").formatted(Formatting.GOLD), false);
		for (Bunker b : l) {
			int x = (int) Math.floor(b.mx());
			int z = (int) Math.floor(b.mz());
			String tp = "/execute in " + b.dimension() + " run tp @s " + x + " " + (b.ey() + SY + 1) + " " + z;
			Text linea = Text.literal(" • ").formatted(Formatting.GRAY)
				.append(Text.literal(b.nombre()).formatted(Formatting.WHITE, Formatting.BOLD))
				.append(Text.literal("  " + x + ", " + (b.ey() + 1) + ", " + z + "  (" + dim(b.dimension()) + ")").formatted(Formatting.GRAY))
				.styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, tp))
					.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Clic para ir"))));
			ctx.getSource().sendFeedback(() -> linea, false);
		}
		return l.size();
	}

	private static int delete(CommandContext<ServerCommandSource> ctx) {
		String nombre = limpiar(StringArgumentType.getString(ctx, "nombre"));
		MinecraftServer server = ctx.getSource().getServer();
		Bunker b = null;
		double mejor = Double.MAX_VALUE;
		Vec3d desde = ctx.getSource().getPosition();
		for (Bunker k : datos(server).lista) {
			if (k.nombre().equalsIgnoreCase(nombre)) {
				double dd = desde.squaredDistanceTo(k.mx(), k.my(), k.mz());
				if (dd < mejor) {
					mejor = dd;
					b = k;
				}
			}
		}
		if (b == null) {
			ctx.getSource().sendError(Text.literal("No hay ningún búnker llamado «" + nombre + "»."));
			return 0;
		}
		String fallo = demoler(server, b, ctx.getSource().getEntity() instanceof ServerPlayerEntity sp ? sp.getUuid() : null);
		if (fallo != null) {
			ctx.getSource().sendError(Text.literal(fallo));
			return 0;
		}
		Bunker borrado = b;
		ctx.getSource().sendFeedback(() -> Text.literal("Demoliendo «" + borrado.nombre() + "»...").formatted(Formatting.YELLOW), true);
		return 1;
	}

	private static double entre(int ex1, int ez1, int ex2, int ez2) {
		return Math.hypot(ex1 - ex2, ez1 - ez2);
	}

	@Nullable
	public static String motivoCerca(MinecraftServer server, String dimension, BlockPos esquina) {
		List<Bunker> todos = new ArrayList<>(datos(server).lista);
		for (Object[] o : OBRAS) {
			todos.add((Bunker) o[1]);
		}
		Bunker peor = null;
		double dPeor = Double.MAX_VALUE;
		for (Bunker k : todos) {
			if (k.dimension().equals(dimension)) {
				double dd = entre(esquina.getX(), esquina.getZ(), k.ex(), k.ez());
				if (dd < DISTANCIA_MIN && dd < dPeor) {
					dPeor = dd;
					peor = k;
				}
			}
		}
		return peor == null ? null : "Demasiado cerca de «" + peor.nombre() + "» (a " + Math.round(dPeor)
			+ " bloques): entre dos búnkers tiene que haber al menos " + DISTANCIA_MIN + " bloques.";
	}

	private static BitSet solidos(ServerWorld nivel) {
		if (solidoEstructura != null) {
			return solidoEstructura;
		}
		BitSet r = new BitSet(SX * SY * SZ);
		Optional<StructureTemplate> t = nivel.getStructureTemplateManager().getTemplate(ESTRUCTURA);
		if (t.isPresent()) {
			NbtCompound nbt = t.get().writeNbt(new NbtCompound());
			NbtList paleta = nbt.getList("palette", 10);
			if (paleta.isEmpty() && nbt.contains("palettes", 9)) {
				NbtList ps = nbt.getList("palettes", 9);
				if (!ps.isEmpty()) {
					paleta = ps.getList(0);
				}
			}
			BitSet aire = new BitSet();
			for (int k = 0; k < paleta.size(); k++) {
				String n = paleta.getCompound(k).getString("Name");
				if (n.equals("minecraft:air") || n.equals("minecraft:cave_air") || n.equals("minecraft:void_air") || n.equals("minecraft:structure_void")) {
					aire.set(k);
				}
			}
			NbtList bloques = nbt.getList("blocks", 10);
			for (int k = 0; k < bloques.size(); k++) {
				NbtCompound c = bloques.getCompound(k);
				if (!aire.get(c.getInt("state"))) {
					NbtList pos = c.getList("pos", 3);
					if (pos.size() == 3) {
						marcar(r, new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
					}
				}
			}
		}
		solidoEstructura = r;
		return r;
	}

	@Nullable
	static String demoler(MinecraftServer server, Bunker b, @Nullable UUID quien) {
		if (MomentoBunker.usa(b)) {
			return "«" + b.nombre() + "» está en un momento: espera a que termine.";
		}
		ServerWorld nivel = nivel(server, b);
		if (nivel == null || !mascaras(nivel)) {
			return "No se pudo leer la estructura del búnker.";
		}
		Datos d = datos(server);
		if (!d.lista.remove(b)) {
			return "Ese búnker ya no existe.";
		}
		d.markDirty();
		DEMOLICIONES.add(new Demolicion(nivel, b, solidos(nivel), interior, quien, Respaldo.leer(server, b)));
		return null;
	}

	private static void avanzarDemoliciones(MinecraftServer server) {
		Demolicion d = DEMOLICIONES.get(0);
		if (d.paso()) {
			DEMOLICIONES.remove(0);
			if (d.quien != null) {
				ServerPlayerEntity p = server.getPlayerManager().getPlayer(d.quien);
				if (p != null) {
					p.sendMessage(Text.literal("«" + d.bunker.nombre() + "» demolido.").formatted(Formatting.GREEN));
				}
			}
		}
	}

	private static String texto(BlockPos p) {
		return p.getX() + " " + p.getY() + " " + p.getZ();
	}

	private static String dim(String id) {
		return switch (id) {
			case "minecraft:overworld" -> "Overworld";
			case "minecraft:the_nether" -> "Nether";
			case "minecraft:the_end" -> "End";
			default -> id;
		};
	}

	private static boolean mascaras(ServerWorld nivel) {
		if (interior != null) {
			return true;
		}
		Optional<StructureTemplate> t = nivel.getStructureTemplateManager().getTemplate(ESTRUCTURA);
		if (t.isEmpty()) {
			return false;
		}
		BitSet in = new BitSet(SX * SY * SZ);
		BitSet oc = new BitSet(SX * SY * SZ);
		StructurePlacementData s = new StructurePlacementData();
		for (StructureTemplate.StructureBlockInfo info : t.get().getInfosForBlock(BlockPos.ORIGIN, s, Blocks.AIR)) {
			marcar(in, info.pos());
		}
		Block[] propios = {BloquesBunker.LADRILLO, BloquesBunker.ESCALERA, BloquesBunker.PISO, BloquesBunker.PELIGRO, PuertaBunker.BLOQUE, PuertaBunker.BLOQUE_HOJA};
		for (Block bl : propios) {
			for (StructureTemplate.StructureBlockInfo info : t.get().getInfosForBlock(BlockPos.ORIGIN, s, bl)) {
				marcar(oc, info.pos());
			}
		}
		interior = in;
		ocupado = oc;
		return true;
	}

	private static void marcar(BitSet b, BlockPos p) {
		if (p.getX() >= 0 && p.getY() >= 0 && p.getZ() >= 0 && p.getX() < SX && p.getY() < SY && p.getZ() < SZ) {
			b.set(i(p.getX(), p.getY(), p.getZ()));
		}
	}

	/** El búnker en cuyo interior (el aire de dentro, no el de fuera) está esa posición. */
	@Nullable
	public static Bunker interiorDe(ServerWorld nivel, BlockPos p) {
		if (!mascaras(nivel)) {
			return null;
		}
		String dim = nivel.getRegistryKey().getValue().toString();
		for (Bunker b : datos(nivel.getServer()).lista) {
			if (b.dimension().equals(dim) && b.contiene(p) && interior.get(i(p.getX() - b.ex(), p.getY() - b.ey(), p.getZ() - b.ez()))) {
				return b;
			}
		}
		return null;
	}

	/** Saca al jugador por el lado más cercano del búnker. */
	public static void sacar(ServerPlayerEntity p, Bunker b) {
		double x = p.getX();
		double z = p.getZ();
		double aOeste = x - b.ex();
		double aEste = b.ex() + SX - x;
		double aNorte = z - b.ez();
		double aSur = b.ez() + SZ - z;
		double min = Math.min(Math.min(aOeste, aEste), Math.min(aNorte, aSur));
		if (min == aOeste) {
			x = b.ex() - 4.5;
		} else if (min == aEste) {
			x = b.ex() + SX + 3.5;
		} else if (min == aNorte) {
			z = b.ez() - 4.5;
		} else {
			z = b.ez() + SZ + 3.5;
		}
		ServerWorld nivel = p.getServerWorld();
		BlockPos.Mutable q = new BlockPos.Mutable(x, b.ey(), z);
		for (int k = 0; k < 64 && (!nivel.getBlockState(q).isAir() || !nivel.getBlockState(q.up()).isAir()); k++) {
			q.move(0, 1, 0);
		}
		p.teleport(nivel, x, q.getY(), z, p.getYaw(), p.getPitch());
		p.sendMessage(Text.literal("El búnker se ha cerrado."), true);
	}

	/** Si esa posición cae dentro de la caja de algún búnker (dentro o fuera del edificio). */
	public static boolean enCaja(World nivel, BlockPos p) {
		if (!(nivel instanceof ServerWorld sl)) {
			return false;
		}
		String dim = sl.getRegistryKey().getValue().toString();
		for (Bunker b : datos(sl.getServer()).lista) {
			if (b.dimension().equals(dim) && b.contiene(p)) {
				return true;
			}
		}
		return false;
	}

	/** Los bloques del propio búnker no se pueden romper con cráteres ni explosiones. */
	public static boolean protegido(World nivel, BlockPos p, BlockState s) {
		return esBloqueDeBunker(s) && enCaja(nivel, p);
	}

	/** Las cajas (minX, maxX, minZ, maxZ, con margen) de los búnkeres de esa dimensión, para proteger sus columnas enteras. */
	public static int[][] cajas(ServerWorld nivel, int margen) {
		String dim = nivel.getRegistryKey().getValue().toString();
		List<Bunker> todos = new ArrayList<>(datos(nivel.getServer()).lista);
		for (Object[] o : OBRAS) {
			todos.add((Bunker) o[1]);
		}
		List<int[]> out = new ArrayList<>();
		for (Bunker b : todos) {
			if (b.dimension().equals(dim)) {
				out.add(new int[] {b.ex() - margen, b.ex() + SX - 1 + margen, b.ez() - margen, b.ez() + SZ - 1 + margen});
			}
		}
		return out.toArray(new int[0][]);
	}

	/** Si ese punto está a menos de {@code margen} bloques de algún búnker (o de uno en obra). */
	public static boolean cercaDeBunker(ServerWorld nivel, double x, double z, double margen) {
		if (margen <= 0.0) {
			return false;
		}
		String dim = nivel.getRegistryKey().getValue().toString();
		List<Bunker> todos = new ArrayList<>(datos(nivel.getServer()).lista);
		for (Object[] o : OBRAS) {
			todos.add((Bunker) o[1]);
		}
		for (Bunker b : todos) {
			if (b.dimension().equals(dim) && x >= b.ex() - margen && x <= b.ex() + SX + margen && z >= b.ez() - margen && z <= b.ez() + SZ + margen) {
				return true;
			}
		}
		return false;
	}

	private static boolean esBloqueDeBunker(BlockState s) {
		Block b = s.getBlock();
		return b == BloquesBunker.LADRILLO || b == BloquesBunker.ESCALERA || b == BloquesBunker.PISO || b == BloquesBunker.PELIGRO
			|| b == PuertaBunker.BLOQUE || b == PuertaBunker.BLOQUE_HOJA;
	}

	private static boolean privilegiado(PlayerEntity p) {
		return p.isCreative() || p instanceof ServerPlayerEntity sp && sp.hasPermissionLevel(NIVEL_CONSTRUIR);
	}

	private static void avisar(PlayerEntity p) {
		if (p instanceof ServerPlayerEntity sp) {
			long t = sp.getServerWorld().getTime();
			Long ult = AVISOS.get(sp.getUuid());
			if (ult == null || t - ult >= 8L) {
				AVISOS.put(sp.getUuid(), t);
				sp.sendMessage(Text.literal("No puedes colocar bloques en esta zona."), true);
			}
		}
	}

	/** Dentro de un búnker nadie sin permiso pone bloques, cubos ni nada con la mano. */
	private static ActionResult alUsarBloque(PlayerEntity jugador, World mundo, Hand mano, net.minecraft.util.hit.BlockHitResult golpe) {
		BlockPos donde = golpe.getBlockPos().offset(golpe.getSide() == null ? Direction.UP : golpe.getSide());
		if (!enCaja(mundo, golpe.getBlockPos()) && !enCaja(mundo, donde)) {
			return ActionResult.PASS;
		}
		if (privilegiado(jugador)) {
			return ActionResult.PASS;
		}
		ItemStack objeto = jugador.getStackInHand(mano);
		if (objeto.isEmpty()) {
			return ActionResult.PASS;
		}
		if (objeto.getItem() instanceof BlockItem || objeto.getItem() instanceof BucketItem) {
			avisar(jugador);
		}
		return ActionResult.FAIL;
	}

	private static TypedActionResult<ItemStack> alUsarObjeto(PlayerEntity jugador, World mundo, Hand mano) {
		ItemStack objeto = jugador.getStackInHand(mano);
		if (objeto.getItem() instanceof BucketItem && enCaja(mundo, jugador.getBlockPos()) && !privilegiado(jugador)) {
			avisar(jugador);
			return TypedActionResult.fail(objeto);
		}
		return TypedActionResult.pass(objeto);
	}

	private static void alApagar() {
		PENDIENTES.clear();
		OBRAS.clear();
		DEMOLICIONES.clear();
		AVISOS.clear();
		solidoEstructura = null;
		interior = null;
		ocupado = null;
	}

	static Datos datos(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_bunkers");
	}

	/** Un búnker construido: (ex, ey, ez) es su esquina de menor X, Y y Z. */
	public record Bunker(String nombre, String dimension, int ex, int ey, int ez) {
		public double mx() {
			return this.ex + SX / 2.0;
		}

		public double my() {
			return this.ey + SY + 3;
		}

		public double mz() {
			return this.ez + SZ / 2.0;
		}

		public String clave() {
			return this.dimension + "|" + this.ex + "|" + this.ey + "|" + this.ez;
		}

		boolean contiene(BlockPos p) {
			int x = p.getX() - this.ex;
			int y = p.getY() - this.ey;
			int z = p.getZ() - this.ez;
			return x >= 0 && y >= 0 && z >= 0 && x < SX && y < SY && z < SZ;
		}
	}

	static final class Datos extends PersistentState {
		final List<Bunker> lista = new ArrayList<>();

		static Datos cargar(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
			Datos d = new Datos();
			NbtList l = tag.getList("bunkers", 10);
			for (int k = 0; k < l.size(); k++) {
				NbtCompound c = l.getCompound(k);
				d.lista.add(new Bunker(c.getString("nombre"), c.getString("dim"), c.getInt("ex"), c.getInt("ey"), c.getInt("ez")));
			}
			return d;
		}

		@Override
		public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
			NbtList l = new NbtList();
			for (Bunker b : this.lista) {
				NbtCompound c = new NbtCompound();
				c.putString("nombre", b.nombre());
				c.putString("dim", b.dimension());
				c.putInt("ex", b.ex());
				c.putInt("ey", b.ey());
				c.putInt("ez", b.ez());
				l.add(c);
			}
			tag.put("bunkers", l);
			return tag;
		}
	}

	private record Pendiente(String nombre, RegistryKey<World> dimension, BlockPos esquina) {
	}
}
