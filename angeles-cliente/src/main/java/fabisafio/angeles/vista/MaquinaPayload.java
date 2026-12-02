package fabisafio.angeles.vista;

import net.minecraft.util.Identifier;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;

public record MaquinaPayload(int angelIdx, int pctGuardian, int sinGuardian) implements CustomPayload {
   public static final CustomPayload.Id<MaquinaPayload> ID = new CustomPayload.Id(Identifier.of("fabisafio_angeles", "maquina"));
   public static final PacketCodec<RegistryByteBuf, MaquinaPayload> CODEC = PacketCodec.tuple(
      PacketCodecs.VAR_INT,
      MaquinaPayload::angelIdx,
      PacketCodecs.VAR_INT,
      MaquinaPayload::pctGuardian,
      PacketCodecs.VAR_INT,
      MaquinaPayload::sinGuardian,
      MaquinaPayload::new
   );

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return ID;
   }
}

