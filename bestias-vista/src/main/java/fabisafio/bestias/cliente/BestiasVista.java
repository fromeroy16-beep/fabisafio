package fabisafio.bestias.cliente;

import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/** Registra lo mismo que el servidor (mismos nombres, tamaños, efectos, objetos y huevos) para poder entrar. Sin lógica. */
public class BestiasVista implements ModInitializer {
	public static final String NS = "fabisafio_bestias";
	public static final java.util.List<Item> HUEVOS = new java.util.ArrayList<>();

	public static EntityType<Vistas.Hostil> HONGO, ABEJORRO;
	public static EntityType<Vistas.Acuatico> PULPO, NAUTILUS;
	public static EntityType<Vistas.Erizo> ERIZO;
	public static EntityType<SpiderEntity> ARANA_ACUATICA, ARANA_MADRE, ARANA_CRIA, ARANA_TEJEDORA;
	public static EntityType<Vistas.Esqueleto> PIRATA, FRANCOTIRADOR, ARMADO, BAILARIN;
	public static EntityType<Vistas.Zombie> HINCHADO, MOCHILERO, LLORON, CONGELADO;
	public static EntityType<CreeperEntity> ESPEJO, ROJO;
	public static EntityType<Vistas.Bala> BALA;

	public static final Item BALA_ITEM = new Item(new Item.Settings());
	public static final Item MOCHILA = new Item(new Item.Settings().maxCount(1));
	public static final Item PUA = new Item(new Item.Settings());
	public static RegistryEntry<StatusEffect> REFLEJO, ERROR_FATAL;

	public static Identifier id(String n) {
		return Identifier.of(NS, n);
	}

	private static <T extends Entity> EntityType<T> tipo(String n, EntityType.EntityFactory<T> f, SpawnGroup g, float w, float h, int rango) {
		return Registry.register(Registries.ENTITY_TYPE, id(n), EntityType.Builder.create(f, g).dimensions(w, h).maxTrackingRange(rango).build(n));
	}

	@SuppressWarnings("unchecked")
	private static void vivo(String n, EntityType<? extends LivingEntity> t, Supplier<DefaultAttributeContainer.Builder> a, int c1, int c2) {
		FabricDefaultAttributeRegistry.register(t, a.get());
		HUEVOS.add(Registry.register(Registries.ITEM, id(n + "_spawn_egg"), new SpawnEggItem((EntityType<? extends MobEntity>) t, c1, c2, new Item.Settings())));
	}

