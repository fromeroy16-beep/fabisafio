package fabisafio.creepers.metal;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Avisa al jugador de que su armadura está apagada: ticks que faltan (0 = ya no). */
public record ArmaduraPayload(int ticks) implements CustomPayload {
	public static final CustomPayload.Id<ArmaduraPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_creepers", "armadura_apagada"));
	public static final PacketCodec<RegistryByteBuf, ArmaduraPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, ArmaduraPayload::ticks,
		ArmaduraPayload::new
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
