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
 * La escena de la mesa de ruleta rusa que ven todos los que están cerca: quién tiene el revólver, en qué parte
 * de la secuencia va (cargar, esperar, disparar, guardar) y desde cuándo. Es igual en el servidor y en la vista.
 * En qué recámara está la bala nunca se guarda aquí: solo lo sabe el servidor.
 */
public class RusaBE extends BlockEntity {
	/** Cargar la bala, cerrar el tambor y hacerlo girar (8 s). */
	public static final int CARGA = 160;
	/** Subir el revólver a la oreja, amartillar, aguantar y disparar (3,6 s). */
	public static final int DISPARO = 72;
	/** Dejar el revólver en la mesa (1,2 s). */
	public static final int GUARDAR = 24;
	/** Un poco más, para no dejar actuar antes de que se vea terminar en pantallas atrasadas. */
	public static final int MARGEN = 4;

	public static final int REPOSO = 0;
	public static final int CARGANDO = 1;
	public static final int ESPERA = 2;
	public static final int DISPARANDO = 3;
	public static final int GUARDANDO = 4;

	/** El que tiene el revólver (UUID) o vacío. */
	public String jugador = "";
	public long inicio = -100000L;
	public int modo = REPOSO;
	/** Disparos sobrevividos antes del que se está haciendo (en DISPARANDO) o ya sobrevividos (en las demás). */
	public int k;
	/** Hasta dónde queda girado el tambor al soltarlo (solo se ve; no tiene que ver con dónde está la bala). */
	public int vis;
	public boolean bang;
	/** Dónde estaba parado el que juega al empezar (el revólver queda en la mesa del lado de él). */
	public float px;
	public float pz;
	/** Solo del cliente: cuántos sonidos de la secuencia ya sonaron y por qué casilla pasó el tambor. */
	public int sonido;
	public int ultimoClic = -1;

	public RusaBE(BlockPos pos, BlockState state) {
		super(Mesa.BE_RUSA, pos, state);
	}

	/** Cuándo termina lo que se está mostrando (en ticks del mundo); 0 si nada. */
	public long fin() {
		return switch (modo) {
			case CARGANDO -> inicio + CARGA;
			case DISPARANDO -> inicio + DISPARO + (bang ? GUARDAR : 0);
			case GUARDANDO -> inicio + GUARDAR;
			default -> 0L;
		};
	}

	/** Lo que falta de la secuencia en ticks (0 si ya terminó). */
	public int resto(long ahora) {
		return (int) Math.max(0L, fin() + MARGEN - ahora);
	}

	public void cargar(long ahora, String quien, int vis, float px, float pz) {
		this.jugador = quien;
		this.inicio = ahora;
		this.modo = CARGANDO;
		this.k = 0;
		this.vis = vis;
		this.bang = false;
		this.px = px;
		this.pz = pz;
		cambio();
	}

	public void disparar(long ahora, int antes, boolean bang) {
		this.inicio = ahora;
		this.modo = DISPARANDO;
		this.k = antes;
		this.bang = bang;
		cambio();
	}

	public void guardar(long ahora, int sobrevividos) {
		this.inicio = ahora;
		this.modo = GUARDANDO;
		this.k = sobrevividos;
		this.bang = false;
		cambio();
	}

	public void reposo() {
		if (modo != REPOSO) {
			this.modo = REPOSO;
			this.bang = false;
			cambio();
		}
	}

	private void cambio() {
		markDirty();
		if (world != null) {
			world.updateListeners(pos, getCachedState(), getCachedState(), 3);
		}
	}

	private void escribir(NbtCompound tag) {
		tag.putString("Jugador", jugador);
		tag.putLong("Inicio", inicio);
		tag.putInt("Modo", modo);
		tag.putInt("K", k);
		tag.putInt("Vis", vis);
		tag.putBoolean("Bang", bang);
		tag.putFloat("PX", px);
		tag.putFloat("PZ", pz);
	}

	@Override
	protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(tag, registros);
		escribir(tag);
	}

	@Override
	protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(tag, registros);
		long nuevo = tag.getLong("Inicio");
		int m = tag.getInt("Modo");
		if (nuevo != inicio || m != modo) {
			sonido = 0;
			ultimoClic = -1;
		}
		inicio = nuevo;
		modo = m;
		jugador = tag.getString("Jugador");
		k = tag.getInt("K");
		vis = tag.getInt("Vis");
		bang = tag.getBoolean("Bang");
		px = tag.getFloat("PX");
		pz = tag.getFloat("PZ");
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
