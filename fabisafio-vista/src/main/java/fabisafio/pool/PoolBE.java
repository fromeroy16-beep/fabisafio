package fabisafio.pool;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/** Solo los datos que dibuja el cliente (las bolas y el paño); las reglas y las apuestas las lleva el servidor. */
public class PoolBE extends BlockEntity {
	private static final int N = PoolMedidas.N;
	public final float[] bx = new float[N];
	public final float[] bz = new float[N];
	public int vivas = 0xFFFF;
	public int fieltro;
	public int fase;

	public PoolBE(BlockPos pos, BlockState estado) {
		super(Pool.BE, pos, estado);
	}

	@Override
	protected void readNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(t, registros);
		fieltro = Math.max(0, Math.min(3, t.getInt("Fieltro")));
		int[] a = t.getIntArray("Bx");
		int[] b = t.getIntArray("Bz");
		if (a.length == N && b.length == N) {
			for (int i = 0; i < N; i++) {
				bx[i] = Float.intBitsToFloat(a[i]);
				bz[i] = Float.intBitsToFloat(b[i]);
			}
			vivas = t.getInt("Vivas");
		}
	}

	@Override
	protected void writeNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(t, registros);
		t.putInt("Fieltro", fieltro);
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
