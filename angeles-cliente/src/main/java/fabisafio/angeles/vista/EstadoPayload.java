package fabisafio.angeles.vista;

import net.minecraft.util.Identifier;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;

public record EstadoPayload(int flags, int segEspera, int cds, String ancla, String bendicion) implements CustomPayload {
   public static final CustomPayload.Id<EstadoPayload> ID = new CustomPayload.Id(Identifier.of("fabisafio_angeles", "estado"));
   public static final PacketCodec<RegistryByteBuf, EstadoPayload> CODEC = PacketCodec.tuple(
      PacketCodecs.VAR_INT,
      EstadoPayload::flags,
      PacketCodecs.VAR_INT,
      EstadoPayload::segEspera,
      PacketCodecs.VAR_INT,
      EstadoPayload::cds,
      PacketCodecs.STRING,
      EstadoPayload::ancla,
      PacketCodecs.STRING,
      EstadoPayload::bendicion,
      EstadoPayload::new
   );

   public static EstadoPayload crear(
      boolean activo,
      boolean fantasma,
      boolean puedeGirar,
      boolean anclaUsada,
      boolean tieneAncla,
      int pctGuardian,
      int angelIdx,
      int segEspera,
      int cdBend,
      int cdHab,
      String ancla,
      String bendicion
   ) {
      int f = (activo ? 1 : 0)
         | (fantasma ? 2 : 0)
         | (puedeGirar ? 4 : 0)
         | (anclaUsada ? 8 : 0)
         | (tieneAncla ? 16 : 0)
         | Math.max(0, Math.min(100, pctGuardian)) << 12
         | Math.max(0, Math.min(31, angelIdx + 1)) << 19;
      int c = Math.max(0, Math.min(4095, cdBend)) | Math.max(0, Math.min(4095, cdHab)) << 12;
      return new EstadoPayload(f, Math.max(0, segEspera), c, ancla == null ? "" : ancla, bendicion == null ? "" : bendicion);
   }

   public boolean activo() {
      return (this.flags & 1) != 0;
   }

   public boolean fantasma() {
      return (this.flags & 2) != 0;
   }

   public boolean puedeGirar() {
      return (this.flags & 4) != 0;
   }

   public boolean anclaUsada() {
      return (this.flags & 8) != 0;
   }

   public boolean tieneAncla() {
      return (this.flags & 16) != 0;
   }

   public int pctGuardian() {
      return this.flags >> 12 & 127;
   }

   public int angelIdx() {
      return (this.flags >> 19 & 31) - 1;
   }

   public int cdBend() {
      return this.cds & 4095;
   }

   public int cdHab() {
      return this.cds >> 12 & 4095;
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return ID;
   }
}

