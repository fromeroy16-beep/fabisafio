package fabisafio.angeles.cliente;

import fabisafio.angeles.EstadoPayload;
import fabisafio.angeles.Tiempo;
import fabisafio.angeles.Tipos;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class HudFantasma {
   private static final int VERDE = -8658012;
   private static final int VERDE_APAGADO = -11633309;
   private static final int ORO = -11174;

   private HudFantasma() {
   }

   public static void init() {
      HudRenderCallback.EVENT.register(HudFantasma::dibujar);
   }

   private static void dibujar(DrawContext g, RenderTickCounter delta) {
      if (EstadoCliente.activo()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null) {
            TextRenderer tr = mc.textRenderer;
            EstadoPayload e = EstadoCliente.ultimo;
            int w = g.getScaledWindowWidth();
            int h = g.getScaledWindowHeight();
            if (e.fantasma()) {
               int resto = EstadoCliente.espera();
               int total = Math.max(EstadoCliente.esperaTotal, resto);
               int bw = 214;
               int bx = (w - bw) / 2;
               int by = 8;
               g.fill(bx - 1, by - 1, bx + bw + 1, by + 31, -10721644);
               g.fill(bx, by, bx + bw, by + 30, -938470362);
               g.drawCenteredTextWithShadow(tr, "FANTASMA · vuelves en " + reloj(resto), w / 2, by + 5, -2234625);
               double f = total <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, 1.0 - (double)resto / total));
               int barX = bx + 8;
               int barW = bw - 16;
               int barY = by + 19;
               g.fill(barX, barY, barX + barW, barY + 5, -14012336);
               g.fill(barX, barY, barX + (int)(barW * f), barY + 5, 0xFF000000 | Icono.mezcla(8369663, 16766042, f));
               Tipos.Angel a = EstadoCliente.angel();
               int y2 = by + 36;
               if (e.puedeGirar()) {
                  double pulso = 0.65 + 0.35 * Math.sin(System.currentTimeMillis() / 220.0);
                  int al = (int)Math.round(pulso * 255.0);
                  g.drawCenteredTextWithShadow(
                     tr,
                     "Pulsa [" + FabisafioAngelesCliente.nombreTecla(FabisafioAngelesCliente.teclaMaquina) + "] y gira la máquina de ángel",
                     w / 2,
                     y2,
                     al << 24 | 16766042
                  );
                  g.drawCenteredTextWithShadow(tr, "Probabilidad de Guardián: " + e.pctGuardian() + " %", w / 2, y2 + 11, -4669220);
               } else if (a != null) {
                  g.drawCenteredTextWithShadow(tr, a.nombreCompleto() + " · " + a.rareza.nombre + " · " + a.familia(), w / 2, y2, 0xFF000000 | a.rareza.color);
               }

               int s = 34;
               int sep = 34;
               int sx = w - (2 * s + sep) - 26;
               int sy = h - 58;
               String tR = "Izq";
               String tG = "Der";
               casilla(g, tr, sx, sy, s, tR, "Bendición", EstadoCliente.cdBend(), EstadoCliente.cdBendMax, null, 0, false, false);
               int cd = 0;
               int cdMax = 0;
               boolean gastada = false;
               boolean pregunta = false;
               String etiqueta;
               if (a == null) {
                  etiqueta = e.puedeGirar() ? "Gira [" + FabisafioAngelesCliente.nombreTecla(FabisafioAngelesCliente.teclaMaquina) + "]" : "Sin ángel";
                  pregunta = true;
               } else if (a.guardian) {
                  if (e.anclaUsada()) {
                     etiqueta = "Gastada";
                     gastada = true;
                  } else if (e.tieneAncla()) {
                     etiqueta = e.ancla();
                  } else {
                     etiqueta = "Ancla";
                  }
               } else {
                  etiqueta = a.habilidad;
                  cd = EstadoCliente.cdHab();
                  cdMax = EstadoCliente.cdHabMax;
               }

               casilla(g, tr, sx + s + sep, sy, s, tG, etiqueta, cd, cdMax, a, a == null ? 0 : a.c2, gastada, pregunta);
            }
         }
      }
   }

   private static void casilla(
      DrawContext g,
      TextRenderer tr,
      int x,
      int y,
      int s,
      String tecla,
      String etiqueta,
      int cd,
      int cdMax,
      Tipos.Angel icono,
      int colorAngel,
      boolean apagada,
      boolean pregunta
   ) {
      boolean lista = cd <= 0 && !apagada && !pregunta;
      int borde = !lista ? -11907222 : (icono != null ? 0xFF000000 | colorAngel : -8658012);
      g.fill(x - 1, y - 1, x + s + 1, y + s + 1, borde);
      g.fill(x, y, x + s, y + s, -535817178);
      if (icono != null) {
         Icono.dibujar(g, x + 1, y + 1, 2, icono, lista ? 1.0 : 0.55);
      } else if (pregunta) {
         g.drawCenteredTextWithShadow(tr, "?", x + s / 2, y + s / 2 - 4, -6643528);
      } else {
         int cx = x + s / 2;
         int cy = y + s / 2;
         int col = lista ? -8658012 : -11633309;
         g.fill(cx - 2, cy - 9, cx + 2, cy + 9, col);
         g.fill(cx - 9, cy - 2, cx + 9, cy + 2, col);
      }

      if (cd > 0 && cdMax > 0) {
         int hh = (int)Math.round(s * Math.min(1.0, (double)cd / cdMax));
         g.fill(x, y, x + s, y + hh, -1476395008);
      } else if (apagada) {
         g.fill(x, y, x + s, y + s, -1476395008);
      }

      if (cd > 0) {
         g.drawCenteredTextWithShadow(tr, String.valueOf(cd), x + s / 2, y + s / 2 - 4, -1);
      }

      g.drawText(tr, tecla, x + 2, y + 2, lista ? -11174 : -4670256, true);
      String et = etiqueta.length() > 12 ? etiqueta.substring(0, 11) + "…" : etiqueta;
      g.drawCenteredTextWithShadow(tr, et, x + s / 2, y + s + 4, lista ? -1 : -6643528);
   }

   static String reloj(int seg) {
      return Tiempo.reloj(seg);
   }
}

