package fabisafio.bestias;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/**
 * Fabisafío: bestias (servidor). Los mobs nuevos aprobados en los bocetos: hongo venenoso, pulpo de río, nautilus volador, abejorro,
 * erizo, arañas (acuática, madre, tejedora), esqueletos (pirata, francotirador, armado, bailarín), zombies (hinchado, mochilero,
 * llorón, congelado) y creepers (espejo, rojo). Ninguno nace solo: el Fabisafío principal los pone en lugar de mobs normales según
 * la ruleta amarilla y la probabilidad del panel.
 */
public class Bestias implements ModInitializer {
	public static final String NS = "fabisafio_bestias";
	public static final Map<String, EntityType<?>> TIPOS = new LinkedHashMap<>();

	public static EntityType<HongoEntity> HONGO;
	public static EntityType<PulpoEntity> PULPO;
	public static EntityType<NautilusEntity> NAUTILUS;
	public static EntityType<AbejorroEntity> ABEJORRO;
	public static EntityType<ErizoEntity> ERIZO;
	public static EntityType<Aranas.Acuatica> ARANA_ACUATICA;
	public static EntityType<Aranas.Madre> ARANA_MADRE;
	public static EntityType<Aranas.Cria> ARANA_CRIA;
	public static EntityType<Aranas.Tejedora> ARANA_TEJEDORA;
	public static EntityType<Esqueletos.Pirata> PIRATA;
	public static EntityType<Esqueletos.Francotirador> FRANCOTIRADOR;
	public static EntityType<Esqueletos.Armado> ARMADO;
	public static EntityType<Esqueletos.Bailarin> BAILARIN;
	public static EntityType<Zombies.Hinchado> HINCHADO;
	public static EntityType<Zombies.Mochilero> MOCHILERO;
	public static EntityType<Zombies.Lloron> LLORON;
	public static EntityType<Zombies.Congelado> CONGELADO;
	public static EntityType<Creepers.Espejo> ESPEJO;
	public static EntityType<Creepers.Rojo> ROJO;
	public static EntityType<BalaCanon> BALA;

	public static final Item BALA_ITEM = new Item(new Item.Settings());
	public static final Item MOCHILA = new MochilaItem(new Item.Settings().maxCount(1));
	public static final Item PUA = new Item(new Item.Settings());
	public static RegistryEntry<StatusEffect> REFLEJO, ERROR_FATAL;

	public static Identifier id(String n) {
		return Identifier.of(NS, n);
	}

	private static <T extends Entity> EntityType<T> tipo(String n, EntityType.EntityFactory<T> f, SpawnGroup g, float w, float h, int rango) {
		EntityType<T> t = Registry.register(Registries.ENTITY_TYPE, id(n), EntityType.Builder.create(f, g).dimensions(w, h).maxTrackingRange(rango).build(n));
		TIPOS.put(n, t);
		return t;
	}

	@SuppressWarnings("unchecked")
	private static void vivo(String n, EntityType<? extends LivingEntity> t, Supplier<DefaultAttributeContainer.Builder> a, int c1, int c2) {
		FabricDefaultAttributeRegistry.register(t, a.get());
		Registry.register(Registries.ITEM, id(n + "_spawn_egg"), new SpawnEggItem((EntityType<? extends MobEntity>) t, c1, c2, new Item.Settings()));
	}