	@Override
	public void onInitialize() {
		REFLEJO = Registry.registerReference(Registries.STATUS_EFFECT, id("reflejo"), new Efecto(StatusEffectCategory.HARMFUL, 0x9FC8DC));
		ERROR_FATAL = Registry.registerReference(Registries.STATUS_EFFECT, id("error_fatal"), new Efecto(StatusEffectCategory.HARMFUL, 0x0078D7));
		Registry.register(Registries.ITEM, id("bala_canon"), BALA_ITEM);
		Registry.register(Registries.ITEM, id("mochila"), MOCHILA);
		Registry.register(Registries.ITEM, id("pua_erizo"), PUA);

		HONGO = tipo("hongo_venenoso", Vistas.Hostil::new, SpawnGroup.MONSTER, 0.6F, 1.0F, 8);
		PULPO = tipo("pulpo_rio", Vistas.Acuatico::new, SpawnGroup.WATER_CREATURE, 0.9F, 0.9F, 8);
		NAUTILUS = tipo("nautilus_volador", Vistas.Acuatico::new, SpawnGroup.WATER_CREATURE, 0.8F, 0.8F, 8);
		ABEJORRO = tipo("abejorro", Vistas.Hostil::new, SpawnGroup.MONSTER, 0.7F, 0.6F, 8);
		ERIZO = tipo("erizo", Vistas.Erizo::new, SpawnGroup.CREATURE, 0.5F, 0.45F, 8);
		ARANA_ACUATICA = tipo("arana_acuatica", SpiderEntity::new, SpawnGroup.MONSTER, 1.4F, 0.9F, 8);
		ARANA_MADRE = tipo("arana_madre", SpiderEntity::new, SpawnGroup.MONSTER, 1.9F, 1.2F, 8);
		ARANA_CRIA = tipo("arana_cria", SpiderEntity::new, SpawnGroup.MONSTER, 0.5F, 0.3F, 8);
		ARANA_TEJEDORA = tipo("arana_tejedora", SpiderEntity::new, SpawnGroup.MONSTER, 1.4F, 0.9F, 8);
		PIRATA = tipo("esqueleto_pirata", Vistas.Esqueleto::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		FRANCOTIRADOR = tipo("esqueleto_francotirador", Vistas.Esqueleto::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 10);
		ARMADO = tipo("esqueleto_armado", Vistas.Esqueleto::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		BAILARIN = tipo("esqueleto_bailarin", Vistas.Esqueleto::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		HINCHADO = tipo("zombie_hinchado", Vistas.Zombie::new, SpawnGroup.MONSTER, 0.8F, 1.95F, 8);
		MOCHILERO = tipo("zombie_mochilero", Vistas.Zombie::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		LLORON = tipo("zombie_lloron", Vistas.Zombie::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		CONGELADO = tipo("zombie_congelado", Vistas.Zombie::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		ESPEJO = tipo("creeper_espejo", CreeperEntity::new, SpawnGroup.MONSTER, 0.6F, 1.7F, 8);
		ROJO = tipo("creeper_rojo", CreeperEntity::new, SpawnGroup.MONSTER, 0.6F, 1.0F, 8);
		BALA = tipo("bala_canon", Vistas.Bala::new, SpawnGroup.MISC, 0.3F, 0.3F, 4);

		Supplier<DefaultAttributeContainer.Builder> hostil = HostileEntity::createHostileAttributes;
		Supplier<DefaultAttributeContainer.Builder> mob = MobEntity::createMobAttributes;
		Supplier<DefaultAttributeContainer.Builder> arana = SpiderEntity::createSpiderAttributes;
		Supplier<DefaultAttributeContainer.Builder> esq = AbstractSkeletonEntity::createAbstractSkeletonAttributes;
		Supplier<DefaultAttributeContainer.Builder> zom = ZombieEntity::createZombieAttributes;
		vivo("hongo_venenoso", HONGO, hostil, 0x7B3FA0, 0x6EC850);
		vivo("pulpo_rio", PULPO, mob, 0xD25C3A, 0xF5CD50);
		vivo("nautilus_volador", NAUTILUS, () -> MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_FLYING_SPEED, 0.4), 0xEEE1C8, 0xC46234);
		vivo("abejorro", ABEJORRO, () -> HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_FLYING_SPEED, 0.6), 0x1E1A18, 0xF0C428);
		vivo("erizo", ERIZO, mob, 0x7A5638, 0xEBE1CD);
		vivo("arana_acuatica", ARANA_ACUATICA, arana, 0x286E78, 0x78DCE6);
		vivo("arana_madre", ARANA_MADRE, arana, 0x805E3E, 0xA8845C);
		vivo("arana_cria", ARANA_CRIA, arana, 0x805E3E, 0x4C3624);
		vivo("arana_tejedora", ARANA_TEJEDORA, arana, 0x1A161C, 0xDC1E23);
		vivo("esqueleto_pirata", PIRATA, esq, 0xC1C1C1, 0xB02228);
		vivo("esqueleto_francotirador", FRANCOTIRADOR, esq, 0xC1C1C1, 0x4F6F2E);
		vivo("esqueleto_armado", ARMADO, esq, 0xC1C1C1, 0x8FE6FF);
		vivo("esqueleto_bailarin", BAILARIN, esq, 0xC1C1C1, 0xC8344A);
		vivo("zombie_hinchado", HINCHADO, zom, 0x689C50, 0x704A74);
		vivo("zombie_mochilero", MOCHILERO, zom, 0x00AFAF, 0x865830);
		vivo("zombie_lloron", LLORON, zom, 0x00AFAF, 0x6EC2FF);
		vivo("zombie_congelado", CONGELADO, zom, 0x00AFAF, 0xA8DCF4);
		vivo("creeper_espejo", ESPEJO, CreeperEntity::createCreeperAttributes, 0xDCE8EE, 0x11181E);
		vivo("creeper_rojo", ROJO, CreeperEntity::createCreeperAttributes, 0xD62A22, 0x5A0A05);

		// los huevos solo los ven los operadores en la pestaña de huevos
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
			ClientPlayerEntity jugador = MinecraftClient.getInstance().player;
			if (!entries.shouldShowOpRestrictedItems() && (jugador == null || !jugador.hasPermissionLevel(2))) {
				return;
			}
			HUEVOS.forEach(entries::add);
		});
	}

	public static class Efecto extends StatusEffect {
		public Efecto(StatusEffectCategory c, int color) {
			super(c, color);
		}
	}
}
