package fabisafio.silvestrita;

import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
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
 * Silvestrita: netherita abandonada en el pantano, a medias tomada por el bogged. Fragmento, parte y lingote (9 a 1 a 1), herramientas y armadura.
 * No se genera en el mundo: solo se consigue por tradeo con el Aldeano Fabisafío. Primer escalón sobre la netherita.
 */
public final class Silvestrita {
	public static final Identifier ARMADURA_ID = id("silvestrita");

	public static final Item FRAGMENTO = new Item(new Item.Settings());
	public static final Item PARTE = new Item(new Item.Settings());
	public static final Item LINGOTE = new Item(new Item.Settings());

	// ---------- herramientas: durabilidad 3000, minado 11, encantabilidad 17 ----------
	public static final ToolMaterial HERRAMIENTA = new ToolMaterial() {
		@Override public int getDurability() { return 3000; }
		@Override public float getMiningSpeedMultiplier() { return 11.0F; }
		@Override public float getAttackDamage() { return 4.5F; }
		@Override public TagKey<Block> getInverseTag() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
		@Override public int getEnchantability() { return 17; }
		@Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(LINGOTE); }
	};
	public static final Item ESPADA = new SwordItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(11.0, 1.6)));
	public static final Item PICO = new PickaxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(7.5, 1.2)));
	public static final Item HACHA = new AxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(13.0, 1.0)));
	public static final Item PALA = new ShovelItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(8.0, 1.0)));
	public static final Item AZADA = new HoeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(1.0, 4.0)));

	// ---------- armadura: defensa 24, dureza 15, empuje 50 %, encantabilidad 17 ----------
	public static RegistryEntry<ArmorMaterial> ARMADURA;
	public static Item CASCO, PETO, GREBAS, BOTAS;

	private Silvestrita() {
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
		objeto("silvestrita_fragmento", FRAGMENTO);
		objeto("silvestrita_parte", PARTE);
		objeto("silvestrita_lingote", LINGOTE);
		objeto("silvestrita_sword", ESPADA);
		objeto("silvestrita_pickaxe", PICO);
		objeto("silvestrita_axe", HACHA);
		objeto("silvestrita_shovel", PALA);
		objeto("silvestrita_hoe", AZADA);

		EnumMap<ArmorItem.Type, Integer> defensa = new EnumMap<>(ArmorItem.Type.class);
		defensa.put(ArmorItem.Type.HELMET, 4);
		defensa.put(ArmorItem.Type.CHESTPLATE, 9);
		defensa.put(ArmorItem.Type.LEGGINGS, 7);
		defensa.put(ArmorItem.Type.BOOTS, 4);
		defensa.put(ArmorItem.Type.BODY, 12);
		ARMADURA = Registry.registerReference(Registries.ARMOR_MATERIAL, ARMADURA_ID, new ArmorMaterial(defensa, 17,
			SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, () -> Ingredient.ofItems(LINGOTE),
			List.of(new ArmorMaterial.Layer(ARMADURA_ID)), 3.75F, 0.125F));
		CASCO = objeto("silvestrita_helmet", new ArmorItem(ARMADURA, ArmorItem.Type.HELMET, new Item.Settings().maxDamage(ArmorItem.Type.HELMET.getMaxDamage(50))));
		PETO = objeto("silvestrita_chestplate", new ArmorItem(ARMADURA, ArmorItem.Type.CHESTPLATE, new Item.Settings().maxDamage(ArmorItem.Type.CHESTPLATE.getMaxDamage(50))));
		GREBAS = objeto("silvestrita_leggings", new ArmorItem(ARMADURA, ArmorItem.Type.LEGGINGS, new Item.Settings().maxDamage(ArmorItem.Type.LEGGINGS.getMaxDamage(50))));
		BOTAS = objeto("silvestrita_boots", new ArmorItem(ARMADURA, ArmorItem.Type.BOOTS, new Item.Settings().maxDamage(ArmorItem.Type.BOOTS.getMaxDamage(50))));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(e -> e.addAfter(Items.NETHERITE_INGOT, FRAGMENTO, PARTE, LINGOTE));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.addAfter(Items.NETHERITE_HOE, PALA, PICO, HACHA, AZADA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> {
			e.addAfter(Items.NETHERITE_SWORD, ESPADA);
			e.addAfter(Items.NETHERITE_AXE, HACHA);
			e.addAfter(Items.NETHERITE_BOOTS, CASCO, PETO, GREBAS, BOTAS);
		});
	}
}
