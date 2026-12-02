package fabisafio.angeles.vista;

import net.minecraft.util.Identifier;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;

public record MuertePayload(String nombre, int segEspera) implements CustomPayload {
   public static final CustomPayload.Id<MuertePayload> ID = new CustomPayload.Id(Identifier.of("fabisafio_angeles", "muerte"));
   public static final PacketCodec<RegistryByteBuf, MuertePayload> CODEC = PacketCodec.tuple(
      PacketCodecs.STRING, MuertePayload::nombre, PacketCodecs.VAR_INT, MuertePayload::segEspera, MuertePayload::new
   );

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return ID;
   }
}

