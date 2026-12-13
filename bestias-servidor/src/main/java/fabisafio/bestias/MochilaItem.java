package fabisafio.bestias;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** La mochila del zombie mochilero: clic derecho para abrirla; trae de 4 a 8 cosas al azar y se gasta. */
public class MochilaItem extends Item {
	public MochilaItem(Settings s) {
		super(s);
	}

	@Override
	public TypedActionResult<ItemStack> use(World w, PlayerEntity p, Hand mano) {
		ItemStack m = p.getStackInHand(mano);
		if (!w.isClient) {
			Random r = p.getRandom();
			int n = 4 + r.nextInt(5);
			for (int i = 0; i < n; i++) {
				p.getInventory().offerOrDrop(cosa(r));
			}
			w.playSound(null, p.getBlockPos(), SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, SoundCategory.PLAYERS, 1.0F, 0.9F);
			m.decrementUnlessCreative(1, p);
		}
		return TypedActionResult.success(m, w.isClient());
	}

	private static ItemStack cosa(Random r) {
		int k = r.nextInt(100);
		if (k < 15) {
			return new ItemStack(Items.BREAD, 1 + r.nextInt(3));
		} else if (k < 27) {
			return new ItemStack(Items.COOKED_BEEF, 1 + r.nextInt(2));
		} else if (k < 37) {
			return new ItemStack(Items.APPLE, 1 + r.nextInt(3));
		} else if (k < 52) {
			return new ItemStack(Items.TORCH, 4 + r.nextInt(5));
		} else if (k < 64) {
			return new ItemStack(Items.COAL, 2 + r.nextInt(5));
		} else if (k < 75) {
			return new ItemStack(Items.IRON_INGOT, 1 + r.nextInt(3));
		} else if (k < 87) {
			return new ItemStack(Items.ARROW, 4 + r.nextInt(7));
		} else if (k < 91) {
			return new ItemStack(Items.MAP);
		} else if (k < 94) {
			return new ItemStack(Items.IRON_PICKAXE);
		} else if (k < 97) {
			return new ItemStack(Items.IRON_SWORD);
		}
		return new ItemStack(Items.IRON_AXE);
	}
}
