package fabisafio.angeles.vista;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Vida y efectos del jugador al que apunta un fantasma. Solo se envía a fantasmas y solo mientras apuntan a alguien. */
public record ObjetivoPayload(String nombre, float vida, float max, float absorcion, List<ObjetivoPayload.Efecto> efectos) implements CustomPayload {
	public record Efecto(String id, int nivel, int seg) {
	}

	public static final CustomPayload.Id<ObjetivoPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_angeles", "objetivo"));
	public static final ObjetivoPayload VACIO = new ObjetivoPayload("", 0.0F, 0.0F, 0.0F, List.of());
	public static final PacketCodec<RegistryByteBuf, ObjetivoPayload> CODEC = PacketCodec.of(
		(v, b) -> {
			b.writeString(v.nombre);
			b.writeFloat(v.vida);
			b.writeFloat(v.max);
			b.writeFloat(v.absorcion);
			b.writeVarInt(v.efectos.size());
			for (Efecto e : v.efectos) {
				b.writeString(e.id());
				b.writeVarInt(e.nivel());
				b.writeInt(e.seg());
			}
		},
		b -> {
			String nombre = b.readString();
			float vida = b.readFloat();
			float max = b.readFloat();
			float abs = b.readFloat();
			int n = Math.min(64, b.readVarInt());
			List<Efecto> l = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				l.add(new Efecto(b.readString(), b.readVarInt(), b.readInt()));
			}
			return new ObjetivoPayload(nombre, vida, max, abs, l);
		});

	public boolean hay() {
		return !this.nombre.isEmpty();
	}

	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
