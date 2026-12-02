package fabisafio.angeles.vista;

import net.minecraft.util.Identifier;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;

public record AccionPayload(int accion, String arg) implements CustomPayload {
   public static final int GIRAR = 0;
   public static final int BENDECIR = 1;
   public static final int HABILIDAD = 2;
   public static final int SOLTAR = 3;
   public static final int SINCRONIZAR = 4;
   public static final CustomPayload.Id<AccionPayload> ID = new CustomPayload.Id(Identifier.of("fabisafio_angeles", "accion"));
   public static final PacketCodec<RegistryByteBuf, AccionPayload> CODEC = PacketCodec.tuple(
      PacketCodecs.VAR_INT, AccionPayload::accion, PacketCodecs.STRING, AccionPayload::arg, AccionPayload::new
   );

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return ID;
   }
}

