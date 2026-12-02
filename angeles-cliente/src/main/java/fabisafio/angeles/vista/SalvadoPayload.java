package fabisafio.angeles.vista;

import net.minecraft.util.Identifier;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;

public record SalvadoPayload(int angelIdx, int protegidoTicks) implements CustomPayload {
   public static final CustomPayload.Id<SalvadoPayload> ID = new CustomPayload.Id(Identifier.of("fabisafio_angeles", "salvado"));
   public static final PacketCodec<RegistryByteBuf, SalvadoPayload> CODEC = PacketCodec.tuple(
      PacketCodecs.VAR_INT, SalvadoPayload::angelIdx, PacketCodecs.VAR_INT, SalvadoPayload::protegidoTicks, SalvadoPayload::new
   );

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return ID;
   }
}

