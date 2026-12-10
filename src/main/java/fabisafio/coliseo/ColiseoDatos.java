package fabisafio.coliseo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/**
 * Lo que el coliseo guarda en el mundo: la "generación" (el palo de borrado la sube y todo jefe o esbirro de una generación
 * anterior desaparece al cargarse) y los bloques de suelo que la lava del Gólem tiene cambiados, para devolverlos aunque el servidor se caiga.
 */
public final class ColiseoDatos extends PersistentState {
	private static final PersistentState.Type<ColiseoDatos> TIPO = new PersistentState.Type<>(ColiseoDatos::new, ColiseoDatos::leer, null);

	public record Pendiente(String dimension, BlockPos pos, BlockState estado) {
	}

	public int gen;
	public final List<Pendiente> pendientes = new ArrayList<>();
	/** El coliseo construido: dimensión, esquina de entrada, giro (0 este, 1 sur, 2 oeste, 3 norte) y salas ya vencidas (bits 0 a 2). */
	public String dim = "";
	public BlockPos origen = BlockPos.ORIGIN;
	public int giro;
	public boolean construido;
	public int abiertos;

	public static ColiseoDatos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_coliseo");
	}

	public void pend(String dimension, BlockPos pos, BlockState original) {
		pendientes.add(new Pendiente(dimension, pos.toImmutable(), original));
		markDirty();
	}

	public void quitar(String dimension, BlockPos pos) {
		pendientes.removeIf(p -> p.dimension().equals(dimension) && p.pos().equals(pos));
		markDirty();
	}

	private static ColiseoDatos leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		ColiseoDatos d = new ColiseoDatos();
		d.gen = nbt.getInt("Gen");
		d.dim = nbt.getString("Dim");
		d.origen = BlockPos.fromLong(nbt.getLong("Origen"));
		d.giro = nbt.getInt("Giro");
		d.construido = nbt.getBoolean("Construido");
		d.abiertos = nbt.getInt("Abiertos");
		NbtList lista = nbt.getList("Pendientes", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < lista.size(); i++) {
			NbtCompound c = lista.getCompound(i);
			BlockState e = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), c.getCompound("Estado"));
			d.pendientes.add(new Pendiente(c.getString("Dim"), BlockPos.fromLong(c.getLong("Pos")), e));
		}
		return d;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		nbt.putInt("Gen", gen);
		nbt.putString("Dim", dim);
		nbt.putLong("Origen", origen.asLong());
		nbt.putInt("Giro", giro);
		nbt.putBoolean("Construido", construido);
		nbt.putInt("Abiertos", abiertos);
		NbtList lista = new NbtList();
		for (Pendiente p : pendientes) {
			NbtCompound c = new NbtCompound();
			c.putString("Dim", p.dimension());
			c.putLong("Pos", p.pos().asLong());
			c.put("Estado", NbtHelper.fromBlockState(p.estado()));
			lista.add(c);
		}
		nbt.put("Pendientes", lista);
		return nbt;
	}
}
