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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/**
 * El fantasma no sale a explorar: acompaña a un jugador vivo y solo se puede alejar unos bloques de él (Config.radioFantasma).
 * Si se aleja más, o el jugador se va lejos o a otra dimensión, el fantasma vuelve a su lado. Con la rueda del ratón (o las
 * teclas 1-9) pasa al jugador siguiente o al anterior. El guardián anclado va siempre con su anclado. Si no queda nadie vivo,
 * el fantasma se queda en el spawn.
 */
public final class Correa {
   private static final Map<UUID, UUID> SIGUE = new HashMap<>();
   private static final Map<UUID, Integer> RANURA = new HashMap<>();

   private Correa() {
   }

   static void tick(MinecraftServer server) {
      int n = server.getTicks();
      for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
         Datos.Jugador d = Datos.existente(p.getUuidAsString());
         if (d == null || !d.fantasma || !Config.correa) {
            if (!SIGUE.isEmpty() || !RANURA.isEmpty()) {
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

         if (n % 10 == 0) {
            sujetar(server, p, d);
         }
      }
   }

   /** Al morir: empieza acompañando al jugador vivo más cercano. */
   static void empezar(MinecraftServer server, ServerPlayerEntity p) {
      RANURA.put(p.getUuid(), p.getInventory().selectedSlot);
      if (!Config.correa) {
         return;
      }
      ServerPlayerEntity t = masCercano(server, p);
      if (t != null) {
         SIGUE.put(p.getUuid(), t.getUuid());
      } else {
         SIGUE.remove(p.getUuid());
      }
   }

   static void olvidar(ServerPlayerEntity p) {
      SIGUE.remove(p.getUuid());
      RANURA.remove(p.getUuid());
   }

   /** El nombre del jugador al que acompaña (para los textos), o "" si no acompaña a nadie. */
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

   private static ServerPlayerEntity masCercano(MinecraftServer server, ServerPlayerEntity p) {
      ServerPlayerEntity mejor = null;
      double dist = Double.MAX_VALUE;
      for (ServerPlayerEntity q : vivos(server, p)) {
         double dq = q.getWorld() == p.getWorld() ? q.squaredDistanceTo(p) : Double.MAX_VALUE / 2;
         if (mejor == null || dq < dist) {
            mejor = q;
            dist = dq;
         }
      }
      return mejor;
   }

   /** A quién va pegado: su anclado si es guardián anclado; si no, el que eligió (o el más cercano si ese ya no está). */
   private static ServerPlayerEntity objetivo(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      if (d.anclaA != null) {
         ServerPlayerEntity a = Red.jugador(server, d.anclaA);
         if (vivo(a)) {
            SIGUE.put(p.getUuid(), a.getUuid());
            return a;
         }
      }
      UUID u = SIGUE.get(p.getUuid());
      ServerPlayerEntity t = u == null ? null : server.getPlayerManager().getPlayer(u);
      if (vivo(t)) {
         return t;
      }
      t = masCercano(server, p);
      if (t != null) {
         SIGUE.put(p.getUuid(), t.getUuid());
         Red.aviso(p, "Ahora acompañas a " + t.getName().getString(), Formatting.GRAY);
      } else {
         SIGUE.remove(p.getUuid());
      }
      return t;
   }

   private static void sujetar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      double r = Config.radioFantasma;
      ServerPlayerEntity t = objetivo(server, p, d);
      if (t == null) {
         // nadie vivo: se queda en el spawn
         ServerWorld ow = server.getOverworld();
         BlockPos s = ow.getSpawnPos();
         double dx = p.getX() - (s.getX() + 0.5);
         double dz = p.getZ() - (s.getZ() + 0.5);
         if (p.getWorld() != ow || dx * dx + dz * dz > r * r) {
            Mover.alSpawn(server, p);
         }
         return;
      }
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
      SIGUE.put(p.getUuid(), t.getUuid());
      llevar(server, p, t);
      Red.aviso(p, "Acompañas a " + t.getName().getString() + " (" + (j + 1) + "/" + l.size() + ")", Formatting.AQUA);
   }
}
