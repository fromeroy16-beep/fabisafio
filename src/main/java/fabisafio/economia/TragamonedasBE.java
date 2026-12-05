package fabisafio.economia;

import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * El estado del rodillo (qué cara hay en cada uno y cuándo empezó a girar). Es igual en el servidor y en la vista;
 * las probabilidades y los premios no están aquí: los lleva solo el servidor.
 */
public class TragamonedasBE extends BlockEntity {
	public static final int CARAS = 8;
	public static final int RODILLOS = 3;
	public static final int TICKS_PALANCA = 18;
	public static final int RETRASO = 18;
	public static final int[] DURACION = {52, 61, 70};
	/** Las 8 caras de cada rodillo antes de que el servidor mande las suyas. */
	public static final String[] CARAS_DEFECTO = {"minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:emerald", "minecraft:diamond",
		"fabisafio:fabita_100"};

	public String[] caras = new String[CARAS];
	public int[] resultado = new int[RODILLOS];
	public int[] previo = new int[RODILLOS];
	public int[] duracion = DURACION.clone();
	public long inicio = -100000L;
	public boolean pagoPendiente;
	/** Quien jugó pagó con monedas físicas: el premio en fabitas sale también en monedas. */
	public boolean pagoFisico;
	public boolean iniciado;
	public boolean sonidoGiroPendiente;
	public UUID jugador;
	private ItemStack[] pilas;

	public TragamonedasBE(BlockPos pos, BlockState state) {
		super(Tragamonedas.BE, pos, state);
		for (int i = 0; i < CARAS; i++) {
			caras[i] = CARAS_DEFECTO[i % CARAS_DEFECTO.length];
		}
	}

	/** 0 clásica, 1 Aurorita, 2 Negra (la decide el bloque). */
	public int nivel() {
		return getCachedState().getBlock() instanceof TragamonedasBloque b ? b.nivel : 0;
	}

	public int ticksTotales() {
		return RETRASO + Math.max(duracion[0], Math.max(duracion[1], duracion[2])) + 4;
	}

	public boolean ocupada(World level) {
		return pagoPendiente || level.getTime() < inicio + ticksTotales();
	}

	public void sincronizar() {
		markDirty();
		if (world != null) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
		}
	}

	/** Las pilas de las caras para dibujarlas; se rehacen cuando llegan caras nuevas. */
	public ItemStack[] pilas() {
		if (pilas == null) {
			pilas = new ItemStack[CARAS];
			for (int i = 0; i < CARAS; i++) {
				Identifier id = Identifier.tryParse(caras[i]);
				Item item = id == null ? Items.BARRIER : Registries.ITEM.getOrEmpty(id).orElse(Items.BARRIER);
				pilas[i] = new ItemStack(item);
			}
		}
		return pilas;
	}

	private void escribirVisual(NbtCompound tag) {
		NbtList lista = new NbtList();
		for (String s : caras) {
			lista.add(NbtString.of(s));
		}
		tag.put("Caras", lista);
		tag.putIntArray("Resultado", resultado);
		tag.putIntArray("Previo", previo);
		tag.putLong("Inicio", inicio);
		tag.putBoolean("Pago", pagoPendiente);
	}

	@Override
	protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(tag, registros);
		escribirVisual(tag);
		if (jugador != null) {
			tag.putString("Jugador", jugador.toString());
		}
		tag.putBoolean("Fisico", pagoFisico);
	}

	@Override
	protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(tag, registros);
		if (tag.contains("Caras", NbtElement.LIST_TYPE)) {
			NbtList lista = tag.getList("Caras", NbtElement.STRING_TYPE);
			for (int i = 0; i < CARAS && i < lista.size(); i++) {
				caras[i] = lista.getString(i);
			}
			pilas = null;
			iniciado = true;
		}
		int[] pre = tag.getIntArray("Previo");
		if (pre.length == RODILLOS) {
			previo = pre;
		}
		int[] res = tag.getIntArray("Resultado");
		if (res.length == RODILLOS) {
			resultado = res;
		}
		if (tag.contains("Inicio")) {
			inicio = tag.getLong("Inicio");
		}
		pagoPendiente = tag.getBoolean("Pago");
		pagoFisico = tag.getBoolean("Fisico");
		try {
			jugador = tag.contains("Jugador") ? UUID.fromString(tag.getString("Jugador")) : null;
		} catch (IllegalArgumentException e) {
			jugador = null;
		}
	}

	/** A los clientes solo les llega lo que se dibuja (no quién jugó). */
	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registros) {
		NbtCompound tag = new NbtCompound();
		escribirVisual(tag);
		return tag;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
