package fabisafio.pool;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Los paquetes de la mesa de pool: el servidor manda las bolas y el estado; el cliente solo pide acciones y manda el tiro. */
public final class PoolRed {
	private static boolean listo;

	private PoolRed() {
	}

	/** Las posiciones de las 16 bolas (y, si {@code fuerza} > 0, que alguien acaba de pegarle con el taco). */
	public record BolasS2C(BlockPos pos, boolean mov, int vivas, float[] x, float[] z, float aim, float fuerza) implements CustomPayload {
		public static final CustomPayload.Id<BolasS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "pool_bolas"));
		public static final PacketCodec<PacketByteBuf, BolasS2C> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeBoolean(m.mov);
			b.writeInt(m.vivas);
			for (int i = 0; i < PoolMedidas.N; i++) {
				b.writeFloat(m.x[i]);
				b.writeFloat(m.z[i]);
			}
			b.writeFloat(m.aim);
			b.writeFloat(m.fuerza);
		}, b -> {
			BlockPos pos = b.readBlockPos();
			boolean mov = b.readBoolean();
			int vivas = b.readInt();
			float[] x = new float[PoolMedidas.N];
			float[] z = new float[PoolMedidas.N];
			for (int i = 0; i < PoolMedidas.N; i++) {
				x[i] = b.readFloat();
				z[i] = b.readFloat();
			}
			return new BolasS2C(pos, mov, vivas, x, z, b.readFloat(), b.readFloat());
		});

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** El estado de la partida para un jugador. {@code abrir} = es porque tocó la mesa (el JSON dice si es para tirar o para ver la pantalla). */
	public record EstadoS2C(BlockPos pos, boolean abrir, String json) implements CustomPayload {
		public static final CustomPayload.Id<EstadoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "pool_estado"));
		public static final PacketCodec<PacketByteBuf, EstadoS2C> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeBoolean(m.abrir);
			b.writeString(m.json, 30000);
		}, b -> new EstadoS2C(b.readBlockPos(), b.readBoolean(), b.readString(30000)));

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Una acción de la pantalla ("retar:50", "aceptar", "cancelar", "abandonar", "modo", "reiniciar"). */
	public record AccionC2S(BlockPos pos, String accion) implements CustomPayload {
		public static final CustomPayload.Id<AccionC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "pool_accion"));
		public static final PacketCodec<PacketByteBuf, AccionC2S> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeString(m.accion, 60);
		}, b -> new AccionC2S(b.readBlockPos(), b.readString(60)));

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** El tiro: hacia dónde (ángulo en la mesa) y con qué fuerza (0 a 1). El servidor valida todo. */
	public record TiroC2S(BlockPos pos, float aim, float fuerza) implements CustomPayload {
		public static final CustomPayload.Id<TiroC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "pool_tiro"));
		public static final PacketCodec<PacketByteBuf, TiroC2S> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeFloat(m.aim);
			b.writeFloat(m.fuerza);
		}, b -> new TiroC2S(b.readBlockPos(), b.readFloat(), b.readFloat()));

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public static synchronized void registrarTipos() {
		if (listo) {
			return;
		}
		listo = true;
		PayloadTypeRegistry.playS2C().register(BolasS2C.ID, BolasS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(EstadoS2C.ID, EstadoS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(AccionC2S.ID, AccionC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(TiroC2S.ID, TiroC2S.CODEC);
	}
}
