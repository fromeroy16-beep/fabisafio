package fabisafio.cliente.supernova;

import fabisafio.supernova.SupernovaState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

public final class SupernovaAviso {
   private static final long DURACION_MS = 4000L;
   private static final long ENTRA_MS = 280L;
   private static final long SALE_MS = 260L;
   private static final double ALCANCE = 3000.0;
   private static final Map<Integer, Long> INICIO = new HashMap<>();

   private SupernovaAviso() {
   }

   private static float easeOutBack(float t) {
      t = MathHelper.clamp(t, 0.0F, 1.0F);
      float c1 = 2.2F;
      float c3 = c1 + 1.0F;
      float u = t - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   public static void dibujar(DrawContext g, int ancho, int alto) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null && mc.player != null) {
         float now = (float)mc.world.getTime();
         long ms = Util.getMeasuringTimeMs();
         String texto = null;
         long desde = 0L;

         for (SupernovaState s : SupernovaGhosts.active(now)) {
            if (!s.isDetonating() || s.countTicks(now) > 120.0F) {
               INICIO.remove(s.id);
            } else if (!(mc.player.getPos().squaredDistanceTo(s.position()) > 9000000.0)) {
               Long ini = INICIO.get(s.id);
               if (ini == null) {
                  ini = ms - (long)(s.countTicks(now) * 50.0F);
                  INICIO.put(s.id, ini);
               }

               if (ms - ini <= 4000L && (texto == null || ini < desde)) {
                  desde = ini;
                  texto = "La estrella colapsará en " + SupernovaState.countdown() / 20 + " segundos. ¡Aléjate todo lo que puedas!";
               }
            }
         }

         if (texto != null) {
            long t = ms - desde;
            float alfa = 1.0F;
            float escala;
            if (t < 280L) {
               escala = easeOutBack((float)t / 280.0F);
            } else if (t > 3740L) {
               float u = (float)(4000L - t) / 260.0F;
               escala = easeOutBack(u);
               alfa = MathHelper.clamp(u * 3.0F, 0.0F, 1.0F);
            } else {
               escala = 1.0F;
            }

            if (!(escala <= 0.01F)) {
               TextRenderer f = mc.textRenderer;
               int cx = ancho / 2;
               int cy = alto - 62;
               int a = Math.max(4, (int)(alfa * 255.0F));
               g.getMatrices().push();
               g.getMatrices().translate(cx, cy, 0.0F);
               g.getMatrices().scale(escala, escala, 1.0F);
               g.drawText(f, texto, -f.getWidth(texto) / 2, -9 / 2, a << 24 | 16777215, true);
               g.getMatrices().pop();
            }
         }
      } else {
         INICIO.clear();
      }
   }
}

