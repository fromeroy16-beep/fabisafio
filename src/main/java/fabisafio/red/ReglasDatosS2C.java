package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Las reglas completas (y los comandos que existen) para el panel del jefe. */
public record ReglasDatosS2C(String json) implements CustomPayload {
	public static final int MAXIMO = 200_000;
	public static final CustomPayload.Id<ReglasDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "reglas_datos"));
	public static final PacketCodec<PacketByteBuf, ReglasDatosS2C> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new ReglasDatosS2C(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
