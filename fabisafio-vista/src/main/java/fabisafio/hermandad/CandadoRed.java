package fabisafio.hermandad;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Los paquetes del menú del candado (los mismos en el servidor y en la vista). */
public final class CandadoRed {
	private CandadoRed() {
	}

	public static void registrarTipos() {
		PayloadTypeRegistry.playS2C().register(AbrirS2C.ID, AbrirS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(ModoC2S.ID, ModoC2S.CODEC);
	}

	/** Abre el menú del candado de un bloque: modo actual (0 cualquiera, 1 hermandad, 2 solo propietario), dueño y su hermandad. */
	public record AbrirS2C(BlockPos pos, int modo, String dueno, String hermandad) implements CustomPayload {
		public static final CustomPayload.Id<AbrirS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "candado_abrir"));
		public static final PacketCodec<PacketByteBuf, AbrirS2C> CODEC = PacketCodec.of(AbrirS2C::escribir, AbrirS2C::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(AbrirS2C m, PacketByteBuf b) {
			b.writeBlockPos(m.pos);
			b.writeVarInt(m.modo);
			b.writeString(m.dueno, 64);
			b.writeString(m.hermandad, 64);
		}

		private static AbrirS2C leer(PacketByteBuf b) {
			return new AbrirS2C(b.readBlockPos(), b.readVarInt(), b.readString(64), b.readString(64));
		}
	}

	/** El dueño eligió un modo para su bloque. */
	public record ModoC2S(BlockPos pos, int modo) implements CustomPayload {
		public static final CustomPayload.Id<ModoC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "candado_modo"));
		public static final PacketCodec<PacketByteBuf, ModoC2S> CODEC = PacketCodec.of(ModoC2S::escribir, ModoC2S::leer);

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}

		private static void escribir(ModoC2S m, PacketByteBuf b) {
			b.writeBlockPos(m.pos);
			b.writeVarInt(m.modo);
		}

		private static ModoC2S leer(PacketByteBuf b) {
			return new ModoC2S(b.readBlockPos(), b.readVarInt());
		}
	}
}
