package fabisafio.montana;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * La montaña del spawn: aparece sola al crear el mundo, en el centro (0, 0).
 * El spawn queda en la cima, el mundo llega a 1500 bloques desde el centro y la montaña no se puede romper ni tocar
 * (salvo los operadores).
 */
public final class Montana {
	/** Radio de la montaña, contado desde el centro: es lo único que se reemplaza del terreno (sin explanada de sobra). */
	public static final int RADIO = 110;
	/** Hasta dónde llega la protección (no se rompe ni se pone nada): igual que la montaña. */
	public static final int PROTEGIDO = RADIO;
	/** Cuánto más allá de la rampa tampoco crecen árboles (lo que ocupa la copa de un árbol grande). */
	public static final int SIN_ARBOLES_EXTRA = 12;
	/** Rampa que une el pie de la montaña con el terreno de siempre (se cuenta hacia afuera desde el radio). */
	public static final int FALDA = 32;
	/** Hasta dónde llega el mundo, desde el centro. */
	public static final int BORDE = 1500;
	/** Altura mínima y máxima del suelo de la montaña (se apoya en el terreno que haya en el centro). */
	public static final int BASE_MIN = 64, BASE_MAX = 120;

	/** Verdadero cuando este mundo tiene la montaña: recién ahí se protege. */
	public static volatile boolean activa;
	/** Y del suelo de la montaña en este mundo (se calcula una vez al abrirlo). */
	public static volatile int baseY = Integer.MIN_VALUE;
	/** Cuántos mobs hostiles se frenaron desde que arrancó el servidor (para comprobar que la regla funciona con /montana). */
	public static volatile int frenados;

	private static final Logger LOG = LoggerFactory.getLogger("fabisafio_montana");

	private Montana() {
	}

	public static Identifier id() {
		return Identifier.of("fabisafio", "montana");
	}

