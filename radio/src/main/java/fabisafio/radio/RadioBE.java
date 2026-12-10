package fabisafio.radio;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.ComponentMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/** Guarda la dirección de la radio y se la manda a los jugadores que están cerca. */
public class RadioBE extends BlockEntity {
	private String url = "";
	/** Porcentaje: 100 es normal, menos baja el volumen y el alcance, más los sube. */
	private int volumen = 100;

	public RadioBE(BlockPos pos, BlockState estado) {
		super(Radio.BE, pos, estado);
	}

	public String getUrl() {
		return url;
	}

	public int getVolumen() {
		return volumen;
	}

	public void ponerAjustes(String nueva, int vol) {
		if (nueva.equals(url) && vol == volumen) {
			return;
		}
		url = nueva;
		volumen = vol;
		markDirty();
		if (world != null) {
			world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(nbt, registros);
		nbt.putString("url", url);
		nbt.putInt("vol", volumen);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(nbt, registros);
		url = nbt.getString("url");
		volumen = nbt.contains("vol") ? nbt.getInt("vol") : 100;
	}

	/** Al recoger la radio, la dirección viaja en el objeto. */
	@Override
	protected void addComponents(ComponentMap.Builder b) {
		super.addComponents(b);
		if (!url.isEmpty()) {
			b.add(Radio.URL_ITEM, url);
		}
		if (volumen != 100) {
			b.add(Radio.VOLUMEN_ITEM, volumen);
		}
	}

	/** Al ponerla, el bloque sigue sonando lo que sonaba en la mano. */
	@Override
	protected void readComponents(BlockEntity.ComponentsAccess c) {
		super.readComponents(c);
		url = c.getOrDefault(Radio.URL_ITEM, "");
		volumen = c.getOrDefault(Radio.VOLUMEN_ITEM, 100);
		if (world != null && !world.isClient) {
			world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
		}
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
