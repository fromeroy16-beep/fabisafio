package fabisafio.pilar;

import fabisafio.misiones.Misiones;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Guarda cuándo empezó la animación de "misión completada"; el cliente la dibuja a partir de eso. */
public class PilarBE extends BlockEntity {
	public static final int DURACION = 216;
	/** Pilares cargados en el cliente (para la animación). */
	public static final Set<PilarBE> CLIENTES = ConcurrentHashMap.newKeySet();
	public long inicio = -100000L;

	public PilarBE(BlockPos pos, BlockState s) {
		super(Pilar.BE, pos, s);
	}

	@Override
	public void setWorld(World w) {
		super.setWorld(w);
		if (w != null && w.isClient) {
			CLIENTES.add(this);
		}
	}

	@Override
	public void markRemoved() {
		super.markRemoved();
		CLIENTES.remove(this);
	}

	public boolean ocupado() {
		if (world == null) {
			return false;
		}
		long d = world.getTime() - inicio;
		return d >= 0L && d < DURACION;
	}

	public void animar(ServerWorld w) {
		inicio = w.getTime();
		w.playSound(null, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, Pilar.SONIDO, SoundCategory.BLOCKS, 2.0F, 1.0F);
		markDirty();
		w.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	public static void tickServidor(World w, BlockPos pos, BlockState s, PilarBE be) {
		if (w instanceof ServerWorld sw && (w.getTime() + pos.asLong()) % 20L == 0L) {
			Misiones m = Misiones.get(sw.getServer());
			m.agregarPilar(sw, pos);
			Cartel.actualizar(sw, pos, m);
		}
	}

	@Override
	protected void writeNbt(NbtCompound t, RegistryWrapper.WrapperLookup r) {
		super.writeNbt(t, r);
		t.putLong("Inicio", inicio);
	}

	@Override
	protected void readNbt(NbtCompound t, RegistryWrapper.WrapperLookup r) {
		super.readNbt(t, r);
		inicio = t.contains("Inicio") ? t.getLong("Inicio") : -100000L;
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup r) {
		return createNbt(r);
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
