package fabisafio.economia.mesa;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Los paquetes de las mesas: el servidor manda el estado y el cliente solo pide acciones. */
public final class MesaRed {
	private static boolean listo;

	private MesaRed() {
	}

	/** El estado de la partida de este jugador en una mesa. {@code abrir} = abrir la pantalla; si no, solo se actualiza la que está abierta. */
	public record EstadoS2C(BlockPos pos, String juego, boolean abrir, String json) implements CustomPayload {
		public static final CustomPayload.Id<EstadoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "mesa_estado"));
		public static final PacketCodec<PacketByteBuf, EstadoS2C> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeString(m.juego, 32);
			b.writeBoolean(m.abrir);
			b.writeString(m.json, 30000);
		}, b -> new EstadoS2C(b.readBlockPos(), b.readString(32), b.readBoolean(), b.readString(30000)));

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Una acción del jugador ("apostar:50", "pedir"...). El servidor la valida entera. */
	public record AccionC2S(BlockPos pos, String accion) implements CustomPayload {
		public static final CustomPayload.Id<AccionC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "mesa_accion"));
		public static final PacketCodec<PacketByteBuf, AccionC2S> CODEC = PacketCodec.of((m, b) -> {
			b.writeBlockPos(m.pos);
			b.writeString(m.accion, 120);
		}, b -> new AccionC2S(b.readBlockPos(), b.readString(120)));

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