	public static void registrar() {
		Registry.register(Registries.FEATURE, id(), new MontanaFeature());
		// va en el último paso de la generación para pisar árboles y relieve del terreno normal
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.TOP_LAYER_MODIFICATION,
			RegistryKey.of(RegistryKeys.PLACED_FEATURE, id()));
		PlayerBlockBreakEvents.BEFORE.register((w, p, pos, estado, be) -> !(protegido(w, pos) && !puedeEditar(p)));
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(
			CommandManager.literal("montana").requires(f -> f.hasPermissionLevel(2)).executes(c -> {
				String texto = !activa
					? "Montaña: este mundo no la tiene (sin protección ni regla de mobs)"
					: "Montaña: activa. Suelo en Y=" + baseY + ". Protegida hasta " + PROTEGIDO + " bloques del centro; sin aparición natural de hostiles hasta "
						+ RADIO + " bloques (desde Y=" + (baseY - 6) + "). Mobs frenados desde que arrancó el servidor: " + frenados;
				c.getSource().sendFeedback(() -> Text.literal(texto), false);
				return 1;
			})));
		ServerLifecycleEvents.SERVER_STARTED.register(Montana::alIniciar);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			activa = false;
			baseY = Integer.MIN_VALUE;
			frenados = 0;
		});
	}

	/** Operadores, roleplayers (y el dueño de un mundo de un jugador) sí pueden tocar la montaña. */
	public static boolean puedeEditar(PlayerEntity p) {
		if (p == null) {
			return false;
		}
		if (p.hasPermissionLevel(2) || roleplayer(p)) {
			return true;
		}
		MinecraftServer s = p.getServer();
		return s != null && s.isHost(p.getGameProfile());
	}

	private static java.lang.reflect.Method roles;
	private static boolean rolesBuscado;

	/** Roleplayer de /reglas o de /roleplay, preguntado al Fabisafío principal (si no está, nadie lo es). */
	private static boolean roleplayer(PlayerEntity p) {
		if (!rolesBuscado) {
			rolesBuscado = true;
			try {
				roles = Class.forName("fabisafio.reglas.Roles", true, Montana.class.getClassLoader()).getMethod("esRoleplayer", PlayerEntity.class);
			} catch (Throwable t) {
				roles = null;
			}
		}
		try {
			return roles != null && Boolean.TRUE.equals(roles.invoke(null, p));
		} catch (Throwable t) {
			return false;
		}
	}

	/** ¿Aquí no debe crecer ningún árbol al generar el mundo? Vale para la montaña, su rampa y un margen del ancho de una copa. */
	public static boolean sinArboles(net.minecraft.world.StructureWorldAccess w, BlockPos p) {
		long x = p.getX(), z = p.getZ();
		long r = (long) RADIO + FALDA + SIN_ARBOLES_EXTRA;
		if (x * x + z * z > r * r) {
			return false;
		}
		try {
			return w.toServerWorld().getRegistryKey() == World.OVERWORLD;
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** ¿Esta posición está dentro de la montaña protegida? */
	public static boolean protegido(World w, BlockPos p) {
		if (!activa || w == null || w.getRegistryKey() != World.OVERWORLD) {
			return false;
		}
		long x = p.getX(), z = p.getZ();
		return x * x + z * z <= (long) PROTEGIDO * PROTEGIDO;
	}

	/**
	 * ¿Aquí no deben aparecer mobs hostiles por sí solos? Vale para la montaña y su explanada, desde un poco bajo el suelo hacia
	 * arriba (las cuevas profundas de abajo siguen igual). Solo frena la aparición natural: lo que hacen aparecer los eventos de
	 * la ruleta, los comandos o los huevos no pasa por aquí.
	 */
	public static boolean sinSpawnNatural(World w, BlockPos p) {
		if (!activa || w == null || w.getRegistryKey() != World.OVERWORLD) {
			return false;
		}
		long x = p.getX(), z = p.getZ();
		return x * x + z * z <= (long) RADIO * RADIO && p.getY() >= baseY - 6;
	}

	/** Y del suelo de la montaña: el del terreno natural en el centro, entre 64 y 120. Siempre da lo mismo para un mundo. */
	public static int base(HeightLimitView w, ChunkGenerator g, NoiseConfig ruido) {
		try {
			int h = g.getHeight(0, 0, Heightmap.Type.OCEAN_FLOOR_WG, w, ruido);
			return Math.max(BASE_MIN, Math.min(BASE_MAX, h));
		} catch (RuntimeException e) {
			return BASE_MIN;
		}
	}

	public static int base(ServerWorld w) {
		return base(w, w.getChunkManager().getChunkGenerator(), w.getChunkManager().getNoiseConfig());
	}

	/** Al abrir un mundo con la montaña: spawn en la cima, borde a 1500 (una sola vez) y protección encendida. */
	private static void alIniciar(MinecraftServer s) {
		try {
			ServerWorld w = s.getOverworld();
			Path marca = s.getSavePath(WorldSavePath.ROOT).resolve("fabisafio_montana.txt");
			if (Files.exists(marca)) {
				baseY = base(w);
				activa = true;
				// mundos hechos con el borde anterior (2500): se pasa una sola vez al actual; si después alguien lo cambia a mano, se respeta
				if (!Files.readString(marca, StandardCharsets.UTF_8).contains("borde=" + BORDE)) {
					WorldBorder b = w.getWorldBorder();
					b.setCenter(0.0, 0.0);
					b.setSize(2.0 * BORDE);
					Files.writeString(marca, "ok\nborde=" + BORDE + "\n", StandardCharsets.UTF_8);
					LOG.info("[montana] borde del mundo puesto a {} bloques desde el centro", BORDE);
				}
				LOG.info("[montana] activa: suelo en Y={}, protegida hasta {} bloques, sin aparición natural de hostiles hasta {}", baseY, PROTEGIDO, RADIO);
				return;
			}
			MontanaDatos d = MontanaDatos.get();
			int base = base(w);
			// el centro de la cima es de ladrillo cincelado; así se sabe que la montaña de verdad está en este mundo
			if (!w.getBlockState(new BlockPos(0, base + d.cima - 1, 0)).isOf(Blocks.CHISELED_STONE_BRICKS)) {
				LOG.info("[montana] este mundo no tiene la montaña (se creó antes del mod): sin protección ni spawn arriba");
				return;
			}
			w.setSpawnPos(new BlockPos(0, base + d.cima, 0), 0.0F);
			w.getGameRules().get(GameRules.SPAWN_RADIUS).set(0, s);
			WorldBorder b = w.getWorldBorder();
			b.setCenter(0.0, 0.0);
			b.setSize(2.0 * BORDE);
			Files.writeString(marca, "ok\nborde=" + BORDE + "\n", StandardCharsets.UTF_8);
			baseY = base;
			activa = true;
			LOG.info("[montana] spawn en la cima (0, {}, 0), borde a {} bloques, montaña protegida", base + d.cima, BORDE);
		} catch (IOException | RuntimeException e) {
			LOG.error("[montana] no se pudo preparar el mundo", e);
		}
	}
}
