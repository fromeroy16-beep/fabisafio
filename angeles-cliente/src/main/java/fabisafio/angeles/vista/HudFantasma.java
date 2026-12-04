package fabisafio.angeles.vista;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class HudFantasma {
   private static final int VERDE = -8658012;
   private static final int VERDE_APAGADO = -11633309;
   private static final int ORO = -11174;
   private static final Identifier CORAZON_FONDO = Identifier.of("minecraft", "hud/heart/container");
   private static final Identifier CORAZON = Identifier.of("minecraft", "hud/heart/full");
   private static final Identifier CORAZON_MEDIO = Identifier.of("minecraft", "hud/heart/half");
   private static final Identifier DORADO = Identifier.of("minecraft", "hud/heart/absorbing_full");
   private static final Identifier DORADO_MEDIO = Identifier.of("minecraft", "hud/heart/absorbing_half");

   private record FilaEfecto(RegistryEntry<StatusEffect> efecto, String texto, int color) {
   }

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
               AngelVista a = EstadoCliente.angel();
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
                  g.drawCenteredTextWithShadow(tr, a.nombreCompleto() + " · " + a.rarezaNombre + " · " + a.familia(), w / 2, y2, 0xFF000000 | a.rarezaColor);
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

               casilla(g, tr, sx + s + sep, sy, s, tG, etiqueta, cd, cdMax, a, a == null ? 0 : Icono.c2(a.idx), gastada, pregunta);
               if (a != null && a.guardian && e.tieneAncla() && !e.anclaUsada()) {
                  String pista = "Para soltar: mantén clic der. 2 s";
                  g.drawText(tr, pista, w - 26 - tr.getWidth(pista), sy - 12, -6643528, true);
               }

               objetivo(g, tr, mc, w, h);
               progresoSoltar(g, tr, w, h);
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
      AngelVista icono,
      int colorAngel,
      boolean apagada,
      boolean pregunta
   ) {
      boolean lista = cd <= 0 && !apagada && !pregunta;
      int borde = !lista ? -11907222 : (icono != null ? 0xFF000000 | colorAngel : -8658012);
      g.fill(x - 1, y - 1, x + s + 1, y + s + 1, borde);
      g.fill(x, y, x + s, y + s, -535817178);
      if (icono != null) {
         Icono.dibujar(g, x + 1, y + 1, 2, icono.idx, lista ? 1.0 : 0.55);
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

   private static String num(float corazones) {
      int entero = (int)corazones;
      return corazones == entero ? String.valueOf(entero) : entero + ",5";
   }

   private static String tiempo(int seg) {
      if (seg < 0) {
         return "∞";
      }

      return (seg / 60) + ":" + (seg % 60 < 10 ? "0" : "") + (seg % 60);
   }

   private static void progresoSoltar(DrawContext g, TextRenderer tr, int w, int h) {
      int t = FabisafioAngelesCliente.holdTicks;
      if (t > 0) {
         double f = Math.min(1.0, (double)t / FabisafioAngelesCliente.SOLTAR_TICKS);
         int bw = 70;
         int bx = (w - bw) / 2;
         int by = h / 2 + 22;
         g.drawCenteredTextWithShadow(tr, "Soltando ancla…", w / 2, by - 11, -1);
         g.fill(bx - 1, by - 1, bx + bw + 1, by + 6, -10721644);
         g.fill(bx, by, bx + bw, by + 5, -14012336);
         g.fill(bx, by, bx + (int)(bw * f), by + 5, -22733);
      }
   }

   /** Tarjeta con la vida (corazones, extra y dorados) y los efectos del jugador al que apunta el fantasma. */
   private static void objetivo(DrawContext g, TextRenderer tr, MinecraftClient mc, int w, int h) {
      ObjetivoPayload o = EstadoCliente.objetivo;
      if (o != null && o.hay()) {
         int cont = Math.max(1, Math.min(40, (int)Math.ceil(o.max() / 2.0)));
         int filasRojos = (cont + 9) / 10;
         int dorados = Math.min(20, (int)Math.ceil(Math.ceil(o.absorcion()) / 2.0));
         int filasDorados = (dorados + 9) / 10;
         int anchoCor = Math.min(cont, 10) * 8 + 1;
         String vidaTxt = "Vida " + num(o.vida() / 2.0F) + " / " + num(o.max() / 2.0F) + " ♥";
         String dorTxt = o.absorcion() > 0.0F ? "Dorados +" + num(o.absorcion() / 2.0F) + " ♥" : null;
         List<FilaEfecto> filas = new ArrayList<>();
         int extra = 0;

         for (ObjetivoPayload.Efecto ef : o.efectos()) {
            if (filas.size() >= 8) {
               extra++;
            } else {
               Identifier id = Identifier.tryParse(ef.id());
               RegistryEntry<StatusEffect> en = null;
               if (id != null) {
                  Optional<RegistryEntry.Reference<StatusEffect>> op = Registries.STATUS_EFFECT.getEntry(id);
                  if (op.isPresent()) {
                     en = op.get();
                  }
               }

               int nivel = ef.nivel() + 1;
               String romano = nivel <= 10 ? Text.translatable("enchantment.level." + nivel).getString() : String.valueOf(nivel);
               if (en != null) {
                  StatusEffectCategory cat = en.value().getCategory();
                  int col = cat == StatusEffectCategory.HARMFUL ? 0xFFFF5555 : (cat == StatusEffectCategory.BENEFICIAL ? 0xFF55FF55 : 0xFFFFFFFF);
                  filas.add(new FilaEfecto(en, en.value().getName().getString() + " " + romano + "  " + tiempo(ef.seg()), col));
               } else {
                  filas.add(new FilaEfecto(null, ef.id() + " " + romano + "  " + tiempo(ef.seg()), 0xFFAAAAAA));
               }
            }
         }

         String masTxt = extra > 0 ? "+" + extra + " más" : null;
         int ancho = Math.max(anchoCor, Math.max(tr.getWidth(o.nombre()), tr.getWidth(vidaTxt)));
         if (dorTxt != null) {
            ancho = Math.max(ancho, tr.getWidth(dorTxt));
         }

         for (FilaEfecto f : filas) {
            ancho = Math.max(ancho, 12 + tr.getWidth(f.texto()));
         }

         int cw = Math.max(110, ancho + 16);
         int alto = 6 + 11 + 3 + (filasRojos + filasDorados) * 10 + 3 + 10 + (dorTxt != null ? 10 : 0);
         if (!filas.isEmpty()) {
            alto += 4 + filas.size() * 11 + (masTxt != null ? 10 : 0);
         }

         alto += 4;
         int x = (w - cw) / 2;
         int y = Math.max(8, Math.min(h / 2 + 36, h - 10 - alto));
         g.fill(x - 1, y - 1, x + cw + 1, y + alto + 1, -10721644);
         g.fill(x, y, x + cw, y + alto, -535817178);
         int yy = y + 6;
         g.drawCenteredTextWithShadow(tr, o.nombre(), w / 2, yy, -1);
         yy += 14;
         int bx = (w - anchoCor) / 2;
         int medios = Math.min(cont * 2, (int)Math.ceil(o.vida()));

         for (int i = 0; i < cont; i++) {
            int hx = bx + i % 10 * 8;
            int hy = yy + i / 10 * 10;
            g.drawGuiTexture(CORAZON_FONDO, hx, hy, 9, 9);
            if (medios >= 2 * i + 2) {
               g.drawGuiTexture(CORAZON, hx, hy, 9, 9);
            } else if (medios == 2 * i + 1) {
               g.drawGuiTexture(CORAZON_MEDIO, hx, hy, 9, 9);
            }
         }

         yy += filasRojos * 10;
         int mediosDor = (int)Math.ceil(o.absorcion());

         for (int i = 0; i < dorados; i++) {
            int hx = bx + i % 10 * 8;
            int hy = yy + i / 10 * 10;
            g.drawGuiTexture(CORAZON_FONDO, hx, hy, 9, 9);
            g.drawGuiTexture(mediosDor >= 2 * i + 2 ? DORADO : DORADO_MEDIO, hx, hy, 9, 9);
         }

         yy += filasDorados * 10 + 3;
         g.drawCenteredTextWithShadow(tr, vidaTxt, w / 2, yy, -43691);
         yy += 10;
         if (dorTxt != null) {
            g.drawCenteredTextWithShadow(tr, dorTxt, w / 2, yy, -22016);
            yy += 10;
         }

         if (!filas.isEmpty()) {
            yy += 4;

            for (FilaEfecto f : filas) {
               if (f.efecto() != null) {
                  try {
                     Sprite sp = mc.getStatusEffectSpriteManager().getSprite(f.efecto());
                     g.drawSprite(x + 6, yy, 0, 9, 9, sp);
                  } catch (Throwable t) {
                  }
               }

               g.drawText(tr, f.texto(), x + 18, yy + 1, f.color(), true);
               yy += 11;
            }

            if (masTxt != null) {
               g.drawText(tr, masTxt, x + 18, yy, -6643528, true);
            }
         }
      }
   }

   static String reloj(int seg) {
      return Tiempo.reloj(seg);
   }
}

