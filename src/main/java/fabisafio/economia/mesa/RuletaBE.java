package fabisafio.economia.mesa;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/**
 * El giro de la mesa de ruleta que ven todos: cuándo empezó, en qué casilla cae y los últimos resultados.
 * Es igual en el servidor y en la vista; quién apuesta y cuánto lo lleva solo el servidor.
 */
public class RuletaBE extends BlockEntity {
	/** Lo que dura el giro (7 s). */
	public static final int DURACION = 140;
	/** Un poco más, para no dejar girar otra antes de que la bola termine de caer en pantallas atrasadas. */
	public static final int MARGEN = 4;

	public long inicio = -100000L;
	public int casilla = -1;
	public String rueda = "";
	public String historial = "";
	/** Solo del cliente: la última casilla por la que pasó la bola (para los clics). */
	public int ultimoClic = -1;
	public boolean sono;

	public RuletaBE(BlockPos pos, BlockState state) {
		super(Mesa.BE_RULETA, pos, state);
	}

	public boolean ocupada(long ahora) {
		return ahora < inicio + DURACION + MARGEN;
	}

	/** Lo que falta del giro en ticks (0 si ya terminó). */
	public int resto(long ahora) {
		return (int) Math.max(0L, inicio + DURACION - ahora);
	}

	/** Deja la rueda con las casillas que manda la configuración (sin girar). */
	public void poner(String rueda) {
		if (!rueda.equals(this.rueda)) {
			this.rueda = rueda;
			markDirty();
			if (world != null) {
				world.updateListeners(pos, getCachedState(), getCachedState(), 3);
			}
		}
	}

	public void girar(long ahora, int idx, String rueda) {
		this.inicio = ahora;
		this.casilla = idx;
		this.rueda = rueda;
		this.historial += rueda.charAt(idx);
		if (historial.length() > 14) {
			historial = historial.substring(historial.length() - 14);
		}
		markDirty();
		if (world != null) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
		}
	}

	private void escribir(NbtCompound tag) {
		tag.putLong("Inicio", inicio);
		tag.putInt("Casilla", casilla);
		tag.putString("Rueda", rueda);
		tag.putString("Historial", historial);
	}

	@Override
	protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(tag, registros);
		escribir(tag);
	}

	@Override
	protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(tag, registros);
		if (tag.contains("Inicio")) {
			long nuevo = tag.getLong("Inicio");
			if (nuevo != inicio) {
				sono = false;
				ultimoClic = -1;
			}
			inicio = nuevo;
		}
		casilla = tag.contains("Casilla") ? tag.getInt("Casilla") : -1;
		rueda = tag.getString("Rueda");
		historial = tag.getString("Historial");
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registros) {
		NbtCompound tag = new NbtCompound();
		escribir(tag);
		return tag;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
