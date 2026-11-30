package fabisafio.corazones;

import fabisafio.cambios.Cambios;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * Corazón rojo: al comerlo da +1 corazón de vida máxima (sin curar), hasta 16. Se guarda con el jugador (no se pierde al salir)
 * y se pierde al morir. Se consigue por misiones; con el cambio "Mobs sueltan corazones" del naranja también lo sueltan los mobs.
 */
public final class Corazones {
	public static final Identifier VIDA_EXTRA = Identifier.of("fabisafio", "corazones_rojos");
	public static final Identifier AMARILLOS = Identifier.of("fabisafio", "corazones_amarillos");
	public static final int MAX = 16;
	public static final Item ROJO = new CorazonItem(new Item.Settings()
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));
	public static final Item ABSORCION = new CorazonAbsorcionItem(new Item.Settings().maxCount(16)
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));
	/** Se apila hasta 16, para que no lleven stacks enteros. */
	public static final Item ECUADOR = new CorazonEcuadorItem(new Item.Settings().maxCount(16)
		.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()));

	private Corazones() {
	}

	public static void registrar() {
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_rojo"), ROJO);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_absorcion"), ABSORCION);
		Registry.register(Registries.ITEM, Identifier.of("fabisafio", "corazon_ecuador"), ECUADOR);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(e -> e.addAfter(Items.ENCHANTED_GOLDEN_APPLE, ROJO, ABSORCION, ECUADOR));
		// con la muerte normal de Minecraft (sin el mod de ángeles) también se quitan al reaparecer
		ServerPlayerEvents.AFTER_RESPAWN.register((viejo, nuevo, vivo) -> {
			if (!vivo) {
				quitar(nuevo);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(Corazones::alMorirMob);
		// cuando se acaba la Absorción (tiempo, daño o "Sin absorción") se quita el espacio extra y los amarillos desaparecen
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_ABSORPTION);
				if (a != null && a.getModifier(AMARILLOS) != null && !p.hasStatusEffect(StatusEffects.ABSORPTION)) {
					quitarEspacio(p, a);
				}
			}
		});
	}

	/** +8 de absorción máxima, sumado a los +4 del efecto: hasta 6 corazones amarillos. */
	static void espacioAmarillos(PlayerEntity p) {
		EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_ABSORPTION);
		if (a != null && a.getModifier(AMARILLOS) == null) {
			a.addPersistentModifier(new EntityAttributeModifier(AMARILLOS, 8.0, EntityAttributeModifier.Operation.ADD_VALUE));
		}
	}

	private static void quitarEspacio(PlayerEntity p, EntityAttributeInstance a) {
		a.removeModifier(AMARILLOS);
		if (p.getAbsorptionAmount() > p.getMaxAbsorption()) {
			p.setAbsorptionAmount(p.getMaxAbsorption());
		}
	}

	public static int comidos(PlayerEntity p) {
		EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		EntityAttributeModifier m = a == null ? null : a.getModifier(VIDA_EXTRA);
		return m == null ? 0 : (int) Math.round(m.value() / 2.0);
	}

	/** +1 corazón de vida máxima; la vida actual no cambia (el corazón nuevo aparece vacío). */
	static void sumar(PlayerEntity p) {
		EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		if (a == null) {
			return;
		}
		int n = Math.min(MAX, comidos(p) + 1);
		a.removeModifier(VIDA_EXTRA);
		a.addPersistentModifier(new EntityAttributeModifier(VIDA_EXTRA, n * 2.0, EntityAttributeModifier.Operation.ADD_VALUE));
	}

	/** Al morir (o quedar de fantasma) se pierden todos, también los amarillos. */
	public static void quitar(PlayerEntity p) {
		if (p.hasStatusEffect(StatusEffects.ABSORPTION)) {
			p.removeStatusEffect(StatusEffects.ABSORPTION);
		}
		EntityAttributeInstance m = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_ABSORPTION);
		if (m != null && m.getModifier(AMARILLOS) != null) {
			m.removeModifier(AMARILLOS);
		}
		p.setAbsorptionAmount(0.0F);
		EntityAttributeInstance a = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		if (a != null && a.getModifier(VIDA_EXTRA) != null) {
			a.removeModifier(VIDA_EXTRA);
			if (p.getHealth() > p.getMaxHealth()) {
				p.setHealth(p.getMaxHealth());
			}
		}
	}

	/** Cambio del naranja: los mobs hostiles que mata un jugador sueltan un corazón con la probabilidad elegida en el panel. */
	private static void alMorirMob(LivingEntity e, DamageSource fuente) {
		if (!(e instanceof Monster) || !(fuente.getAttacker() instanceof PlayerEntity) || !Cambios.activo("corazones-mobs")) {
			return;
		}
		if (e.getRandom().nextFloat() * 100.0F < Cambios.probCorazones()) {
			e.dropStack(new ItemStack(ROJO));
		}
	}
}
