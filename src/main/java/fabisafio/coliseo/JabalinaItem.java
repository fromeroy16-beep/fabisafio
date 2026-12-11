package fabisafio.coliseo;

import java.util.function.Consumer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

/**
 * La jabalina de gladiador: un tridente con otro aspecto. Se usa cuerpo a cuerpo (9 de daño) y se lanza con clic derecho; con
 * Lealtad vuelve a la mano. Tras lanzarla no se puede volver a lanzar durante 4 segundos. Riptide no hace nada en ella.
 * Esta clase es idéntica en el servidor y en vista (el cliente necesita saber que es una lanza para la animación).
 */
public class JabalinaItem extends TridentItem {
	public static final int ESPERA = 80;
	/** Para quien quiera seguir la jabalina lanzada (el servidor lo usa para el estallido al clavarse). */
	public static Consumer<TridentEntity> AL_LANZAR = e -> {
	};

	public JabalinaItem(Item.Settings settings) {
		super(settings);
	}

	public static Item.Settings ajustes() {
		return new Item.Settings().maxCount(1).maxDamage(300).rarity(Rarity.RARE)
			.attributeModifiers(AttributeModifiersComponent.builder()
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, new EntityAttributeModifier(Item.BASE_ATTACK_DAMAGE_MODIFIER_ID, 8.0,
					EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
				.add(EntityAttributes.GENERIC_ATTACK_SPEED, new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID, -2.9,
					EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
				.build())
			.component(DataComponentTypes.TOOL, TridentItem.createToolComponent());
	}

	@Override
	public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
		if (!(user instanceof PlayerEntity p)) {
			return;
		}
		int usado = getMaxUseTime(stack, user) - remainingUseTicks;
		if (usado < 10 || stack.getDamage() >= stack.getMaxDamage() - 1) {
			return;
		}
		if (!world.isClient) {
			stack.damage(1, p, LivingEntity.getSlotForHand(user.getActiveHand()));
			TridentEntity t = new TridentEntity(world, p, stack);
			t.setVelocity(p, p.getPitch(), p.getYaw(), 0.0F, 2.5F, 1.0F);
			if (p.isInCreativeMode()) {
				t.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
			}
			world.spawnEntity(t);
			world.playSoundFromEntity(null, t, SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.PLAYERS, 1.0F, 1.0F);
			if (!p.isInCreativeMode()) {
				p.getInventory().removeOne(stack);
			}
			AL_LANZAR.accept(t);
		}
		p.incrementStat(Stats.USED.getOrCreateStat(this));
		p.getItemCooldownManager().set(this, ESPERA);
	}
}
