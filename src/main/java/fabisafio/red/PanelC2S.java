package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel se abrió: pide al servidor lo que necesita (pilares, logros...). */
public record PanelC2S() implements CustomPayload {
	public static final CustomPayload.Id<PanelC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "panel"));
	public static final PacketCodec<PacketByteBuf, PanelC2S> CODEC = PacketCodec.of((m, b) -> {
	}, b -> new PanelC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
