package fabisafio.radio;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/** Guarda la dirección de la radio y se la manda a los jugadores que están cerca. */
public class RadioBE extends BlockEntity {
	private String url = "";

	public RadioBE(BlockPos pos, BlockState estado) {
		super(Radio.BE, pos, estado);
	}

	public String getUrl() {
		return url;
	}

	public void ponerUrl(String nueva) {
		if (nueva.equals(url)) {
			return;
		}
		url = nueva;
		markDirty();
		if (world != null) {
			world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(nbt, registros);
		nbt.putString("url", url);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(nbt, registros);
		url = nbt.getString("url");
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registros) {
		return createNbt(registros);
	}
}
