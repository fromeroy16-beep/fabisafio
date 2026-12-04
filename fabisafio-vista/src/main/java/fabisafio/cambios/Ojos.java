package fabisafio.cambios;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/** Efectos de "Mis Ojos!" (colores iguales al prototipo). Lo que hacen está en el cliente (cliente.MisOjos). */
public final class Ojos {
	public static final RegistryEntry<StatusEffect> MIOPIA = registrar("miopia", 10526880);
	public static final RegistryEntry<StatusEffect> DALTONISMO = registrar("daltonismo", 8421504);

	private Ojos() {
	}

	/** Se llama al iniciar el mod para que existan antes de que se congele el registro. */
	public static void cargar() {
	}

	private static RegistryEntry<StatusEffect> registrar(String nombre, int color) {
		return Registry.registerReference(Registries.STATUS_EFFECT, Identifier.of("fabisafio", nombre), new Efecto(color));
	}

	private static final class Efecto extends StatusEffect {
		Efecto(int color) {
			super(StatusEffectCategory.HARMFUL, color);
		}
	}
}
