package fabisafio.agujero;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Lo que el cliente necesita para dibujar los agujeros negros y su cielo: si el evento está en marcha y dónde está cada agujero. */
public record AgujeroNet(boolean activo, List<Agujero> agujeros) implements CustomPayload {
	public static final CustomPayload.Id<AgujeroNet> TYPE = new CustomPayload.Id<>(Identifier.of("fabisafio", "agujero"));
	public static final PacketCodec<PacketByteBuf, AgujeroNet> CODEC = PacketCodec.of(AgujeroNet::encode, AgujeroNet::decode);
	private static boolean registrado;

	public static void init() {
		if (!registrado) {
			registrado = true;
			PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
		}
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return TYPE;
	}

	static void encode(AgujeroNet m, PacketByteBuf b) {
		b.writeBoolean(m.activo);
		b.writeVarInt(m.agujeros.size());
		for (Agujero a : m.agujeros) {
			b.writeDouble(a.pos().x);
			b.writeDouble(a.pos().y);
			b.writeDouble(a.pos().z);
			b.writeFloat(a.radio());
			b.writeString(a.dimension());
		}
	}

	static AgujeroNet decode(PacketByteBuf b) {
		boolean activo = b.readBoolean();
		int n = Math.min(b.readVarInt(), 64);
		List<Agujero> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			Vec3d p = new Vec3d(b.readDouble(), b.readDouble(), b.readDouble());
			float r = b.readFloat();
			String d = b.readString();
			l.add(new Agujero(p, r, d));
		}
		return new AgujeroNet(activo, l);
	}

	public record Agujero(Vec3d pos, float radio, String dimension) {
	}
}
