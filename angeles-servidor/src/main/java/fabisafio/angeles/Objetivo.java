package fabisafio.angeles;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Un fantasma ve la vida y los efectos del jugador al que apunta (el mismo al que irían su bendición y su habilidad). */
public final class Objetivo {
   private static final Map<UUID, ObjetivoPayload> ULTIMO = new HashMap<>();

   private Objetivo() {
   }

   public static void tick(MinecraftServer server) {
      ULTIMO.keySet().removeIf(u -> server.getPlayerManager().getPlayer(u) == null);

      for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
         Datos.Jugador d = Datos.existente(p.getUuidAsString());
         boolean fantasma = Config.activo && d != null && d.fantasma;
         ObjetivoPayload nuevo = ObjetivoPayload.VACIO;
         if (fantasma) {
            ServerPlayerEntity o = Habilidades.apuntado(p);
            if (o != null) {
               nuevo = crear(o);
            }
         }

         ObjetivoPayload previo = ULTIMO.get(p.getUuid());
         if (previo == null ? nuevo.hay() : !previo.equals(nuevo)) {
            Red.enviar(p, nuevo);
         }

         if (nuevo.hay()) {
            ULTIMO.put(p.getUuid(), nuevo);
         } else {
            ULTIMO.remove(p.getUuid());
         }
      }
   }

   private static float medio(float v) {
      return Math.round(v * 2.0F) / 2.0F;
   }

   private static ObjetivoPayload crear(ServerPlayerEntity o) {
      List<ObjetivoPayload.Efecto> l = new ArrayList<>();

      for (StatusEffectInstance e : o.getStatusEffects()) {
         var clave = e.getEffectType().getKey();
         if (clave.isPresent()) {
            int seg = e.isInfinite() ? -1 : (e.getDuration() + 19) / 20;
            l.add(new ObjetivoPayload.Efecto(clave.get().getValue().toString(), e.getAmplifier(), seg));
         }
      }

      l.sort(Comparator.comparing(ObjetivoPayload.Efecto::id));
      return new ObjetivoPayload(o.getName().getString(), medio(o.getHealth()), medio(o.getMaxHealth()), medio(o.getAbsorptionAmount()), l);
   }
}
