package fabisafio.roleplay.red;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/** Una skin que puede elegir el roleplayer: su id (nombre del archivo), el nombre para mostrar, si es de brazo fino y su huella (para saber si cambió). */
public record Entrada(String id, String nombre, boolean fina, int huella) {
	public static final PacketCodec<RegistryByteBuf, Entrada> CODEC = PacketCodec.tuple(
		PacketCodecs.string(64), Entrada::id,
		PacketCodecs.string(64), Entrada::nombre,
		PacketCodecs.BOOL, Entrada::fina,
		PacketCodecs.INTEGER, Entrada::huella,
		Entrada::new);
}
