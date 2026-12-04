package fabisafio.economia;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Los paquetes del cajero y del saldo (los mismos en el servidor y en la vista). */
public final class CajeroRed {
	private CajeroRed() {
	}

	public static void registrarTipos() {
		PayloadTypeRegistry.playS2C().register(AbrirS2C.ID, AbrirS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(SaldoS2C.ID, SaldoS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(RespuestaS2C.ID, RespuestaS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(AccionC2S.ID, AccionC2S.CODEC);
	}

	/** Abre la pantalla del cajero con el saldo del jugador. */
	public record AbrirS2C(BlockPos pos, long saldo) implements CustomPayload {
		public static final CustomPayload.Id<AbrirS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "cajero_abrir"));
		public static final PacketCodec<PacketByteBuf, AbrirS2C> CODEC = PacketCodec.of(AbrirS2C::escribir, AbrirS2C::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(AbrirS2C m, PacketByteBuf b) {
			b.writeBlockPos(m.pos);
			b.writeLong(m.saldo);
		}

		private static AbrirS2C leer(PacketByteBuf b) {
			return new AbrirS2C(b.readBlockPos(), b.readLong());
		}
	}

	/** El saldo nuevo (al entrar, al revivir y cada vez que cambia). */
	public record SaldoS2C(long saldo) implements CustomPayload {
		public static final CustomPayload.Id<SaldoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "saldo"));
		public static final PacketCodec<PacketByteBuf, SaldoS2C> CODEC = PacketCodec.of(SaldoS2C::escribir, SaldoS2C::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(SaldoS2C m, PacketByteBuf b) {
			b.writeLong(m.saldo);
		}

		private static SaldoS2C leer(PacketByteBuf b) {
			return new SaldoS2C(b.readLong());
		}
	}

	/** Si salió bien o qué falló (clave corta que la pantalla traduce). */
	public record RespuestaS2C(boolean ok, String clave) implements CustomPayload {
		public static final CustomPayload.Id<RespuestaS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "cajero_respuesta"));
		public static final PacketCodec<PacketByteBuf, RespuestaS2C> CODEC = PacketCodec.of(RespuestaS2C::escribir, RespuestaS2C::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(RespuestaS2C m, PacketByteBuf b) {
			b.writeBoolean(m.ok);
			b.writeString(m.clave, 32);
		}

		private static RespuestaS2C leer(PacketByteBuf b) {
			return new RespuestaS2C(b.readBoolean(), b.readString(32));
		}
	}

	/** Ingresar o sacar: cuántas monedas de 100, de 10 y de 1. */
	public record AccionC2S(BlockPos pos, boolean ingresar, int de100, int de10, int de1) implements CustomPayload {
		public static final CustomPayload.Id<AccionC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "cajero_accion"));
		public static final PacketCodec<PacketByteBuf, AccionC2S> CODEC = PacketCodec.of(AccionC2S::escribir, AccionC2S::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(AccionC2S m, PacketByteBuf b) {
			b.writeBlockPos(m.pos);
			b.writeBoolean(m.ingresar);
			b.writeVarInt(m.de100);
			b.writeVarInt(m.de10);
			b.writeVarInt(m.de1);
		}

		private static AccionC2S leer(PacketByteBuf b) {
			return new AccionC2S(b.readBlockPos(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt());
		}
	}
}
