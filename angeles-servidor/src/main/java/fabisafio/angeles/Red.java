package fabisafio.angeles;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;

public final class Red {
   private Red() {
   }

   public static boolean puede(ServerPlayerEntity p, CustomPayload.Id<?> id) {
      try {
         return ServerPlayNetworking.canSend(p, id);
      } catch (Throwable t) {
         return false;
      }
   }

   public static void enviar(ServerPlayerEntity p, CustomPayload carga) {
      if (puede(p, carga.getId())) {
         try {
            ServerPlayNetworking.send(p, carga);
         } catch (Throwable var3) {
         }
      }
   }

   /** Manda al jugador lo que ve de un ángel (nombre, rareza y textos). */
   public static void info(ServerPlayerEntity p, Tipos.Angel a) {
      if (a != null) {
         enviar(p, InfoPayload.de(a));
      }
   }

   public static void estado(ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      long ahora = System.currentTimeMillis();
      Tipos.Angel a = Tipos.porId(d.angel);
      info(p, a);
      int seg = d.fantasma ? (int)Math.max(0L, (d.vueltaMs - ahora + 999L) / 1000L) : 0;
      int cb = (int)Math.max(0L, (d.cdBendMs - ahora + 999L) / 1000L);
      int ch = (int)Math.max(0L, (d.cdHabMs - ahora + 999L) / 1000L);
      enviar(
         p,
         EstadoPayload.crear(
            Config.activo,
            d.fantasma,
            d.puedeGirar,
            d.anclaUsada,
            d.anclaA != null,
            (int)Math.round(Maquina.probGuardian(d)),
            a == null ? -1 : a.idx,
            seg,
            cb,
            ch,
            d.anclaA != null ? d.anclaNombre : "",
            Habilidades.BENDICION_TXT
         )
      );
   }

   public static void decir(ServerPlayerEntity p, String texto, Formatting color) {
      p.sendMessage(Text.literal(texto).formatted(color), false);
   }

   public static void aviso(ServerPlayerEntity p, String texto, Formatting color) {
      p.sendMessage(Text.literal(texto).formatted(color), true);
   }

   public static void sonido(ServerPlayerEntity p, SoundEvent s, float volumen, float tono) {
      if (s != null) {
         p.playSoundToPlayer(s, SoundCategory.PLAYERS, volumen, tono);
      }
   }

   public static Formatting color(Tipos.Rareza r) {
      return switch (r) {
         case COMUN -> Formatting.GRAY;
         case POCO -> Formatting.GREEN;
         case RARO -> Formatting.AQUA;
         case EPICO -> Formatting.LIGHT_PURPLE;
         case LEYENDA -> Formatting.GOLD;
      };
   }

   public static ServerPlayerEntity jugador(MinecraftServer server, String uuid) {
      try {
         return server.getPlayerManager().getPlayer(UUID.fromString(uuid));
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   public static String reloj(long ms) {
      return Tiempo.reloj((ms + 999L) / 1000L);
   }

   public static void muerteGlobal(MinecraftServer server, ServerPlayerEntity muerto, int segEspera) {
      MuertePayload carga = new MuertePayload(muerto.getName().getString(), segEspera);

      for (ServerPlayerEntity q : server.getPlayerManager().getPlayerList()) {
         enviar(q, carga);
      }
   }

   public static void comando(MinecraftServer server, ServerPlayerEntity p, String cmd) {
      if (cmd != null && !cmd.isBlank()) {
         try {
            String u = p.getUuidAsString();
            server.getCommandManager().executeWithPrefix(server.getCommandSource(), "execute as " + u + " at " + u + " run " + cmd);
         } catch (Throwable t) {
            FabisafioAngeles.LOG.warn("El comando de la configuración falló: {}", cmd, t);
         }
      }
   }
}

