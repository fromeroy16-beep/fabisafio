package fabisafio.estelita;

import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.block.Block;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/**
 * Estelita: fragmento, parte y cristal (9 a 1 a 1), herramientas y armadura. No se genera en el mundo: solo se consigue por tradeo
 * con el Aldeano Fabisafío. Cima de la escalera: netherita, silvestrita, aurorita, estelita.
 */
public final class Estelita {
	public static final Identifier ARMADURA_ID = id("estelita");

	public static final Item FRAGMENTO = new Item(new Item.Settings());
	public static final Item PARTE = new Item(new Item.Settings());
	public static final Item CRISTAL = new Item(new Item.Settings());

	// ---------- herramientas: durabilidad 7000, minado 18, encantabilidad 24 ----------
	public static final ToolMaterial HERRAMIENTA = new ToolMaterial() {
		@Override public int getDurability() { return 7000; }
		@Override public float getMiningSpeedMultiplier() { return 18.0F; }
		@Override public float getAttackDamage() { return 8.0F; }
		@Override public TagKey<Block> getInverseTag() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
		@Override public int getEnchantability() { return 24; }
		@Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(CRISTAL); }
	};
	public static final Item ESPADA = new SwordItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(20.0, 1.6)));
	public static final Item PICO = new PickaxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(5.0, 1.2)));
	public static final Item HACHA = new AxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(9.0, 1.0)));
	public static final Item PALA = new ShovelItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(5.5, 1.0)));
	public static final Item AZADA = new HoeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(1.0, 4.0)));

	// ---------- armadura: defensa 30, dureza 20, empuje 80 %, encantabilidad 24 ----------
	public static RegistryEntry<ArmorMaterial> ARMADURA;
	public static Item CASCO, PETO, GREBAS, BOTAS;

	private Estelita() {
	}

	private static Identifier id(String n) {
		return Identifier.of("fabisafio", n);
	}

	/** daño y velocidad tal como se ven en la descripción del objeto (el jugador ya tiene 1 de daño y 4 de velocidad). */
	private static AttributeModifiersComponent atributos(double danio, double velocidad) {
		return AttributeModifiersComponent.builder()
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
				new EntityAttributeModifier(Identifier.ofVanilla("base_attack_damage"), danio - 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
				AttributeModifierSlot.MAINHAND)
			.add(EntityAttributes.GENERIC_ATTACK_SPEED,
				new EntityAttributeModifier(Identifier.ofVanilla("base_attack_speed"), velocidad - 4.0, EntityAttributeModifier.Operation.ADD_VALUE),
				AttributeModifierSlot.MAINHAND)
			.build();
	}

	private static <T extends Item> T objeto(String n, T item) {
		return Registry.register(Registries.ITEM, id(n), item);
	}

	public static void registrar() {
		objeto("estelita_fragmento", FRAGMENTO);
		objeto("estelita_parte", PARTE);
		objeto("estelita_cristal", CRISTAL);
		objeto("estelita_sword", ESPADA);
		objeto("estelita_pickaxe", PICO);
		objeto("estelita_axe", HACHA);
		objeto("estelita_shovel", PALA);
		objeto("estelita_hoe", AZADA);

		EnumMap<ArmorItem.Type, Integer> defensa = new EnumMap<>(ArmorItem.Type.class);
		defensa.put(ArmorItem.Type.HELMET, 5);
		defensa.put(ArmorItem.Type.CHESTPLATE, 11);
		defensa.put(ArmorItem.Type.LEGGINGS, 9);
		defensa.put(ArmorItem.Type.BOOTS, 5);
		defensa.put(ArmorItem.Type.BODY, 16);
		ARMADURA = Registry.registerReference(Registries.ARMOR_MATERIAL, ARMADURA_ID, new ArmorMaterial(defensa, 24,
			SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, () -> Ingredient.ofItems(CRISTAL),
			List.of(new ArmorMaterial.Layer(ARMADURA_ID)), 5.0F, 0.2F));
		CASCO = objeto("estelita_helmet", new PiezaEstelita(ARMADURA, ArmorItem.Type.HELMET, new Item.Settings().maxDamage(ArmorItem.Type.HELMET.getMaxDamage(94))));
		PETO = objeto("estelita_chestplate", new PiezaEstelita(ARMADURA, ArmorItem.Type.CHESTPLATE, new Item.Settings().maxDamage(ArmorItem.Type.CHESTPLATE.getMaxDamage(94))));
		GREBAS = objeto("estelita_leggings", new PiezaEstelita(ARMADURA, ArmorItem.Type.LEGGINGS, new Item.Settings().maxDamage(ArmorItem.Type.LEGGINGS.getMaxDamage(94))));
		BOTAS = objeto("estelita_boots", new PiezaEstelita(ARMADURA, ArmorItem.Type.BOOTS, new Item.Settings().maxDamage(ArmorItem.Type.BOOTS.getMaxDamage(94))));

		// el bonus del set completo se revisa cada medio segundo
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTicks() % 10 == 0) {
				for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
					bonusSet(p);
				}
			}
		});

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(e -> e.addAfter(Items.NETHERITE_INGOT, FRAGMENTO, PARTE, CRISTAL));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.addAfter(Items.NETHERITE_HOE, PALA, PICO, HACHA, AZADA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> {
			e.addAfter(Items.NETHERITE_SWORD, ESPADA);
			e.addAfter(Items.NETHERITE_AXE, HACHA);
			e.addAfter(Items.NETHERITE_BOOTS, CASCO, PETO, GREBAS, BOTAS);
		});
	}

	private static final EquipmentSlot[] PIEZAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	public static boolean setCompleto(ServerPlayerEntity p) {
		for (EquipmentSlot ranura : PIEZAS) {
			if (!(p.getEquippedStack(ranura).getItem() instanceof PiezaEstelita)) {
				return false;
			}
		}
		return true;
	}

	/** Con las 4 piezas puestas: Fuerza I, Regeneración I y Visión nocturna I sin fin; al quitarse una, se van. */
	private static void bonusSet(ServerPlayerEntity p) {
		boolean completo = setCompleto(p);
		efectoSet(p, StatusEffects.STRENGTH, completo);
		efectoSet(p, StatusEffects.REGENERATION, completo);
		efectoSet(p, StatusEffects.NIGHT_VISION, completo);
	}

	/** El del set es infinito y sin partículas; un efecto de poción o de otro origen no se toca. */
	private static void efectoSet(ServerPlayerEntity p, RegistryEntry<StatusEffect> ef, boolean dar) {
		StatusEffectInstance actual = p.getStatusEffect(ef);
		boolean delSet = actual != null && actual.isInfinite() && !actual.shouldShowParticles() && actual.getAmplifier() == 0;
		if (dar && actual == null) {
			p.addStatusEffect(new StatusEffectInstance(ef, -1, 0, false, false, true));
		} else if (!dar && delSet) {
			p.removeStatusEffect(ef);
		}
	}
}
