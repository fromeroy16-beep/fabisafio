package fabisafio.bunker;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/** Efecto "Zona segura" (mismo id que en el servidor). La lógica vive solo en el servidor. */
public final class ZonaSegura {
	public static final RegistryEntry<StatusEffect> EFECTO = Registry.registerReference(Registries.STATUS_EFFECT,
		Identifier.of("fabisafio", "zona_segura"), new Efecto());

	private ZonaSegura() {
	}

	public static void cargar() {
	}

	private static final class Efecto extends StatusEffect {
		Efecto() {
			super(StatusEffectCategory.BENEFICIAL, 5230955);
		}
	}
}
