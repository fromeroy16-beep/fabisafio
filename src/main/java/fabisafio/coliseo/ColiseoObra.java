package fabisafio.coliseo;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * Construcción, demolición y reglas del coliseo del Nether: el plano está en {@link ColiseoPlano}.
 * Se construye por tandas (unos 14 ms por tick) para no frenar el servidor; los cofres se llenan al colocarse y
 * quedan sellados hasta que cae el jefe de su sala; al caer, se alza la reja de la sala siguiente.
 */
public final class ColiseoObra {
	/** El punto donde se para quien construye es 5 bloques antes de la puerta del vestíbulo (el porche). */
	private static final int DESPL = 5;
	private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

	private static final class Tarea {
		final String dim;
		final BlockPos o;
		final int giro;
		final boolean demoler;
		final int abiertos;
		final UUID quien;
		int x = ColiseoPlano.X_MIN, y = ColiseoPlano.Y_MIN, z = ColiseoPlano.Z_MIN;

		Tarea(String dim, BlockPos o, int giro, boolean demoler, int abiertos, UUID quien) {
			this.dim = dim;
			this.o = o;
			this.giro = giro;
			this.demoler = demoler;
			this.abiertos = abiertos;
			this.quien = quien;
		}

		int porcentaje() {
			return (y - ColiseoPlano.Y_MIN) * 100 / (ColiseoPlano.Y_MAX - ColiseoPlano.Y_MIN + 1);
		}
	}

	private static Tarea tarea;