	@Override
	public void onInitialize() {
		REFLEJO = Registry.registerReference(Registries.STATUS_EFFECT, id("reflejo"), new Efecto(StatusEffectCategory.HARMFUL, 0x9FC8DC));
		ERROR_FATAL = Registry.registerReference(Registries.STATUS_EFFECT, id("error_fatal"), new Efecto(StatusEffectCategory.HARMFUL, 0x0078D7));
		Registry.register(Registries.ITEM, id("bala_canon"), BALA_ITEM);
		Registry.register(Registries.ITEM, id("mochila"), MOCHILA);
		Registry.register(Registries.ITEM, id("pua_erizo"), PUA);

		HONGO = tipo("hongo_venenoso", HongoEntity::new, SpawnGroup.MONSTER, 0.6F, 1.0F, 8);
		PULPO = tipo("pulpo_rio", PulpoEntity::new, SpawnGroup.WATER_CREATURE, 0.9F, 0.9F, 8);
		NAUTILUS = tipo("nautilus_volador", NautilusEntity::new, SpawnGroup.WATER_CREATURE, 0.8F, 0.8F, 8);
		ABEJORRO = tipo("abejorro", AbejorroEntity::new, SpawnGroup.MONSTER, 0.7F, 0.6F, 8);
		ERIZO = tipo("erizo", ErizoEntity::new, SpawnGroup.CREATURE, 0.5F, 0.45F, 8);
		ARANA_ACUATICA = tipo("arana_acuatica", Aranas.Acuatica::new, SpawnGroup.MONSTER, 1.4F, 0.9F, 8);
		ARANA_MADRE = tipo("arana_madre", Aranas.Madre::new, SpawnGroup.MONSTER, 1.9F, 1.2F, 8);
		ARANA_CRIA = tipo("arana_cria", Aranas.Cria::new, SpawnGroup.MONSTER, 0.5F, 0.3F, 8);
		ARANA_TEJEDORA = tipo("arana_tejedora", Aranas.Tejedora::new, SpawnGroup.MONSTER, 1.4F, 0.9F, 8);
		PIRATA = tipo("esqueleto_pirata", Esqueletos.Pirata::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		FRANCOTIRADOR = tipo("esqueleto_francotirador", Esqueletos.Francotirador::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 10);
		ARMADO = tipo("esqueleto_armado", Esqueletos.Armado::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		BAILARIN = tipo("esqueleto_bailarin", Esqueletos.Bailarin::new, SpawnGroup.MONSTER, 0.6F, 1.99F, 8);
		HINCHADO = tipo("zombie_hinchado", Zombies.Hinchado::new, SpawnGroup.MONSTER, 0.8F, 1.95F, 8);
		MOCHILERO = tipo("zombie_mochilero", Zombies.Mochilero::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		LLORON = tipo("zombie_lloron", Zombies.Lloron::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		CONGELADO = tipo("zombie_congelado", Zombies.Congelado::new, SpawnGroup.MONSTER, 0.6F, 1.95F, 8);
		ESPEJO = tipo("creeper_espejo", Creepers.Espejo::new, SpawnGroup.MONSTER, 0.6F, 1.7F, 8);
		ROJO = tipo("creeper_rojo", Creepers.Rojo::new, SpawnGroup.MONSTER, 0.6F, 1.0F, 8);
		BALA = tipo("bala_canon", BalaCanon::new, SpawnGroup.MISC, 0.3F, 0.3F, 4);

		vivo("hongo_venenoso", HONGO, HongoEntity::atributos, 0x7B3FA0, 0x6EC850);
		vivo("pulpo_rio", PULPO, PulpoEntity::atributos, 0xD25C3A, 0xF5CD50);
		vivo("nautilus_volador", NAUTILUS, NautilusEntity::atributos, 0xEEE1C8, 0xC46234);
		vivo("abejorro", ABEJORRO, AbejorroEntity::atributos, 0x1E1A18, 0xF0C428);
		vivo("erizo", ERIZO, ErizoEntity::atributos, 0x7A5638, 0xEBE1CD);
		vivo("arana_acuatica", ARANA_ACUATICA, () -> Aranas.atributos(16, 0.3), 0x286E78, 0x78DCE6);
		vivo("arana_madre", ARANA_MADRE, () -> Aranas.atributos(24, 0.25), 0x805E3E, 0xA8845C);
		vivo("arana_cria", ARANA_CRIA, () -> Aranas.atributos(4, 0.38), 0x805E3E, 0x4C3624);
		vivo("arana_tejedora", ARANA_TEJEDORA, () -> Aranas.atributos(16, 0.3), 0x1A161C, 0xDC1E23);
		vivo("esqueleto_pirata", PIRATA, Esqueletos::atributos, 0xC1C1C1, 0xB02228);
		vivo("esqueleto_francotirador", FRANCOTIRADOR, Esqueletos::atributosFranco, 0xC1C1C1, 0x4F6F2E);
		vivo("esqueleto_armado", ARMADO, Esqueletos::atributos, 0xC1C1C1, 0x8FE6FF);
		vivo("esqueleto_bailarin", BAILARIN, Esqueletos::atributos, 0xC1C1C1, 0xC8344A);
		vivo("zombie_hinchado", HINCHADO, () -> Zombies.atributos(30, 0.18), 0x689C50, 0x704A74);
		vivo("zombie_mochilero", MOCHILERO, () -> Zombies.atributos(20, 0.23), 0x00AFAF, 0x865830);
		vivo("zombie_lloron", LLORON, () -> Zombies.atributos(20, 0.18), 0x00AFAF, 0x6EC2FF);
		vivo("zombie_congelado", CONGELADO, () -> Zombies.atributos(20, 0.23), 0x00AFAF, 0xA8DCF4);
		vivo("creeper_espejo", ESPEJO, net.minecraft.entity.mob.CreeperEntity::createCreeperAttributes, 0xDCE8EE, 0x11181E);
		vivo("creeper_rojo", ROJO, net.minecraft.entity.mob.CreeperEntity::createCreeperAttributes, 0xD62A22, 0x5A0A05);

		ServerTickEvents.END_WORLD_TICK.register(Huellas::tick);
		Config.registrar();
	}

	public static class Efecto extends StatusEffect {
		public Efecto(StatusEffectCategory c, int color) {
			super(c, color);
		}
	}
}
