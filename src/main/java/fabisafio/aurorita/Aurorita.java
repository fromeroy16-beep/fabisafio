package fabisafio.aurorita;

import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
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
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.intprovider.ConstantIntProvider;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;

/** Aurorita: mineral de los picos nevados, su gema, el bloque, las herramientas y la armadura. */
public final class Aurorita {
	public static final Identifier ARMADURA_ID = id("aurorita");

	// ---------- bloques ----------
	public static final Block MINERAL = new ExperienceDroppingBlock(ConstantIntProvider.create(0), AbstractBlock.Settings.create()
		.mapColor(MapColor.STONE_GRAY)
		.instrument(NoteBlockInstrument.BASEDRUM)
		.requiresTool()
		.strength(3.0F, 3.0F)
		.luminance(s -> 3));
	public static final Block BLOQUE = new TransparentBlock(AbstractBlock.Settings.create()
		.mapColor(MapColor.PINK)
		.requiresTool()
		.strength(5.0F, 6.0F)
		.sounds(BlockSoundGroup.AMETHYST_BLOCK)
		.nonOpaque()
		.allowsSpawning((s, w, p, t) -> false)
		.solidBlock((s, w, p) -> false)
		.suffocates((s, w, p) -> false)
		.blockVision((s, w, p) -> false));

	// ---------- objetos ----------
	public static final Item EN_BRUTO = new Item(new Item.Settings());
	public static final Item GEMA = new Item(new Item.Settings());

	// ---------- herramientas: durabilidad 2200, minado 9.5, encantabilidad 16 ----------
	public static final ToolMaterial HERRAMIENTA = new ToolMaterial() {
		@Override public int getDurability() { return 2200; }
		@Override public float getMiningSpeedMultiplier() { return 9.5F; }
		@Override public float getAttackDamage() { return 4.5F; }
		@Override public TagKey<Block> getInverseTag() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
		@Override public int getEnchantability() { return 16; }
		@Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(GEMA); }
	};
	public static final Item ESPADA = new SwordItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(12.0, 1.6)));
	public static final Item PICO = new PickaxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(6.5, 1.2)));
	public static final Item HACHA = new AxeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(10.5, 1.0)));
	public static final Item PALA = new ShovelItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(7.0, 1.0)));
	public static final Item AZADA = new HoeItem(HERRAMIENTA, new Item.Settings().attributeModifiers(atributos(1.0, 4.0)));

	// ---------- armadura: defensa 22, dureza 14, empuje 40 %, encantabilidad 18 ----------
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
		Registry.register(Registries.BLOCK, id("aurorita_ore"), MINERAL);
		Registry.register(Registries.BLOCK, id("aurorita_block"), BLOQUE);
		objeto("aurorita_ore", new BlockItem(MINERAL, new Item.Settings()));
		objeto("aurorita_block", new BlockItem(BLOQUE, new Item.Settings()));
		objeto("raw_aurorita", EN_BRUTO);
		objeto("aurorita", GEMA);
		objeto("aurorita_sword", ESPADA);
		objeto("aurorita_pickaxe", PICO);
		objeto("aurorita_axe", HACHA);
		objeto("aurorita_shovel", PALA);
		objeto("aurorita_hoe", AZADA);

		EnumMap<ArmorItem.Type, Integer> defensa = new EnumMap<>(ArmorItem.Type.class);
		defensa.put(ArmorItem.Type.HELMET, 3);
		defensa.put(ArmorItem.Type.CHESTPLATE, 9);
		defensa.put(ArmorItem.Type.LEGGINGS, 7);
		defensa.put(ArmorItem.Type.BOOTS, 3);
		defensa.put(ArmorItem.Type.BODY, 11);
		ARMADURA = Registry.registerReference(Registries.ARMOR_MATERIAL, ARMADURA_ID, new ArmorMaterial(defensa, 18,
			SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, () -> Ingredient.ofItems(GEMA),
			List.of(new ArmorMaterial.Layer(ARMADURA_ID)), 3.5F, 0.1F));
		CASCO = objeto("aurorita_helmet", new ArmorItem(ARMADURA, ArmorItem.Type.HELMET, new Item.Settings().maxDamage(ArmorItem.Type.HELMET.getMaxDamage(42))));
		PETO = objeto("aurorita_chestplate", new ArmorItem(ARMADURA, ArmorItem.Type.CHESTPLATE, new Item.Settings().maxDamage(ArmorItem.Type.CHESTPLATE.getMaxDamage(42))));
		GREBAS = objeto("aurorita_leggings", new ArmorItem(ARMADURA, ArmorItem.Type.LEGGINGS, new Item.Settings().maxDamage(ArmorItem.Type.LEGGINGS.getMaxDamage(42))));
		BOTAS = objeto("aurorita_boots", new ArmorItem(ARMADURA, ArmorItem.Type.BOOTS, new Item.Settings().maxDamage(ArmorItem.Type.BOOTS.getMaxDamage(42))));

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.NATURAL).register(e -> e.addAfter(Items.ANCIENT_DEBRIS, MINERAL));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(e -> e.addAfter(Items.NETHERITE_BLOCK, BLOQUE));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(e -> e.addAfter(Items.NETHERITE_INGOT, EN_BRUTO, GEMA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.addAfter(Items.NETHERITE_HOE, PALA, PICO, HACHA, AZADA));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> {
			e.addAfter(Items.NETHERITE_SWORD, ESPADA);
			e.addAfter(Items.NETHERITE_AXE, HACHA);
			e.addAfter(Items.NETHERITE_BOOTS, CASCO, PETO, GREBAS, BOTAS);
		});

		// picos y laderas nevadas, Y 90 a 256 (ver worldgen/placed_feature/aurorita_ore.json)
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(BiomeKeys.JAGGED_PEAKS, BiomeKeys.FROZEN_PEAKS, BiomeKeys.SNOWY_SLOPES),
			GenerationStep.Feature.UNDERGROUND_ORES,
			RegistryKey.of(RegistryKeys.PLACED_FEATURE, id("aurorita_ore")));
	}
}
