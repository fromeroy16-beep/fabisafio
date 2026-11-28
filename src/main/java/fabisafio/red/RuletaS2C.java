package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Empieza la animación de la ruleta en el cliente. {@code secuencia}: 0 nada, 1 ruleta con la entrada del Momento Peñis
 * (solo unos jugadores), 2 ruleta con todo el Momento Peñis (la música va en una sola pista, sin cortes). {@code cine}: la
 * cinemática que se va a ver, para que el cliente la lea antes.
 */
public record RuletaS2C(int result, float startAngle, int spins, float offset, String who, boolean mini, int secuencia, String cine) implements CustomPayload {
	public static final CustomPayload.Id<RuletaS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "ruleta"));
	public static final PacketCodec<PacketByteBuf, RuletaS2C> CODEC = PacketCodec.of(RuletaS2C::escribir, RuletaS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(RuletaS2C m, PacketByteBuf b) {
		b.writeVarInt(m.result);
		b.writeFloat(m.startAngle);
		b.writeVarInt(m.spins);
		b.writeFloat(m.offset);
		b.writeString(m.who);
		b.writeBoolean(m.mini);
		b.writeVarInt(m.secuencia);
		b.writeString(m.cine);
	}

	private static RuletaS2C leer(PacketByteBuf b) {
		return new RuletaS2C(b.readVarInt(), b.readFloat(), b.readVarInt(), b.readFloat(), b.readString(), b.readBoolean(), b.readVarInt(), b.readString());
	}
}
