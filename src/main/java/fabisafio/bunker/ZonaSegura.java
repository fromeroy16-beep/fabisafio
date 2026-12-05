package fabisafio.bunker;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Efecto "Zona segura": marca a quien está dentro de un búnker (como en el prototipo: sin partículas, solo el ícono). */
public final class ZonaSegura {
	public static final RegistryEntry<StatusEffect> EFECTO = Registry.registerReference(Registries.STATUS_EFFECT,
		Identifier.of("fabisafio", "zona_segura"), new Efecto());

	private ZonaSegura() {
	}

	/** Se llama al iniciar el mod para que exista antes de que se congele el registro. */
	public static void cargar() {
	}

	/** Cada medio segundo: lo pone al entrar al búnker y lo quita al salir (o si el búnker ya no existe). */
	static void alTick(MinecraftServer servidor) {
		if (servidor.getTicks() % 10 != 0) {
			return;
		}
		for (ServerPlayerEntity p : servidor.getPlayerManager().getPlayerList()) {
			ServerWorld nivel = p.getServerWorld();
			boolean dentro = Bunkers.interiorDe(nivel, p.getBlockPos()) != null
				|| Bunkers.interiorDe(nivel, BlockPos.ofFloored(p.getEyePos())) != null;
			boolean tiene = p.hasStatusEffect(EFECTO);
			if (dentro && !tiene) {
				p.addStatusEffect(new StatusEffectInstance(EFECTO, StatusEffectInstance.INFINITE, 0, false, false, true));
			} else if (!dentro && tiene) {
				p.removeStatusEffect(EFECTO);
			}
		}
	}

	private static final class Efecto extends StatusEffect {
		Efecto() {
			super(StatusEffectCategory.BENEFICIAL, 5230955);
		}
	}
}
