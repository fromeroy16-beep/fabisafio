package fabisafio.angeles;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * El fantasma no sale a explorar.
 * - Si al morir hay un jugador vivo a menos de Config.cercaniaFantasma bloques, lo acompaña y solo se aleja Config.radioFantasma
 *   bloques de él; si se aleja más (o el jugador se va lejos o a otra dimensión), el fantasma vuelve a su lado.
 * - Si no hay nadie cerca, se queda donde murió: puede moverse solo en un cuadrado de Config.zonaFantasma bloques (y lo mismo de
 *   alto). Si el jugador al que acompañaba muere o se va, le pasa lo mismo donde esté.
 * - Con la rueda del ratón (o 1-9) pasa al jugador vivo siguiente o al anterior, esté donde esté.
 * - El guardián anclado va siempre con su anclado.
 */
public final class Correa {
   private static final Map<UUID, UUID> SIGUE = new HashMap<>();
   private static final Map<UUID, Integer> RANURA = new HashMap<>();
   /** Fantasmas que esperan solos: el centro de su cuadrado y el último sitio válido dentro de él. */
   private static final Map<UUID, Zona> ZONA = new HashMap<>();

   private static final class Zona {
      final Identifier dim;
      final double cx, cy, cz;
      double ux, uy, uz;

      Zona(ServerPlayerEntity p) {
         this.dim = Mover.dimension(p);
         this.cx = p.getX();
         this.cy = p.getY();
         this.cz = p.getZ();
         this.ux = cx;
         this.uy = cy;
         this.uz = cz;
      }

      boolean dentro(ServerPlayerEntity p) {
         double m = Config.zonaFantasma / 2.0;
         return Mover.dimension(p).equals(dim) && Math.abs(p.getX() - cx) <= m && Math.abs(p.getZ() - cz) <= m && Math.abs(p.getY() - cy) <= m;
      }
   }

   private Correa() {
   }

