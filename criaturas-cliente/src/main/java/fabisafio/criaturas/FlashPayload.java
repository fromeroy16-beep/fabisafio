package fabisafio.criaturas;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Mismo aviso que el del servidor: cuántos ticks dura el fogonazo en pantalla. */
public record FlashPayload(int ticks) implements CustomPayload {
	public static final CustomPayload.Id<FlashPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_criaturas", "flash"));
	public static final PacketCodec<RegistryByteBuf, FlashPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, FlashPayload::ticks, FlashPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
