package fabisafio.cambios;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Pestaña Daño del naranja. Valores iguales al prototipo. */
public final class Danos {
	private static final float DANO_MAGMA = 1.0E8F;
	private static final float DANO_PLACA = 1.0E12F;
	private static final float DANO_BOTON = 4.0E27F;
	private static final Map<UUID, Long> PERLAS = new HashMap<>();
	private static final Set<UUID> ARDIENDO = new HashSet<>();
	private static final Map<UUID, BlockPos> PLACAS = new HashMap<>();

	private Danos() {
	}

	static void registrar() {
		UseBlockCallback.EVENT.register((jugador, world, mano, golpe) -> {
			if (!world.isClient() && mano == Hand.MAIN_HAND && jugador instanceof ServerPlayerEntity j && !j.isCreative() && !j.isSpectator()
				&& Cambios.activo("dano-boton") && world.getBlockState(golpe.getBlockPos()).isIn(BlockTags.BUTTONS)
				&& (!j.shouldCancelInteraction() || j.getMainHandStack().isEmpty() && j.getOffHandStack().isEmpty())) {
				j.damage(letal(j, "boton", " murió al pulsar un botón"), DANO_BOTON);
			} else if (!world.isClient() && mano == Hand.MAIN_HAND && jugador instanceof ServerPlayerEntity j && !j.isCreative() && !j.isSpectator()
				&& Cambios.activo("dano-puertas") && Recursos.esPuertaDeMano(world.getBlockState(golpe.getBlockPos()))
				&& (!j.shouldCancelInteraction() || j.getMainHandStack().isEmpty() && j.getOffHandStack().isEmpty())) {
				j.damage(letal(j, "puerta", " murió al abrir una puerta"), Recursos.danoPuerta());
			}
			return ActionResult.PASS;
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUuid();
			PERLAS.remove(id);
			ARDIENDO.remove(id);
			PLACAS.remove(id);
		});
	}

	/** La perla acaba de aterrizar: el daño de caída de este tick es suyo. */
	public static void marcarPerla(ServerPlayerEntity j) {
		PERLAS.put(j.getUuid(), j.getWorld().getTime());
	}

	private static boolean eraPerla(LivingEntity v) {
		Long tick = PERLAS.remove(v.getUuid());
		return tick != null && tick == v.getWorld().getTime();
	}

	/** Llamado al empezar LivingEntity.damage en un jugador del servidor. */
	static float alRecibirDano(ServerPlayerEntity j, DamageSource s, float dano) {
		if (s.isOf(DamageTypes.IN_FIRE) || s.isOf(DamageTypes.ON_FIRE) || s.isOf(DamageTypes.LAVA)) {
			if (Cambios.activo("dano-lava-fuego")) {
				dano *= 3.0F;
			}
			if (Cambios.activo("dano-fuego-lava-x10")) {
				dano *= 10.0F;
			}
		} else if (s.isOf(DamageTypes.DROWN)) {
			if (Cambios.activo("ahogamiento-aumentado")) {
				dano *= 10.0F;
			}
		} else if (s.isOf(DamageTypes.FALL)) {
			if (eraPerla(j)) {
				if (Cambios.activo("perla")) {
					dano *= 2.0F;
				}
				if (Cambios.activo("perla-ignora-armadura")) {
					// se anula aquí y se aplica en seguida con un daño que no mira la armadura
					float directo = dano;
					Cambios.despues(1, () -> {
						if (j.isAlive() && !j.isRemoved()) {
							j.damage(fuente(j, "fall", null), directo);
						}
					});
					return 0.0F;
				}
			} else if (Cambios.activo("dano-caida")) {
				dano *= 2.0F;
			}
		}
		return dano;
	}

	/** Cada tick, por jugador. */
	static void tick(ServerPlayerEntity j) {
		boolean vivo = j.isAlive() && !j.isCreative() && !j.isSpectator();
		if (vivo && Cambios.activo("magma")) {
			magma(j);
		}
		fuegoNether(j, vivo);
		placa(j, vivo);
	}

	private static void magma(ServerPlayerEntity j) {
		Box caja = j.getBoundingBox().expand(0.002);
		BlockPos.Mutable pos = new BlockPos.Mutable();
		for (int x = MathHelper.floor(caja.minX); x <= MathHelper.floor(caja.maxX); x++) {
			for (int y = MathHelper.floor(caja.minY); y <= MathHelper.floor(caja.maxY); y++) {
				for (int z = MathHelper.floor(caja.minZ); z <= MathHelper.floor(caja.maxZ); z++) {
					if (j.getWorld().getBlockState(pos.set(x, y, z)).isOf(Blocks.MAGMA_BLOCK)) {
						j.damage(fuente(j, "hotFloor", null), DANO_MAGMA);
						return;
					}
				}
			}
		}
	}

	private static void fuegoNether(ServerPlayerEntity j, boolean vivo) {
		UUID id = j.getUuid();
		if (!vivo || j.getWorld().getRegistryKey() != World.NETHER) {
			ARDIENDO.remove(id);
			return;
		}
		boolean arde = false;
		if (Cambios.activo("fuego-sin-armadura-nether")) {
			for (ItemStack pieza : j.getArmorItems()) {
				if (pieza.isEmpty()) {
					arde = true;
					break;
				}
			}
		}
		if (Cambios.activo("fuego-infinito-nether")) {
			if (j.isOnFire()) {
				ARDIENDO.add(id);
			}
			arde |= ARDIENDO.contains(id);
		}
		if (arde && j.getFireTicks() < 40) {
			j.setFireTicks(200);
		}
	}

	private static void placa(ServerPlayerEntity j, boolean vivo) {
		UUID id = j.getUuid();
		BlockPos pos = j.getBlockPos();
		if (!vivo || !Cambios.activo("dano-placa") || !j.getWorld().getBlockState(pos).isIn(BlockTags.PRESSURE_PLATES)) {
			PLACAS.remove(id);
			return;
		}
		if (!pos.equals(PLACAS.get(id))) {
			PLACAS.put(id, pos.toImmutable());
			j.damage(letal(j, "placa", " murió al pisar una placa de presión"), DANO_PLACA);
		}
	}

	private static DamageSource letal(ServerPlayerEntity j, String nombre, String frase) {
		return fuente(j, "fabisafio." + nombre, frase);
	}

	/** Daño que no mira armadura ni Resistencia (tipo hambre), con el mensaje de muerte que corresponda. */
	private static DamageSource fuente(ServerPlayerEntity j, String nombre, String frase) {
		return new DamageSource(j.getDamageSources().starve().getTypeRegistryEntry()) {
			@Override
			public String getName() {
				return nombre;
			}

			@Override
			public Text getDeathMessage(LivingEntity v) {
				return frase != null ? Text.empty().append(v.getDisplayName()).append(Text.literal(frase))
					: Text.translatable("death.attack." + nombre, v.getDisplayName());
			}
		};
	}
}
