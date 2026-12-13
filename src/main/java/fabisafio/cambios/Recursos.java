package fabisafio.cambios;

import fabisafio.red.CambiosS2C;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.SnowGolemEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Pestaña Recursos del naranja. Valores iguales al prototipo. */
public final class Recursos {
	/** Lo que el cliente sabe de los cambios activos (para Sin leche). */
	public static volatile Set<String> activosCliente = Set.of();
	private static final int TICKS_OJOS = 180 * 20;
	private static final float DANO_PUERTA = 1.0E12F;
	private static final Map<UUID, Integer> AIRE = new HashMap<>();

	private Recursos() {
	}

	static void registrar() {
		UseEntityCallback.EVENT.register((jugador, world, mano, entidad, golpe) -> {
			if (entidad instanceof CowEntity && jugador.getStackInHand(mano).isOf(Items.BUCKET) && sinLeche(world)) {
				return ActionResult.FAIL;
			}
			if (entidad instanceof net.minecraft.entity.passive.MerchantEntity && activoEn(world, "sin-comercio") && !esDeFabisafio(entidad)) {
				if (!world.isClient()) {
					jugador.sendMessage(net.minecraft.text.Text.literal("No quiere comerciar"), true);
				}
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		// Sin encantamientos: la mesa de encantamientos no abre
		UseBlockCallback.EVENT.register((jugador, world, mano, golpe) -> {
			if (activoEn(world, "sin-encantamientos") && world.getBlockState(golpe.getBlockPos()).isOf(net.minecraft.block.Blocks.ENCHANTING_TABLE)) {
				if (!world.isClient()) {
					jugador.sendMessage(net.minecraft.text.Text.literal("Peñis maldijo la magia: no se puede encantar"), true);
				}
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerPlayNetworking.send(handler.player, new CambiosS2C(Cambios.activos())));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> AIRE.remove(handler.getPlayer().getUuid()));
	}

	private static boolean sinLeche(World w) {
		return activoEn(w, "sin-leche");
	}

	private static boolean activoEn(World w, String id) {
		return w.isClient() ? activosCliente.contains(id) : Cambios.activo(id);
	}

	/** El Aldeano Fabisafío (y cualquier criatura de los mods de Fabisafío) sigue comerciando. */
	private static boolean esDeFabisafio(Entity e) {
		return net.minecraft.registry.Registries.ENTITY_TYPE.getId(e.getType()).getNamespace().startsWith("fabisafio");
	}

	static void avisarClientes(MinecraftServer server) {
		CambiosS2C m = new CambiosS2C(Cambios.activos());
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, m);
		}
	}

	static void alActivar(MinecraftServer server, String id) {
		switch (id) {
			case "sin-regeneracion" -> server.getGameRules().get(GameRules.NATURAL_REGENERATION).set(false, server);
			case "respirar-bajo-agua" -> llenarPuertasConAgua(server);
			case "extincion-animales" -> {
				for (ServerWorld w : server.getWorlds()) {
					List<AnimalEntity> victimas = new ArrayList<>();
					for (Entity e : w.iterateEntities()) {
						if (e instanceof AnimalEntity a && extinguible(a)) {
							victimas.add(a);
						}
					}
					victimas.forEach(Entity::discard);
				}
			}
			default -> {
			}
		}
	}

	static void alQuitar(MinecraftServer server, String id) {
		if ("sin-regeneracion".equals(id)) {
			server.getGameRules().get(GameRules.NATURAL_REGENERATION).set(true, server);
		}
	}

	/** ServerWorld.spawnEntity: entidades nuevas que estos cambios no dejan aparecer. */
	public static boolean bloquear(Entity e) {
		if (e instanceof SnowGolemEntity || e instanceof IronGolemEntity g && g.isPlayerCreated()) {
			return Cambios.activo("sin-golems");
		}
		if (e instanceof AnimalEntity a) {
			return extinguible(a) && Cambios.activo("extincion-animales");
		}
		if (e instanceof ItemEntity item && item.getStack().isIn(ItemTags.SAPLINGS) && item.getOwner() == null && Cambios.activo("sin-brotes")) {
			return hayHojasCerca(item.getWorld(), item.getBlockPos());
		}
		return false;
	}

	/** Animales que ya estaban guardados en el mundo también desaparecen. */
	static void alCargar(Entity e) {
		if (e instanceof AnimalEntity a && extinguible(a) && Cambios.activo("extincion-animales")) {
			Cambios.despues(1, () -> {
				if (!a.isRemoved()) {
					a.discard();
				}
			});
		}
	}

	private static boolean extinguible(AnimalEntity a) {
		if (a instanceof Monster || a.hasCustomName() || a.isLeashed()) {
			return false;
		}
		if (a instanceof TameableEntity m && m.isTamed()) {
			return false;
		}
		return !(a instanceof AbstractHorseEntity c && c.isTame());
	}

	private static boolean hayHojasCerca(World w, BlockPos c) {
		for (BlockPos p : BlockPos.iterate(c.add(-1, -1, -1), c.add(1, 1, 1))) {
			if (w.getBlockState(p).isIn(BlockTags.LEAVES)) {
				return true;
			}
		}
		return false;
	}

	/** La manzana de oro (y la encantada) ya no dan Absorción. */
	public static void alComerManzana(ServerPlayerEntity j) {
		if (Cambios.activo("sin-absorcion")) {
			j.removeStatusEffect(StatusEffects.ABSORPTION);
		}
	}

	/** Botón/puerta: true si es una puerta que hay que castigar. */
	static boolean esPuertaDeMano(BlockState s) {
		return s.getBlock() instanceof DoorBlock && !s.isOf(Blocks.IRON_DOOR);
	}

	static float danoPuerta() {
		return DANO_PUERTA;
	}

	/** Cada tick, por jugador. */
	static void tick(ServerPlayerEntity j) {
		boolean vivo = j.isAlive() && !j.isCreative() && !j.isSpectator();
		if (vivo && Cambios.activo("respirar-bajo-agua")) {
			respirar(j);
		}
		ahogamiento(j, vivo);
		if (vivo && j.age % 5 == 0 && Cambios.activo("mis-ojos")) {
			misOjos(j);
		}
		if (j.age % 100 == 0 && Cambios.activo("sin-regeneracion")) {
			GameRules.BooleanRule r = j.getServer().getGameRules().get(GameRules.NATURAL_REGENERATION);
			if (r.get()) {
				r.set(false, j.getServer());
			}
		}
	}

	/** Puertas y trampillas ya no guardan aire bajo el agua. */
	private static void respirar(ServerPlayerEntity j) {
		World w = j.getWorld();
		BlockPos ojos = BlockPos.ofFloored(j.getEyePos());
		BlockState s = w.getBlockState(ojos);
		if (!(s.getBlock() instanceof DoorBlock || s.getBlock() instanceof TrapdoorBlock) || !vanilla(s)) {
			return;
		}
		boolean aguaEncima = w.getFluidState(ojos.up()).isIn(FluidTags.WATER);
		if (!aguaEncima && s.getBlock() instanceof DoorBlock && s.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
			aguaEncima = w.getBlockState(ojos.up()).getBlock() instanceof DoorBlock && w.getFluidState(ojos.up(2)).isIn(FluidTags.WATER);
		}
		if (s.getFluidState().isEmpty() && aguaEncima && !StatusEffectUtil.hasWaterBreathing(j)) {
			int respiracion = (int) Math.round(j.getAttributeValue(EntityAttributes.GENERIC_OXYGEN_BONUS));
			boolean pierde = respiracion <= 0 || j.getRandom().nextInt(respiracion + 1) == 0;
			int aire = j.getAir() - (pierde ? 5 : 4);
			if (aire <= -20) {
				aire = 0;
				j.damage(j.getDamageSources().drown(), 2.0F);
			}
			j.setAir(aire);
		}
	}

	private static void ahogamiento(ServerPlayerEntity j, boolean vivo) {
		UUID id = j.getUuid();
		if (!vivo || !Cambios.activo("ahogamiento-aumentado")) {
			AIRE.remove(id);
			return;
		}
		int aire = j.getAir();
		Integer antes = AIRE.get(id);
		if (antes != null && aire < antes) {
			aire = Math.max(-19, aire - 4);
			j.setAir(aire);
		}
		AIRE.put(id, aire);
	}

	/** Mirar al Sol: Miopía y Daltonismo por 3 minutos. */
	private static void misOjos(ServerPlayerEntity j) {
		ServerWorld w = j.getServerWorld();
		if (w.getRegistryKey() != World.OVERWORLD || w.isRaining() || j.hasStatusEffect(StatusEffects.BLINDNESS)) {
			return;
		}
		float angulo = w.getSkyAngle(1.0F) * (float) (Math.PI * 2);
		Vec3d sol = new Vec3d(-MathHelper.sin(angulo), MathHelper.cos(angulo), 0.0);
		if (sol.y < 0.05 || j.getRotationVec(1.0F).dotProduct(sol) < 0.985) {
			return;
		}
		Vec3d ojos = j.getEyePos();
		BlockHitResult golpe = w.raycast(new RaycastContext(ojos, ojos.add(sol.multiply(128.0)), RaycastContext.ShapeType.VISUAL,
			RaycastContext.FluidHandling.NONE, j));
		if (golpe.getType() == HitResult.Type.MISS) {
			j.addStatusEffect(new StatusEffectInstance(Ojos.MIOPIA, TICKS_OJOS, 0, false, false, false));
			j.addStatusEffect(new StatusEffectInstance(Ojos.DALTONISMO, TICKS_OJOS, 0, false, false, false));
		}
	}

	private static boolean vanilla(BlockState s) {
		return "minecraft".equals(Registries.BLOCK.getId(s.getBlock()).getNamespace());
	}

	/** Al activar Respirar bajo el agua: puertas y trampillas junto al agua (32 bloques alrededor de cada jugador) se llenan. */
	private static void llenarPuertasConAgua(MinecraftServer server) {
		int radio = 32;
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerWorld w = j.getServerWorld();
			BlockPos c = j.getBlockPos();
			int y0 = Math.max(w.getBottomY(), c.getY() - radio), y1 = Math.min(w.getTopY() - 1, c.getY() + radio);
			BlockPos.Mutable p = new BlockPos.Mutable(), q = new BlockPos.Mutable();
			for (int x = c.getX() - radio; x <= c.getX() + radio; x++) {
				for (int z = c.getZ() - radio; z <= c.getZ() + radio; z++) {
					if (!w.isChunkLoaded(x >> 4, z >> 4)) {
						continue;
					}
					for (int y = y0; y <= y1; y++) {
						BlockState s = w.getBlockState(p.set(x, y, z));
						boolean puerta = s.getBlock() instanceof DoorBlock;
						if ((puerta || s.getBlock() instanceof TrapdoorBlock) && vanilla(s) && s.contains(Properties.WATERLOGGED) && !s.get(Properties.WATERLOGGED)) {
							for (Direction d : Direction.values()) {
								q.set(p).move(d);
								if ((!puerta || !(w.getBlockState(q).getBlock() instanceof DoorBlock)) && w.getFluidState(q).isIn(FluidTags.WATER)) {
									w.setBlockState(p, s.with(Properties.WATERLOGGED, true), 2);
									w.scheduleFluidTick(p, Fluids.WATER, Fluids.WATER.getTickRate(w));
									break;
								}
							}
						}
					}
				}
			}
		}
	}
}