   static void tick(MinecraftServer server) {
      int n = server.getTicks();
      for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
         Datos.Jugador d = Datos.existente(p.getUuidAsString());
         if (d == null || !d.fantasma || !Config.correa) {
            if (!SIGUE.isEmpty() || !RANURA.isEmpty() || !ZONA.isEmpty()) {
               olvidar(p);
            }
            continue;
         }

         // la rueda del ratón (o 1-9) mueve la ranura de la barra: eso cambia de jugador
         int s = p.getInventory().selectedSlot;
         Integer antes = RANURA.put(p.getUuid(), s);
         if (antes != null && antes != s) {
            cambiar(server, p, d, Math.floorMod(s - antes, 9) <= 4 ? 1 : -1);
            continue;
         }

         Zona z = ZONA.get(p.getUuid());
         if (z != null && d.anclaA == null) {
            // solo en su cuadrado: se revisa cada tick para que no alcance a asomarse fuera
            if (z.dentro(p)) {
               z.ux = p.getX();
               z.uy = p.getY();
               z.uz = p.getZ();
            } else {
               Mover.a(server, p, z.dim, z.ux, z.uy, z.uz, p.getYaw(), p.getPitch());
               p.fallDistance = 0.0F;
            }
            continue;
         }

         if (n % 10 == 0) {
            sujetar(server, p, d);
         }
      }
   }

   /** Al morir: acompaña al jugador vivo más cercano si está a menos de cercaniaFantasma bloques; si no, espera donde murió. */
   static void empezar(MinecraftServer server, ServerPlayerEntity p) {
      RANURA.put(p.getUuid(), p.getInventory().selectedSlot);
      ZONA.remove(p.getUuid());
      SIGUE.remove(p.getUuid());
      if (!Config.correa) {
         return;
      }
      ServerPlayerEntity t = cercano(server, p);
      if (t != null) {
         SIGUE.put(p.getUuid(), t.getUuid());
      } else {
         ZONA.put(p.getUuid(), new Zona(p));
      }
   }

   static void olvidar(ServerPlayerEntity p) {
      SIGUE.remove(p.getUuid());
      RANURA.remove(p.getUuid());
      ZONA.remove(p.getUuid());
   }

   /** El nombre del jugador al que acompaña (para los textos), o "" si espera solo. */
   static String nombreSeguido(MinecraftServer server, ServerPlayerEntity p) {
      UUID u = SIGUE.get(p.getUuid());
      ServerPlayerEntity t = u == null ? null : server.getPlayerManager().getPlayer(u);
      return t == null ? "" : t.getName().getString();
   }

   private static boolean vivo(ServerPlayerEntity q) {
      if (q == null || q.isRemoved() || !q.isAlive() || q.isSpectator()) {
         return false;
      }
      Datos.Jugador dq = Datos.existente(q.getUuidAsString());
      return (dq == null || !dq.fantasma) && !ModoFantasma.esFantasma(q);
   }

   private static List<ServerPlayerEntity> vivos(MinecraftServer server, ServerPlayerEntity p) {
      List<ServerPlayerEntity> l = new ArrayList<>();
      for (ServerPlayerEntity q : server.getPlayerManager().getPlayerList()) {
         if (q != p && vivo(q)) {
            l.add(q);
         }
      }
      l.sort(Comparator.comparing(q -> q.getName().getString().toLowerCase(Locale.ROOT)));
      return l;
   }

   /** El jugador vivo más cercano en su misma dimensión y a menos de cercaniaFantasma bloques, o null. */
   private static ServerPlayerEntity cercano(MinecraftServer server, ServerPlayerEntity p) {
      double max = (double) Config.cercaniaFantasma * Config.cercaniaFantasma;
      ServerPlayerEntity mejor = null;
      double dist = Double.MAX_VALUE;
      for (ServerPlayerEntity q : vivos(server, p)) {
         if (q.getWorld() != p.getWorld()) {
            continue;
         }
         double dq = q.squaredDistanceTo(p);
         if (dq <= max && dq < dist) {
            mejor = q;
            dist = dq;
         }
      }
      return mejor;
   }

   private static void quedarseSolo(ServerPlayerEntity p, String motivo) {
      SIGUE.remove(p.getUuid());
      ZONA.put(p.getUuid(), new Zona(p));
      Red.aviso(p, motivo + ": esperas aquí. Rueda del ratón (o 1-9) para ir con un jugador", Formatting.GRAY);
   }

   private static void sujetar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      // el guardián anclado va con su anclado
      if (d.anclaA != null) {
         ServerPlayerEntity a = Red.jugador(server, d.anclaA);
         if (vivo(a)) {
            SIGUE.put(p.getUuid(), a.getUuid());
            ZONA.remove(p.getUuid());
            acercar(server, p, a);
            return;
         }
      }
      UUID u = SIGUE.get(p.getUuid());
      ServerPlayerEntity t = u == null ? null : server.getPlayerManager().getPlayer(u);
      if (vivo(t)) {
         acercar(server, p, t);
         return;
      }
      // el que acompañaba murió o se fue: otro cercano, o se queda solo donde está
      t = cercano(server, p);
      if (t != null) {
         SIGUE.put(p.getUuid(), t.getUuid());
         Red.aviso(p, "Ahora acompañas a " + t.getName().getString(), Formatting.GRAY);
      } else {
         quedarseSolo(p, u == null ? "No hay nadie cerca" : "Ya no hay nadie a quien acompañar cerca");
      }
   }

   private static void acercar(MinecraftServer server, ServerPlayerEntity p, ServerPlayerEntity t) {
      double r = Config.radioFantasma;
      if (p.getWorld() != t.getWorld() || p.squaredDistanceTo(t) > r * r) {
         llevar(server, p, t);
      }
   }

   /** Lo pone donde está el jugador que acompaña (ahí siempre hay sitio libre). */
   private static void llevar(MinecraftServer server, ServerPlayerEntity p, ServerPlayerEntity t) {
      Mover.a(server, p, Mover.dimension(t), t.getX(), t.getY(), t.getZ(), p.getYaw(), p.getPitch());
      p.fallDistance = 0.0F;
   }

   private static void cambiar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d, int paso) {
      if (d.anclaA != null) {
         ServerPlayerEntity a = Red.jugador(server, d.anclaA);
         if (vivo(a)) {
            Red.aviso(p, "Estás anclado a " + a.getName().getString() + ": suelta el ancla para cambiar de jugador", Formatting.YELLOW);
            return;
         }
      }
      List<ServerPlayerEntity> l = vivos(server, p);
      if (l.isEmpty()) {
         Red.aviso(p, "No hay nadie vivo a quien acompañar", Formatting.GRAY);
         return;
      }
      UUID u = SIGUE.get(p.getUuid());
      int i = -1;
      for (int k = 0; k < l.size(); k++) {
         if (l.get(k).getUuid().equals(u)) {
            i = k;
            break;
         }
      }
      int j = i < 0 ? (paso > 0 ? 0 : l.size() - 1) : Math.floorMod(i + paso, l.size());
      ServerPlayerEntity t = l.get(j);
      ZONA.remove(p.getUuid());
      SIGUE.put(p.getUuid(), t.getUuid());
      llevar(server, p, t);
      Red.aviso(p, "Acompañas a " + t.getName().getString() + " (" + (j + 1) + "/" + l.size() + ")", Formatting.AQUA);
   }
}
