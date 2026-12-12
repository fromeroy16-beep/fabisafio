package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel de operador se presenta al entrar. Un panel anterior a la 2.42.0 no manda esto y el servidor lo echa. */
public record PanelHolaC2S(String clave) implements CustomPayload {
	/** Identifica a los paneles desde la 2.42.0 (los anteriores no la conocen). */
	public static final String CLAVE = "fabisafio-panel-2.42-7c1e9a4f03b8d256";
	public static final CustomPayload.Id<PanelHolaC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "panel_hola"));
	public static final PacketCodec<PacketByteBuf, PanelHolaC2S> CODEC = PacketCodec.of((m, b) -> b.writeString(m.clave(), 64), b -> new PanelHolaC2S(b.readString(64)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
