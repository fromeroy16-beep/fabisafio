package fabisafio.reglas;

import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Palo de envío (el palo del prototipo, un palo con brillo): apuntando a un jugador, clic derecho lo manda al spawn y
 * Shift + clic derecho a su cama. Solo para roleplayers y el dueño (o operadores). /palo lo da.
 */
public final class PaloEnvio {
	private static final String MARCA = "fabisafio_palo_envio";
	private static final double ALCANCE = 64.0;

	private PaloEnvio() {
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(CommandManager.literal("palo")
			.requires(f -> f.getPlayer() != null && puede(f.getPlayer()))
			.executes(c -> dar(c.getSource()))));
		UseItemCallback.EVENT.register((p, w, mano) -> {
			ItemStack s = p.getStackInHand(mano);
			if (!esPalo(s)) {
				return TypedActionResult.pass(s);
			}
			if (w.isClient || !(p instanceof ServerPlayerEntity sp)) {
				return TypedActionResult.success(s);
			}
			if (!puede(sp)) {
				return TypedActionResult.fail(s);
			}
			ServerPlayerEntity obj = apuntado(sp);
			if (obj == null) {
				sp.sendMessage(Text.literal("Apunta a un jugador"), true);
				return TypedActionResult.fail(s);
			}
			enviar(sp, obj, sp.isSneaking());
			return TypedActionResult.success(s);
		});
	}

	private static boolean puede(ServerPlayerEntity p) {
		return p.hasPermissionLevel(2) || Reglas.puedeEspiar(p);
	}

	static boolean esPalo(ItemStack s) {
		if (!s.isOf(Items.STICK)) {
			return false;
		}
		NbtComponent c = s.get(DataComponentTypes.CUSTOM_DATA);
		return c != null && c.copyNbt().getBoolean(MARCA);
	}

	private static int dar(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		if (p == null) {
			return 0;
		}
		ItemStack s = new ItemStack(Items.STICK);
		NbtCompound n = new NbtCompound();
		n.putBoolean(MARCA, true);
		s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(n));
		s.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Palo de envío").styled(x -> x.withItalic(false).withColor(Formatting.LIGHT_PURPLE)));
		s.set(DataComponentTypes.LORE, new LoreComponent(List.of(
			Text.literal("Clic derecho: al spawn").styled(x -> x.withItalic(false).withColor(Formatting.GRAY)),
			Text.literal("Shift + clic derecho: a su cama").styled(x -> x.withItalic(false).withColor(Formatting.GRAY)))));
		s.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
		s.set(DataComponentTypes.RARITY, Rarity.EPIC);
		s.set(DataComponentTypes.MAX_STACK_SIZE, 1);
		if (!p.giveItemStack(s)) {
			p.dropItem(s, false);
		}
		return 1;
	}

	/** El jugador al que apunta (hasta 64 bloques, sin atravesar bloques). */
	private static ServerPlayerEntity apuntado(ServerPlayerEntity p) {
		Vec3d ojo = p.getEyePos();
		Vec3d dir = p.getRotationVec(1.0F);
		HitResult bloque = p.raycast(ALCANCE, 1.0F, false);
		double max = bloque.getType() == HitResult.Type.MISS ? ALCANCE : bloque.getPos().distanceTo(ojo);
		Vec3d fin = ojo.add(dir.multiply(max));
		Box zona = p.getBoundingBox().stretch(dir.multiply(max)).expand(1.0);
		EntityHitResult r = ProjectileUtil.raycast(p, ojo, fin, zona,
			e -> e instanceof ServerPlayerEntity && e != p && !e.isSpectator(), max * max);
		return r != null && r.getEntity() instanceof ServerPlayerEntity sp ? sp : null;
	}

	private static void enviar(ServerPlayerEntity quien, ServerPlayerEntity obj, boolean cama) {
		ServerWorld destino;
		Vec3d pos;
		String a;
		if (cama) {
			BlockPos b = obj.getSpawnPointPosition();
			RegistryKey<World> dim = obj.getSpawnPointDimension();
			destino = b != null ? quien.getServer().getWorld(dim) : null;
			BlockState st = destino != null ? destino.getBlockState(b) : null;
			if (st == null || !(st.getBlock() instanceof BedBlock || st.isOf(Blocks.RESPAWN_ANCHOR))) {
				quien.sendMessage(Text.literal(obj.getGameProfile().getName() + " no tiene cama"), true);
				return;
			}
			pos = new Vec3d(b.getX() + 0.5, b.getY() + (st.getBlock() instanceof BedBlock ? 0.5625 : 1.0), b.getZ() + 0.5);
			a = "su cama";
		} else {
			destino = quien.getServer().getOverworld();
			BlockPos s = destino.getSpawnPos();
			pos = new Vec3d(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
			a = "el spawn";
		}
		sonido(obj);
		obj.teleport(destino, pos.x, pos.y, pos.z, obj.getYaw(), obj.getPitch());
		obj.fallDistance = 0.0F;
		sonido(obj);
		quien.sendMessage(Text.literal(obj.getGameProfile().getName() + " → " + a), true);
	}

	private static void sonido(Entity e) {
		e.getWorld().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
	}
}
