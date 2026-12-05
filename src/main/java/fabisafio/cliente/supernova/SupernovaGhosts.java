package fabisafio.cliente.supernova;

import fabisafio.supernova.SupernovaNet;
import fabisafio.supernova.SupernovaState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;

public class SupernovaGhosts {
   private static final Map<Integer, SupernovaState> MAP = new ConcurrentHashMap<>();

   public static void apply(SupernovaNet.SyncMessage m) {
      if (m.remove) {
         MAP.remove(m.id);
      } else {
         MAP.put(m.id, m.toState());
      }
   }

   public static SupernovaState get(int id) {
      return MAP.get(id);
   }

   public static List<SupernovaState> active(float now) {
      List<SupernovaState> out = new ArrayList<>();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         return out;
      }

      String dim = mc.world.getRegistryKey().getValue().toString();

      for (SupernovaState s : MAP.values()) {
         if (s.expired(now)) {
            MAP.remove(s.id);
         } else if (s.dim.equals(dim)) {
            out.add(s);
         }
      }

      return out;
   }

   public static void limpiar() {
      MAP.clear();
   }
}