	private ColiseoObra() {
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
		ServerTickEvents.END_SERVER_TICK.register(ColiseoObra::alTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> tarea = null);
		Jefes.AL_MORIR.add(ColiseoObra::jefeMuerto);
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (mundo.isClient() || !(mundo instanceof ServerWorld w)) {
				return ActionResult.PASS;
			}
			ColiseoDatos d = ColiseoDatos.get(w.getServer());
			if (!d.construido || !d.dim.equals(dimension(w))) {
				return ActionResult.PASS;
			}
			int[] l = local(d.origen, d.giro, golpe.getBlockPos());
			ColiseoPlano.Cofre c = ColiseoPlano.COFRES.get(BlockPos.asLong(l[0], l[1], l[2]));
			if (c != null && (d.abiertos & (1 << c.sala())) == 0 && !jugador.isCreative()) {
				jugador.sendMessage(Text.literal("Sellado: derrota al jefe de esta sala.").formatted(Formatting.RED), true);
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((mundo, jugador, pos, estado, be) -> {
			if (mundo.isClient() || !(mundo instanceof ServerWorld w) || jugador.isCreative()) {
				return true;
			}
			ColiseoDatos d = ColiseoDatos.get(w.getServer());
			if (!d.construido || !d.dim.equals(dimension(w))) {
				return true;
			}
			int[] l = local(d.origen, d.giro, pos);
			if (l[0] < ColiseoPlano.X_MIN || l[0] > ColiseoPlano.X_MAX || Math.abs(l[2]) > ColiseoPlano.Z_MAX) {
				return true;
			}
			BlockState e = ColiseoPlano.celda(l[0], l[1], l[2], d.abiertos);
			if (e != null && !e.isAir()) {
				jugador.sendMessage(Text.literal("El coliseo no se puede romper.").formatted(Formatting.RED), true);
				return false;
			}
			return true;
		});
	}

	// ---------------------------------------------------------------- coordenadas

	static String dimension(ServerWorld w) {
		return w.getRegistryKey().getValue().toString();
	}

	private static ServerWorld mundoDe(MinecraftServer server, String dim) {
		for (ServerWorld w : server.getWorlds()) {
			if (dimension(w).equals(dim)) {
				return w;
			}
		}
		return null;
	}

	/** De coordenadas locales (x hacia dentro, z a los lados) a las del mundo, según el giro (0 este, 1 sur, 2 oeste, 3 norte). */
	static BlockPos mundo(BlockPos o, int giro, int lx, int ly, int lz) {
		int a = lx + DESPL;
		return switch (giro) {
			case 1 -> new BlockPos(o.getX() - lz, o.getY() + ly, o.getZ() + a);
			case 2 -> new BlockPos(o.getX() - a, o.getY() + ly, o.getZ() - lz);
			case 3 -> new BlockPos(o.getX() + lz, o.getY() + ly, o.getZ() - a);
			default -> new BlockPos(o.getX() + a, o.getY() + ly, o.getZ() + lz);
		};
	}

	/** Lo contrario: de un bloque del mundo a {x, y, z} locales. */
	static int[] local(BlockPos o, int giro, BlockPos p) {
		int dx = p.getX() - o.getX();
		int dz = p.getZ() - o.getZ();
		int a;
		int lz;
		switch (giro) {
			case 1 -> {
				a = dz;
				lz = -dx;
			}
			case 2 -> {
				a = -dx;
				lz = -dz;
			}
			case 3 -> {
				a = -dz;
				lz = dx;
			}
			default -> {
				a = dx;
				lz = dz;
			}
		}
		return new int[] {a - DESPL, p.getY() - o.getY(), lz};
	}

	private static BlockRotation rotacion(int giro) {
		return switch (giro) {
			case 1 -> BlockRotation.CLOCKWISE_90;
			case 2 -> BlockRotation.CLOCKWISE_180;
			case 3 -> BlockRotation.COUNTERCLOCKWISE_90;
			default -> BlockRotation.NONE;
		};
	}

	private static int giroDe(Direction d) {
		return switch (d) {
			case SOUTH -> 1;
			case WEST -> 2;
			case NORTH -> 3;
			default -> 0;
		};
	}

	private static float yawDe(int giro) {
		return switch (giro) {
			case 1 -> 0.0F;
			case 2 -> 90.0F;
			case 3 -> 180.0F;
			default -> -90.0F;
		};
	}

	// ---------------------------------------------------------------- la obra por tandas

	private static void alTick(MinecraftServer server) {
		if (tarea != null) {
			avanzar(server);
		}
		if (server.getTicks() % 60 == 0) {
			ColiseoDatos d = ColiseoDatos.get(server);
			if (d.construido && tarea == null) {
				ServerWorld w = mundoDe(server, d.dim);
				if (w != null) {
					ambiente(w, d);
				}
			}
		}
	}

	private static void avanzar(MinecraftServer server) {
		Tarea t = tarea;
		ServerWorld w = mundoDe(server, t.dim);
		if (w == null) {
			tarea = null;
			return;
		}
		long limite = System.nanoTime() + 14_000_000L;
		BlockRotation rot = rotacion(t.giro);
		int n = 0;
		while (t.y <= ColiseoPlano.Y_MAX) {
			if ((++n & 63) == 0 && System.nanoTime() > limite) {
				break;
			}
			colocar(w, t, rot);
			if (++t.z > ColiseoPlano.Z_MAX) {
				t.z = ColiseoPlano.Z_MIN;
				if (++t.x > ColiseoPlano.X_MAX) {
					t.x = ColiseoPlano.X_MIN;
					t.y++;
				}
			}
		}
		ServerPlayerEntity p = t.quien == null ? null : server.getPlayerManager().getPlayer(t.quien);
		if (t.y > ColiseoPlano.Y_MAX) {
			tarea = null;
			ColiseoDatos d = ColiseoDatos.get(server);
			if (t.demoler) {
				d.construido = false;
				d.abiertos = 0;
				d.markDirty();
			}
			if (p != null) {
				p.sendMessage(Text.literal(t.demoler ? "Coliseo demolido." : "Coliseo listo. Entra por el porche; los palos de jefe se usan dentro de cada sala.")
					.formatted(Formatting.GOLD), false);
			}
		} else if (p != null && server.getTicks() % 40 == 0) {
			p.sendMessage(Text.literal((t.demoler ? "Demoliendo coliseo: " : "Construyendo coliseo: ") + t.porcentaje() + "%").formatted(Formatting.YELLOW), true);
		}
	}

	private static void colocar(ServerWorld w, Tarea t, BlockRotation rot) {
		BlockState st = ColiseoPlano.celda(t.x, t.y, t.z, t.abiertos);
		if (st == null) {
			return;
		}
		BlockPos p = mundo(t.o, t.giro, t.x, t.y, t.z);
		if (p.getY() < w.getBottomY() || p.getY() >= w.getTopY()) {
			return;
		}
		ColiseoPlano.Cofre cofre = t.demoler ? null : ColiseoPlano.COFRES.get(BlockPos.asLong(t.x, t.y, t.z));
		st = t.demoler ? Blocks.AIR.getDefaultState() : st.rotate(rot);
		if (cofre == null && w.getBlockState(p) == st) {
			return;
		}
		w.setBlockState(p, st, FLAGS);
		if (cofre != null) {
			BlockEntity be = w.getBlockEntity(p);
			if (be instanceof ChestBlockEntity c) {
				llenar(w, c, cofre.sala());
			}
		}
	}

	// ---------------------------------------------------------------- botín

	private static void llenar(ServerWorld w, ChestBlockEntity c, int sala) {
		Random r = w.getRandom();
		c.clear();
		int tiradas = sala == 0 ? 3 + r.nextInt(2) : sala == 1 ? 4 + r.nextInt(2) : 5 + r.nextInt(3);
		int monedas = 0;
		for (int i = 0; i < tiradas; i++) {
			ItemStack s = botin(w, r, monedas);
			if (s == null) {
				continue;
			}
			if (s.getItem() == fabisafio.economia.Fabitas.DE_1 || s.getItem() == fabisafio.economia.Fabitas.DE_10) {
				monedas += s.getCount();
			}
			for (int intento = 0; intento < 12; intento++) {
				int slot = r.nextInt(c.size());
				if (c.getStack(slot).isEmpty()) {
					c.setStack(slot, s);
					break;
				}
			}
		}
		c.markDirty();
	}

	private static ItemStack botin(ServerWorld w, Random r, int monedas) {
		int t = r.nextInt(100);
		if (t < 18) {
			Item[] totems = {fabisafio.totem.Totems.NUTRI, fabisafio.totem.Totems.ECUADOR, fabisafio.totem.Totems.FABI};
			int q = r.nextInt(10);
			return new ItemStack(totems[r.nextInt(3)], q < 5 ? 1 : q < 9 ? 2 : 3);
		}
		if (t < 41) {
			int cuantas = Math.min(2 + r.nextInt(5), 15 - monedas);
			if (cuantas <= 0) {
				return null;
			}
			if (r.nextInt(10) < 3) {
				// fabitas verdes solo si ya circulan; si no, lo mismo en fabitas azules
				return fabisafio.economia.Pago.circula(1) ? new ItemStack(fabisafio.economia.Fabitas.DE_10, cuantas)
					: new ItemStack(fabisafio.economia.Fabitas.DE_1, Math.min(64, cuantas * 10));
			}
			return new ItemStack(fabisafio.economia.Fabitas.DE_1, cuantas);
		}
		if (t < 56) {
			return new ItemStack(Items.GOLDEN_APPLE, 1 + r.nextInt(3));
		}
		if (t < 59) {
			return new ItemStack(fabisafio.corazones.Corazones.ROJO, 1);
		}
		if (t < 63) {
			return new ItemStack(fabisafio.corazones.Corazones.ABSORCION, 1);
		}
		if (t < 73) {
			int m = r.nextInt(10);
			if (m < 2) {
				return new ItemStack(fabisafio.aurorita.Aurorita.FRAGMENTO, 1 + r.nextInt(2));
			}
			if (m < 4) {
				return new ItemStack(fabisafio.estelita.Estelita.FRAGMENTO, 1 + r.nextInt(2));
			}
			if (m < 6) {
				return new ItemStack(fabisafio.silvestrita.Silvestrita.FRAGMENTO, 1 + r.nextInt(2));
			}
			if (m < 8) {
				return new ItemStack(r.nextBoolean() ? Items.IRON_INGOT : Items.GOLD_INGOT, 3 + r.nextInt(6));
			}
			return m == 8 ? new ItemStack(Items.DIAMOND, 1 + r.nextInt(2)) : new ItemStack(Items.NETHERITE_SCRAP, 1);
		}
		if (t < 88) {
			Item[] filo = {Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.IRON_AXE, Items.GOLDEN_AXE};
			Item[] otras = {Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_SHOVEL};
			ItemStack s;
			if (r.nextInt(7) < 4) {
				s = new ItemStack(filo[r.nextInt(filo.length)]);
				Esbirros.encantar(w, s, Enchantments.SHARPNESS, 2);
			} else {
				s = new ItemStack(otras[r.nextInt(otras.length)]);
				Esbirros.encantar(w, s, Enchantments.UNBREAKING, 2);
			}
			return s;
		}
		return switch (r.nextInt(3)) {
			case 0 -> new ItemStack(Items.COOKED_PORKCHOP, 4 + r.nextInt(7));
			case 1 -> new ItemStack(Items.ARROW, 8 + r.nextInt(9));
			default -> new ItemStack(Items.GOLD_NUGGET, 6 + r.nextInt(9));
		};
	}

	private static final java.util.Map<UUID, Integer> EDADES = new java.util.HashMap<>();
	private static final java.util.Map<UUID, Long> TIEMPOS = new java.util.HashMap<>();

	/** /coliseo mobs: qué ve el servidor de los mobs de los mods de creepers y criaturas (mods cargados, IA, metas, objetivo). */
	private static int diagMobs(CommandContext<ServerCommandSource> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance();
		ok(ctx, "Mods en el servidor: creepers=" + fl.isModLoaded("fabisafio_creepers") + " creepers_vista=" + fl.isModLoaded("fabisafio_creepers_vista")
			+ " criaturas=" + fl.isModLoaded("fabisafio_criaturas") + " criaturas_vista=" + fl.isModLoaded("fabisafio_criaturas_vista")
			+ " carpet=" + fl.isModLoaded("carpet"));
		ok(ctx, "Tiempo congelado: " + server.getTickManager().isFrozen() + " | velocidad de tick: " + String.format(java.util.Locale.ROOT, "%.1f", server.getTickManager().getTickRate())
			+ " | distancia de simulación: " + server.getPlayerManager().getSimulationDistance());
		Vec3d centro = ctx.getSource().getPosition();
		ServerWorld w = ctx.getSource().getWorld();
		int n = 0;
		for (net.minecraft.entity.Entity e : w.iterateEntities()) {
			if (!(e instanceof MobEntity m)) {
				continue;
			}
			String id = net.minecraft.registry.Registries.ENTITY_TYPE.getId(m.getType()).toString();
			if (!(id.startsWith("fabisafio_creepers:") || id.startsWith("fabisafio_criaturas:")) || m.squaredDistanceTo(centro) > 96.0 * 96.0) {
				continue;
			}
			if (++n > 6) {
				continue;
			}
			int metas = ((fabisafio.mixin.MobEntityMetasAccess) (Object) m).fabisafio$metas().getGoals().size();
			String jar = "?";
			try {
				java.security.CodeSource cs = m.getClass().getProtectionDomain().getCodeSource();
				String u = cs == null ? "?" : cs.getLocation().toString();
				jar = u.substring(Math.max(u.lastIndexOf('/'), u.lastIndexOf('!')) + 1);
				if (jar.isEmpty()) {
					jar = u;
				}
			} catch (RuntimeException ignorado) {
				jar = "?";
			}
			StringBuilder nombres = new StringBuilder();
			for (net.minecraft.entity.ai.goal.PrioritizedGoal pg : ((fabisafio.mixin.MobEntityMetasAccess) (Object) m).fabisafio$metas().getGoals()) {
				if (nombres.length() < 160) {
					nombres.append(pg.getGoal().getClass().getSimpleName()).append(pg.isRunning() ? "*" : "").append(' ');
				}
			}
			Integer antes = EDADES.put(m.getUuid(), m.age);
			Long antesT = TIEMPOS.put(m.getUuid(), server.getTicks() + 0L);
			String delta = antes == null ? "primera vez (repite el comando en 5 s)" : "edad +" + (m.age - antes) + " en " + (server.getTicks() - antesT) + " ticks del servidor";
			ok(ctx, "  jar: " + jar + " | " + delta + " | se procesa: " + w.shouldTickEntity(m.getBlockPos()) + " | metas: " + nombres.toString().trim());
			ok(ctx, id + " | IA apagada: " + m.isAiDisabled() + " | metas: " + metas + " | objetivo: "
				+ (m.getTarget() == null ? "ninguno" : m.getTarget().getName().getString()) + " | suelo: " + m.isOnGround() + " | vel: "
				+ String.format(java.util.Locale.ROOT, "%.2f", m.getVelocity().length()) + " | vida: " + String.format(java.util.Locale.ROOT, "%.0f", m.getHealth())
				+ " | clase: " + m.getClass().getName());
		}
		ok(ctx, n == 0 ? "No hay mobs de creepers/criaturas a menos de 96 bloques." : n + " mob(s) encontrados (muestro hasta 6).");
		return n;
	}

	// ---------------------------------------------------------------- jefes y rejas

	private static void jefeMuerto(ServerWorld w, TipoJefe tipo, Vec3d pos) {
		ColiseoDatos d = ColiseoDatos.get(w.getServer());
		if (!d.construido || !d.dim.equals(dimension(w))) {
			return;
		}
		int[] l = local(d.origen, d.giro, BlockPos.ofFloored(pos));
		int sala = ColiseoPlano.salaJefe(l[0], l[2]);
		int esperada = tipo == TipoJefe.BRUTE ? 0 : tipo == TipoJefe.GOLEM ? 1 : 2;
		if (sala != esperada) {
			return;
		}
		abrir(w, d, sala, true);
	}

	private static void abrir(ServerWorld w, ColiseoDatos d, int sala, boolean avisar) {
		int bit = 1 << sala;
		if ((d.abiertos & bit) != 0) {
			return;
		}
		d.abiertos |= bit;
		d.markDirty();
		int x = ColiseoPlano.REJA_X[sala];
		for (int z = -3; z <= 3; z++) {
			for (int y = 0; y <= 6; y++) {
				w.setBlockState(mundo(d.origen, d.giro, x, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
			}
		}
		Vec3d c = Vec3d.ofCenter(mundo(d.origen, d.giro, x, 2, 0));
		Util.sonido(w, c, SoundEvents.BLOCK_PISTON_EXTEND, 2.0F, 0.6F);
		for (var e : ColiseoPlano.COFRES.entrySet()) {
			if (e.getValue().sala() == sala) {
				BlockPos lp = BlockPos.fromLong(e.getKey());
				BlockPos q = mundo(d.origen, d.giro, lp.getX(), lp.getY() + 1, lp.getZ());
				w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, q.getX() + 0.5, q.getY() + 0.2, q.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.15);
			}
		}
		if (avisar) {
			String msg = sala == 2 ? "¡El tesoro del coliseo está abierto!" : "¡Los cofres de esta sala se abrieron y se alzó la reja!";
			Util.mensaje(w, c, 130.0, Text.literal(msg).formatted(Formatting.GOLD, Formatting.BOLD));
		}
	}

	// ---------------------------------------------------------------- esbirros de ambiente

	private static void ambiente(ServerWorld w, ColiseoDatos d) {
		if (Jefes.numEsbirros() > 90) {
			return;
		}
		Random r = w.getRandom();
		for (ServerPlayerEntity p : new ArrayList<>(w.getPlayers())) {
			if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
				continue;
			}
			int[] l = local(d.origen, d.giro, p.getBlockPos());
			int sala = ColiseoPlano.salaJefe(l[0], l[2]);
			if (sala < 0 || l[1] < -1 || l[1] > 8 || (d.abiertos & (1 << sala)) != 0) {
				continue;
			}
			TipoJefe tipo = sala == 0 ? TipoJefe.BRUTE : sala == 1 ? TipoJefe.GOLEM : TipoJefe.REY;
			if (Jefes.hayJefe(tipo)) {
				continue;
			}
			List<MobEntity> cerca = w.getEntitiesByClass(MobEntity.class, p.getBoundingBox().expand(26.0), m -> m.getCommandTags().contains("fab_amb"));
			if (cerca.size() >= 4 || r.nextInt(2) == 0) {
				continue;
			}
			double ang = r.nextDouble() * Math.PI * 2.0;
			double dist = 10.0 + r.nextDouble() * 8.0;
			int lx = l[0] + (int) Math.round(Math.cos(ang) * dist);
			int lz = l[2] + (int) Math.round(Math.sin(ang) * dist);
			if (!dentroSeguro(sala, lx, lz)) {
				continue;
			}
			BlockPos q = mundo(d.origen, d.giro, lx, 0, lz);
			Vec3d pos = new Vec3d(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
			MobEntity m;
			if (sala == 1 && r.nextBoolean()) {
				m = Esbirros.cuboMagma(w, pos);
			} else if (r.nextInt(10) < 6) {
				m = Esbirros.gladiador(w, pos);
			} else {
				m = Esbirros.ballestero(w, pos);
			}
			if (m != null) {
				m.addCommandTag("fab_amb");
				Esbirros.forzarObjetivo(m, p);
			}
		}
	}

	private static boolean dentroSeguro(int sala, int lx, int lz) {
		return switch (sala) {
			case 0 -> lx >= 15 && lx <= 51 && Math.abs(lz) <= 18;
			case 1 -> lx >= 66 && lx <= 110 && Math.abs(lz) <= 22;
			default -> (lx - ColiseoPlano.CX) * (lx - ColiseoPlano.CX) + lz * lz <= 26 * 26;
		};
	}

	// ---------------------------------------------------------------- comandos

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("coliseo").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("build").executes(ColiseoObra::build))
			.then(CommandManager.literal("delete").executes(ColiseoObra::delete))
			.then(CommandManager.literal("reiniciar").executes(ColiseoObra::reiniciar))
			.then(CommandManager.literal("ir").executes(ColiseoObra::ir))
			.then(CommandManager.literal("estado").executes(ColiseoObra::estado))
			.then(CommandManager.literal("jefes").executes(ctx -> {
				java.util.List<String> l = Jefes.diagnostico();
				if (l.isEmpty()) {
					return error(ctx, "No hay jefes cargados.");
				}
				for (String x : l) {
					ok(ctx, x);
				}
				return l.size();
			}))
			.then(CommandManager.literal("mobs").executes(ColiseoObra::diagMobs))
			.then(CommandManager.literal("abrir").executes(ColiseoObra::abrirTodo))
			.then(CommandManager.literal("jefe")
				.then(CommandManager.literal("brute").executes(ctx -> jefe(ctx, TipoJefe.BRUTE)))
				.then(CommandManager.literal("golem").executes(ctx -> jefe(ctx, TipoJefe.GOLEM)))
				.then(CommandManager.literal("rey").executes(ctx -> jefe(ctx, TipoJefe.REY)))));
	}

	private static int error(CommandContext<ServerCommandSource> ctx, String msg) {
		ctx.getSource().sendError(Text.literal(msg));
		return 0;
	}

	private static void ok(CommandContext<ServerCommandSource> ctx, String msg) {
		ctx.getSource().sendFeedback(() -> Text.literal(msg), false);
	}

	private static int build(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
		MinecraftServer server = ctx.getSource().getServer();
		ColiseoDatos d = ColiseoDatos.get(server);
		if (tarea != null) {
			return error(ctx, "Ya hay una obra del coliseo en marcha.");
		}
		if (d.construido) {
			return error(ctx, "Ya hay un coliseo. Usa /coliseo ir para ir a él, /coliseo reiniciar para dejarlo como nuevo o /coliseo delete para quitarlo.");
		}
		ServerWorld w = p.getServerWorld();
		BlockPos o = p.getBlockPos();
		if (o.getY() - 4 < w.getBottomY() || o.getY() + ColiseoPlano.HA + 4 >= w.getTopY()) {
			return error(ctx, "Aquí no cabe: el coliseo mide " + (ColiseoPlano.HA + 2) + " de alto. Busca un sitio más bajo.");
		}
		d.dim = dimension(w);
		d.origen = o;
		d.giro = giroDe(p.getHorizontalFacing());
		d.abiertos = 0;
		d.construido = true;
		d.markDirty();
		tarea = new Tarea(d.dim, o, d.giro, false, 0, p.getUuid());
		ok(ctx, "Construyendo el coliseo hacia donde miras (unos 218 bloques de largo y 77 de ancho). Dura unos segundos; entra por el porche.");
		return 1;
	}

	private static int delete(CommandContext<ServerCommandSource> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		ColiseoDatos d = ColiseoDatos.get(server);
		if (!d.construido) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		Jefes.purgar(server);
		UUID quien = ctx.getSource().getEntity() == null ? null : ctx.getSource().getEntity().getUuid();
		tarea = new Tarea(d.dim, d.origen, d.giro, true, 0, quien);
		ok(ctx, "Demoliendo el coliseo (se borra todo su volumen y los jefes).");
		return 1;
	}

	private static int reiniciar(CommandContext<ServerCommandSource> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		ColiseoDatos d = ColiseoDatos.get(server);
		if (!d.construido) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		if (tarea != null) {
			return error(ctx, "Ya hay una obra del coliseo en marcha.");
		}
		Jefes.purgar(server);
		d.abiertos = 0;
		d.markDirty();
		UUID quien = ctx.getSource().getEntity() == null ? null : ctx.getSource().getEntity().getUuid();
		tarea = new Tarea(d.dim, d.origen, d.giro, false, 0, quien);
		ok(ctx, "Reiniciando el coliseo: rejas cerradas, cofres sellados y rellenados, y obra reparada.");
		return 1;
	}

	private static int ir(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
		ColiseoDatos d = ColiseoDatos.get(ctx.getSource().getServer());
		ServerWorld w = d.construido ? mundoDe(ctx.getSource().getServer(), d.dim) : null;
		if (w == null) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		p.teleport(w, d.origen.getX() + 0.5, d.origen.getY(), d.origen.getZ() + 0.5, yawDe(d.giro), 0.0F);
		return 1;
	}

	private static int estado(CommandContext<ServerCommandSource> ctx) {
		ColiseoDatos d = ColiseoDatos.get(ctx.getSource().getServer());
		if (!d.construido) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		String[] nombres = {"Brute", "Gólem", "Rey Wither"};
		StringBuilder sb = new StringBuilder("Coliseo en " + d.dim + " entrada " + d.origen.getX() + " " + d.origen.getY() + " " + d.origen.getZ() + ". Vencidos:");
		for (int i = 0; i < 3; i++) {
			sb.append(' ').append(nombres[i]).append((d.abiertos & (1 << i)) != 0 ? " sí" : " no").append(i < 2 ? "," : "");
		}
		if (tarea != null) {
			sb.append(". Obra en marcha: ").append(tarea.porcentaje()).append('%');
		}
		ok(ctx, sb.toString());
		return 1;
	}

	private static int abrirTodo(CommandContext<ServerCommandSource> ctx) {
		MinecraftServer server = ctx.getSource().getServer();
		ColiseoDatos d = ColiseoDatos.get(server);
		ServerWorld w = d.construido ? mundoDe(server, d.dim) : null;
		if (w == null) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		for (int i = 0; i < 3; i++) {
			abrir(w, d, i, false);
		}
		ok(ctx, "Rejas abiertas y cofres desbloqueados.");
		return 1;
	}

	private static int jefe(CommandContext<ServerCommandSource> ctx, TipoJefe tipo) {
		MinecraftServer server = ctx.getSource().getServer();
		ColiseoDatos d = ColiseoDatos.get(server);
		ServerWorld w = d.construido ? mundoDe(server, d.dim) : null;
		if (w == null) {
			return error(ctx, "No hay ningún coliseo construido.");
		}
		int lx = tipo == TipoJefe.BRUTE ? 33 : tipo == TipoJefe.GOLEM ? 88 : ColiseoPlano.CX;
		BlockPos q = mundo(d.origen, d.giro, lx, 0, 0);
		Jefes.invocar(w, new Vec3d(q.getX() + 0.5, q.getY(), q.getZ() + 0.5), tipo);
		ok(ctx, tipo.nombre + " invocado en el centro de su sala.");
		return 1;
	}
}
