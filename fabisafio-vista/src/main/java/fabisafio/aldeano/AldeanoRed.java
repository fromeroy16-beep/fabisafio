package fabisafio.aldeano;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Los paquetes del Aldeano Fabisafío: el servidor manda sus tratos y el cliente solo pide acciones. */
public final class AldeanoRed {
	private static boolean listo;

	private AldeanoRed() {
	}

	/** Los tratos para este jugador. {@code abrir} = abrir la pantalla; si no, solo se actualiza la que está abierta (o se cierra si el json dice cerrar). */
	public record EstadoS2C(int entidad, boolean abrir, String json) implements CustomPayload {
		public static final CustomPayload.Id<EstadoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aldeano_estado"));
		public static final PacketCodec<PacketByteBuf, EstadoS2C> CODEC = PacketCodec.of((m, b) -> {
			b.writeVarInt(m.entidad);
			b.writeBoolean(m.abrir);
			b.writeString(m.json, 30000);
		}, b -> new EstadoS2C(b.readVarInt(), b.readBoolean(), b.readString(30000)));

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Una acción del jugador ("tratar:3", "regenerar", "cerrar"). El servidor la valida entera. */
	public record AccionC2S(int entidad, String accion) implements CustomPayload {
		public static final CustomPayload.Id<AccionC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aldeano_accion"));
		public static final PacketCodec<PacketByteBuf, AccionC2S> CODEC = PacketCodec.of((m, b) -> {
			b.writeVarInt(m.entidad);
			b.writeString(m.accion, 40);
		}, b -> new AccionC2S(b.readVarInt(), b.readString(40)));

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
		PayloadTypeRegistry.playS2C().register(EstadoS2C.ID, EstadoS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(AccionC2S.ID, AccionC2S.CODEC);
	}
}
