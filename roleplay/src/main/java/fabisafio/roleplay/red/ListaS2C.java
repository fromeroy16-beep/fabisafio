package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Servidor -> roleplayer: las skins que puede elegir y cuál tiene puesta ("" = la suya de siempre). Si abrir es verdadero, se abre el panel. */
public record ListaS2C(boolean abrir, String elegida, List<Entrada> skins) implements CustomPayload {
	public static final CustomPayload.Id<ListaS2C> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "lista"));
	public static final PacketCodec<RegistryByteBuf, ListaS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOL, ListaS2C::abrir,
		PacketCodecs.string(64), ListaS2C::elegida,
		Entrada.CODEC.collect(PacketCodecs.toList()), ListaS2C::skins,
		ListaS2C::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
