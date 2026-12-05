package fabisafio.totem;

import fabisafio.momento.MomentoPenis;
import fabisafio.red.PenisS2C;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/**
 * Los tótems de Fabisafío. Todos salvan la vida desde la mano con los efectos normales del tótem de Minecraft
 * (medio corazón, Regeneración II 45 s, Absorción II 5 s, Resistencia al fuego 40 s) y además:
 *  - Nutritótem: nada más (el normal del prototipo).
 *  - Tótem Ecuador: Fuerza I mientras dura la regeneración.
 *  - Tótem Fabi: repara toda la armadura.
 * El de Chamo (se gasta solo desde el inventario) viene después.
 */
public final class Totems {
	public enum Tipo {
		NUTRI("totem_nutri", "Nutritótem"),
		ECUADOR("totem_ecuador", "tótem Ecuador"),
		FABI("totem_fabi", "tótem Fabi");

		public final String id;
		final String nombre;

		Tipo(String id, String nombre) {
			this.id = id;
			this.nombre = nombre;
		}
	}

	public static final Item NUTRI = new TotemItem(Tipo.NUTRI, nuevo());
	public static final Item ECUADOR = new TotemItem(Tipo.ECUADOR, nuevo());
	public static final Item FABI = new TotemItem(Tipo.FABI, nuevo());

	private Totems() {
	}

	private static Item.Settings nuevo() {
		return new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON);
	}

	public static void registrar() {
		for (Item i : new Item[] {NUTRI, ECUADOR, FABI}) {
			Registry.register(Registries.ITEM, Identifier.of("fabisafio", ((TotemItem) i).tipo().id), i);
		}
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.addAfter(Items.TOTEM_OF_UNDYING, NUTRI, ECUADOR, FABI));
	}

	/** Si lleva un tótem de Fabisafío en una mano, lo gasta y lo salva. true = se salvó. */
	public static boolean usar(ServerPlayerEntity p, DamageSource fuente) {
		// igual que Minecraft: no sirve contra /kill ni el vacío; las maldiciones tampoco las frena
		if (fuente.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || MomentoPenis.FUENTE_MALDICION.equals(fuente.getName())) {
			return false;
		}
		ItemStack usado = ItemStack.EMPTY;
		for (Hand mano : Hand.values()) {
			ItemStack s = p.getStackInHand(mano);
			if (s.getItem() instanceof TotemItem) {
				usado = s;
				break;
			}
		}
		if (usado.isEmpty()) {
			return false;
		}
		Tipo tipo = ((TotemItem) usado.getItem()).tipo();
		ItemStack mostrado = usado.copy();
		usado.decrement(1);
		p.setHealth(1.0F);
		p.clearStatusEffects();
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));
		if (tipo == Tipo.ECUADOR) {
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 900, 0));
		}
		if (tipo == Tipo.FABI) {
			for (ItemStack pieza : p.getArmorItems()) {
				if (!pieza.isEmpty() && pieza.isDamaged()) {
					pieza.setDamage(0);
				}
			}
		}
		p.incrementStat(Stats.USED.getOrCreateStat(mostrado.getItem()));
		Criteria.USED_TOTEM.trigger(p, mostrado);
		p.getServerWorld().spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.5, 0.6, 0.5, 0.4);
		p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 1.0F);
		// el aviso del tótem sale con su propio dibujo (Minecraft solo sabe mostrar el suyo)
		ServerPlayNetworking.send(p, new PenisS2C("totem", 0, Registries.ITEM.getId(mostrado.getItem()).toString()));
		if (p.getServer() != null) {
			p.getServer().getPlayerManager().broadcast(
				Text.literal(p.getName().getString() + " ha usado el " + tipo.nombre).formatted(Formatting.GOLD), false);
		}
		return true;
	}
}
