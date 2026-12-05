package fabisafio.economia.epica;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/** El pase VIP: un ítem que se compra en la taquilla y se gasta en la puerta, y el efecto que cuenta el tiempo adentro. */
public final class PaseVip {
	public static final Identifier ID = Identifier.of("fabisafio", "pase_vip");
	public static final RegistryEntry<StatusEffect> EFECTO = Registry.registerReference(Registries.STATUS_EFFECT, ID, new Efecto());
	public static final Item ITEM = new Item(new Item.Settings().maxCount(16));

	private PaseVip() {
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, ID, ITEM);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
	}

	/** Solo muestra el ícono y la cuenta atrás; el tiempo real lo lleva el servidor. */
	private static final class Efecto extends StatusEffect {
		Efecto() {
			super(StatusEffectCategory.BENEFICIAL, 0xC58BFF);
		}
	}
}
