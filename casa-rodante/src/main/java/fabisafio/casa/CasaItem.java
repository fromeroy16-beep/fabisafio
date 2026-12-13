package fabisafio.casa;

import java.util.UUID;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Al usarlo sobre un bloque deja la casa rodante mirando hacia donde miras. Guarda qué casa es (su interior). */
public class CasaItem extends Item {
	public CasaItem(Settings settings) {
		super(settings);
	}

	public static ItemStack con(UUID casa) {
		ItemStack s = new ItemStack(CasaRodante.ITEM);
		NbtCompound n = new NbtCompound();
		n.putUuid("casa", casa);
		s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(n));
		return s;
	}

	static UUID casaDe(ItemStack s) {
		NbtComponent c = s.get(DataComponentTypes.CUSTOM_DATA);
		if (c != null) {
			NbtCompound n = c.copyNbt();
			if (n.containsUuid("casa")) {
				return n.getUuid("casa");
			}
		}
		return null;
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		World mundo = ctx.getWorld();
		if (mundo.isClient) {
			return ActionResult.SUCCESS;
		}
		PlayerEntity jugador = ctx.getPlayer();
		if (!(jugador instanceof ServerPlayerEntity sp) || !Permisos.puede(sp)) {
			if (jugador != null) {
				jugador.sendMessage(Text.literal("Solo roleplayers"), true);
			}
			return ActionResult.FAIL;
		}
		if (mundo.getRegistryKey().equals(Interior.MUNDO)) {
			return ActionResult.FAIL;
		}
		UUID id = casaDe(ctx.getStack());
		if (id == null) {
			id = CasasDatos.get(sp.getServer()).casaDe(sp.getUuid());
		}
		BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
		CasaRodanteEntity casa = CasaRodante.TIPO.create(mundo);
		if (casa == null) {
			return ActionResult.FAIL;
		}
		Vec3d sitio = Vec3d.ofBottomCenter(pos);
		casa.refreshPositionAndAngles(sitio.x, sitio.y, sitio.z, sp.getYaw(), 0f);
		casa.ponerCasa(id);
		if (!mundo.isSpaceEmpty(casa, casa.getBoundingBox())) {
			sp.sendMessage(Text.literal("No hay sitio"), true);
			return ActionResult.FAIL;
		}
		// una sola casa por interior en el mundo
		CasaRodanteEntity otra = Choques.buscar(((ServerWorld) mundo).getServer(), id);
		if (otra != null) {
			otra.removeAllPassengers();
			otra.discard();
		}
		mundo.spawnEntity(casa);
		ctx.getStack().decrement(1);
		return ActionResult.CONSUME;
	}
}
