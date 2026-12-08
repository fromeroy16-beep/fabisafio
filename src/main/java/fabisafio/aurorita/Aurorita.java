package fabisafio.aurorita;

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

/** Aurorita: fragmento, parte y cristal (solo por tradeo, no se genera en el mundo), herramientas y armadura. */
public final class Aurorita {
	public static final Identifier ARMADURA_ID = id("aurorita");

	// ---------- objetos ----------
	/** La cadena: 9 fragmentos hacen 1 parte y 9 partes hacen 1 cristal (el objeto "aurorita"). */
	public static final Item FRAGMENTO = new Item(new Item.Settings());
	public static final Item PARTE = new Item(new Item.Settings());
	public static final Item GEMA = new Item(new Item.Settings());

	// ---------- herramientas: durabilidad 4500, minado 14, encantabilidad 20 ----------
	public static final ToolMaterial HERRAMIENTA = new ToolMaterial() {
		@Override public int getDurability() { return 4500; }
		@Override public float getMiningSpeedMultiplier() { return 14.0F; }
		@Override public float getAttackDamage() { return 6.0F; }
		@Override public TagKey<Block> getInverseTag() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
		@Override public int getEnchantability() { return 20; }
		@Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(GEMA); }
	};
	public static final Item ESPADA = new SwordItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(15.0, 1.6)));
	public static final Item PICO = new PickaxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(9.0, 1.2)));
	public static final Item HACHA = new AxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(17.0, 1.0)));
	public static final Item PALA = new ShovelItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(10.0, 1.0)));
	public static final Item AZADA = new HoeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(1.0, 4.0)));

	// ---------- armadura: defensa 27, dureza 17,5, empuje 65 %, encantabilidad 20 ----------
	public static RegistryEntry<ArmorMaterial> ARMADURA;
	public static Item CASCO, PETO, GREBAS, BOTAS;

	private Aurorita() {
	}

	public static Identifier id(String n) {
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
		objeto("aurorita_fragmento", FRAGMENTO);
		objeto("aurorita_parte", PARTE);
		objeto("aurorita", GEMA);
		objeto("aurorita_sword", ESPADA);
		objeto("aurorita_pickaxe", PICO);
		objeto("aurorita_axe", HACHA);
		objeto("aurorita_shovel", PALA);
		objeto("aurorita_hoe", AZADA);

		EnumMap<ArmorItem.Type, Integer> defensa = new EnumMap<>(ArmorItem.Type.class);
		defensa.put(ArmorItem.Type.HELMET, 5);
		defensa.put(ArmorItem.Type.CHESTPLATE, 10);
		defensa.put(ArmorItem.Type.LEGGINGS, 8);
		defensa.put(ArmorItem.Type.BOOTS, 4);
		defensa.put(ArmorItem.Type.BODY, 13);
		ARMADURA = Registry.registerReference(Registries.ARMOR_MATERIAL, ARMADURA_ID, new ArmorMaterial(defensa, 20,
			SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, () -> Ingredient.ofItems(GEMA),
			List.of(new ArmorMaterial.Layer(ARMADURA_ID)), 4.375F, 0.1625F));
		CASCO = objeto("aurorita_helmet", new ArmorItem(ARMADURA, ArmorItem.Type.HELMET, new Item.Settings().maxDamage(ArmorItem.Type.HELMET.getMaxDamage(69))));
		PETO = objeto("aurorita_chestplate", new ArmorItem(ARMADURA, ArmorItem.Type.CHESTPLATE, new Item.Settings().maxDamage(ArmorItem.Type.CHESTPLATE.getMaxDamage(69))));
		GREBAS = objeto("aurorita_leggings", new ArmorItem(ARMADURA, ArmorItem.Type.LEGGINGS, new Item.Settings().maxDamage(ArmorItem.Type.LEGGINGS.getMaxDamage(69))));
		BOTAS = objeto("aurorita_boots", new ArmorItem(ARMADURA, ArmorItem.Type.BOOTS, new Item.Settings().maxDamage(ArmorItem.Type.BOOTS.getMaxDamage(69))));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(e -> e.addAfter(Items.NETHERITE_INGOT, FRAGMENTO, PARTE, GEMA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.addAfter(Items.NETHERITE_HOE, PALA, PICO, HACHA, AZADA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> {
			e.addAfter(Items.NETHERITE_SWORD, ESPADA);
			e.addAfter(Items.NETHERITE_AXE, HACHA);
			e.addAfter(Items.NETHERITE_BOOTS, CASCO, PETO, GREBAS, BOTAS);
		});
	}
}
