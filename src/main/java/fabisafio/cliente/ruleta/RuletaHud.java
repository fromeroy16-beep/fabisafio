package fabisafio.cliente.ruleta;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.util.math.RotationAxis;
import fabisafio.Fabisafio;
import fabisafio.Color;
import fabisafio.red.RuletaS2C;
import fabisafio.cliente.Opciones;
import org.joml.Matrix4f;

public final class RuletaHud {
   private static final SoundEvent SONIDO = SoundEvent.of(Identifier.of("fabisafio", "ruleta"));
   private static final String[] COLORES = new String[]{"rojo", "rosa", "morado", "azul", "cian", "verde", "amarillo", "naranja"};
   private static final float CX0 = -86.0F;
   private static final float CY0 = -216.0F;
   private static final float CX1 = 86.0F;
   private static final float CY1 = 6.0F;
   private static final float PUNTERO_Y = -228.0F;
   private static final float Z = 2000.0F;
   private static final float RESPLANDOR_DESTELLOS = 0.3F;
   private static final float RESPLANDOR_HALO = 0.8F;
   private static final float BORDE_BLANCO = 244.0F;
   private static final float BORDE_RESPLANDOR = 245.0F;
   private static final float GEMA_ESCALA = 1.0F;
   private static final boolean DIBUJAR_SEPARADORES = false;
   private static final float GEMA_Y = -8.125F;
   private static Tirada actual;
   private static SoundInstance sonido;
   private static final String[] N_CASILLA = nombres("casilla_");
   private static final String[] N_DESTELLOS = nombres("destellos_");
   private static final String[] N_RESPLANDOR = nombres("resplandor_");
   private static final int MAX_COPIAS = 10;
   private static final Map<Color, Identifier> ICONOS = new EnumMap<>(Color.class);

   private RuletaHud() {
   }

   public static void shader(ShaderProgram s) {
      Pintor.shader(s);
   }

   public static void empezar(RuletaS2C p) {
      if (Opciones.ruletaHd) {
         parar();
         actual = new Tirada(p);
         // con el Momento Peñis la ruleta suena dentro de la pista de la secuencia (sin cortes)
         if (p.secuencia() == 0) {
            sonido = PositionedSoundInstance.master(SONIDO, 1.0F, 1.0F);
            MinecraftClient.getInstance().getSoundManager().play(sonido);
         }
         Fabisafio.LOG.info("[ruleta] empieza la tirada ({})", actual.resultado.id);
      }
   }

   public static void parar() {
      actual = null;
      if (sonido != null) {
         MinecraftClient.getInstance().getSoundManager().stop(sonido);
         sonido = null;
      }
   }

   public static boolean girando() {
      if (actual != null && actual.terminada()) {
         actual = null;
      }

      return actual != null;
   }

   public static void precargar() {
      for (String c : COLORES) {
         Pintor.textura("casilla_" + c);
         Pintor.textura("destellos_" + c);
         Pintor.textura("resplandor_" + c);
      }

      for (String n : new String[]{
         "aro",
         "bombilla",
         "halo",
         "brillo",
         "disco",
         "centro",
         "centro_brillo",
         "puntero",
         "puntero_blanco",
         "gema",
         "gema_brillo",
         "gema_luz",
         "gema_vetas_0",
         "gema_vetas_1",
         "gema_vetas_2",
         "gema_franja_0",
         "gema_franja_1",
         "gema_franja_2",
         "resplandor",
         "linea",
         "separador"
      }) {
         Pintor.textura(n);
      }
   }

   private static String[] nombres(String prefijo) {
      String[] n = new String[COLORES.length];

      for (int k = 0; k < n.length; k++) {
         n[k] = prefijo + COLORES[k];
      }

      return n;
   }

   public static void dibujar(DrawContext ctx) {
      if (girando()) {
         dibujar(ctx, actual);
      }
   }

   static void dibujar(DrawContext ctx, Tirada tr) {
      int sw = ctx.getScaledWindowWidth();
      int sh = ctx.getScaledWindowHeight();
      float px;
      float cx;
      float cy;
      if (tr.mini) {
         px = sh * 0.55F * 0.34F / 512.0F;
         cx = sh * 0.06F + 256.0F * px;
         cy = sh * 0.06F + 295.0F * px;
      } else {
         px = Math.min(sh * 0.55F, sw * 0.45F) / 512.0F;
         cx = sw / 2.0F;
         cy = sh * 0.5F;
      }

      ctx.draw();
      Pintor.empezar();

      try {
         dibujarRuleta(ctx.getMatrices(), tr, tr.tiempo(), cx, cy, px);
      } finally {
         Pintor.terminar();
      }
   }

   private static void dibujarRuleta(MatrixStack pose, Tirada tr, float t, float cx, float cy, float px) {
      float alfa = tr.alfa(t);
      float s = tr.escala(t);
      if (!(alfa <= 0.003F) && !(s <= 0.001F)) {
         float angulo = tr.angulo(t);
         float blur = tr.desenfoque(t);
         int res = tr.resultado.ordinal();
         float blanco = tr.blanco(t);
         pose.push();
         pose.translate(cx, cy, 2000.0F);
         pose.scale(px * s, px * s, 1.0F);
         float base = tr.baseBlanca(t);
         if (base > 0.003F) {
            Pintor.rect(pose.peek().getPositionMatrix(), "disco_suave", -244.0F, -244.0F, 244.0F, 244.0F, Mates.argb(alfa * base, 16777215));
         }

         int copias = blur < 1.0F ? 1 : Math.min(10, 3 + (int)(blur / 2.0F));

         for (int k = 0; k < copias; k++) {
            float atras = copias == 1 ? 0.0F : blur * k / (copias - 1);
            float a = alfa / (k + 1);

            for (int i = 0; i < 8; i++) {
               float placa = tr.placa(i, t);
               if (placa > 0.003F) {
                  pose.push();
                  pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo - atras + i * 45.0F));
                  Pintor.rectTono(
                     pose.peek().getPositionMatrix(), N_CASILLA[i], -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(a * placa, 16777215), 0.0F, 0.45F, 0.0F
                  );
                  pose.pop();
               }

               float color = tr.colorCasilla(i, t);
               if (!(color <= 0.003F)) {
                  pose.push();
                  pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo - atras + i * 45.0F));
                  Matrix4f m = pose.peek().getPositionMatrix();
                  Pintor.rect(m, N_CASILLA[i], -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(a * color, 16777215));
                  float f = tr.relleno(i, t);
                  float[] tono = tr.tono(i, t);
                  if (f > 0.003F && tono != null) {
                     Pintor.rectTono(m, N_CASILLA[i], -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(a * f, 16777215), tono[0], tono[1], tono[2]);
                  }

                  float respira = respiro(t, i);
                  Pintor.rect(m, N_DESTELLOS[i], -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(a * color * respira, 16777215));
                  Pintor.rectSuma(m, N_RESPLANDOR[i], -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(a * color * respira * 0.3F, 16777215));
                  pose.pop();
               }
            }

            float aro = tr.aro(t);
            if (aro > 0.003F) {
               pose.push();
               pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo - atras));
               Pintor.rect(pose.peek().getPositionMatrix(), "aro", -256.0F, -256.0F, 256.0F, 256.0F, Mates.argb(a * aro, 16777215));
               pose.pop();
            }
         }

         float focos = 0.8F * alfa * tr.aro(t) * (1.0F - Mates.entre(blur, 2.0F, 9.0F));
         if (focos > 0.003F) {
            for (int k = 0; k < 16; k++) {
               pose.push();
               pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo + k * 22.5F));
               Pintor.rect(pose.peek().getPositionMatrix(), "bombilla", -256.0F, -256.0F, 256.0F, 256.0F, Mates.argb(focos, 16777215));
               pose.pop();
            }
         }

         float separa = alfa * Math.min(tr.colorCasilla(0, t), tr.colorCasilla(4, t)) * (1.0F - Mates.entre(blur, 2.0F, 9.0F));
         float sombra = alfa * Math.min(tr.colorCasilla(0, t), tr.colorCasilla(4, t));
         if (sombra > 0.003F) {
            Pintor.rect(pose.peek().getPositionMatrix(), "brillo", -256.0F, -256.0F, 256.0F, 256.0F, Mates.argb(sombra, 16777215));
         }

         float halo = alfa * tr.aro(t) * 0.8F;
         if (halo > 0.003F) {
            Pintor.rectSuma(pose.peek().getPositionMatrix(), "halo", -256.0F, -256.0F, 256.0F, 256.0F, Mates.argb(halo, 16777215));
         }

         if (blanco > 0.003F) {
            Pintor.rect(pose.peek().getPositionMatrix(), "disco_suave", -244.0F, -244.0F, 244.0F, 244.0F, Mates.argb(alfa * blanco, 16777215));
         }

         for (int k = 0; k < 8; k++) {
            float l = tr.linea(k, t);
            if (l > 0.003F) {
               pose.push();
               pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo + k * 45.0F + 22.5F));
               Pintor.rect(pose.peek().getPositionMatrix(), "linea", -2.2F, -214.0F * l, 2.2F, 0.0F, Mates.argb(alfa * 0.85F, 3816004));
               pose.pop();
            }
         }

         float centro = tr.centro(t);
         if (centro > 0.003F) {
            pose.push();
            pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angulo));
            Pintor.rect(pose.peek().getPositionMatrix(), "centro", -32.0F, -32.0F, 32.0F, 32.0F, Mates.argb(alfa * centro, 16777215));
            pose.pop();
            float vaiven = 3.0F * MathHelper.sin(t * 1.7F);
            Pintor.rect(
               pose.peek().getPositionMatrix(), "centro_brillo", -32.0F + vaiven, -32.0F, 32.0F + vaiven, 32.0F, Mates.argb(alfa * centro * 0.85F, 16777215)
            );
         }

         float ps = tr.punteroEscala(t);
         float pa = alfa * tr.punteroAlfa(t);
         if (ps > 0.003F && pa > 0.003F) {
            pose.push();
            pose.translate(0.0F, -228.0F - tr.punteroSube(t), 0.0F);
            pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tr.puntero(t)));
            pose.scale(ps, ps, 1.0F);
            Matrix4f m = pose.peek().getPositionMatrix();
            Pintor.rect(m, "puntero", -67.0F, -43.0F, 67.0F, 91.0F, Mates.argb(pa * 0.95F, 1118488));
            Pintor.rect(m, "puntero", -64.0F, -40.0F, 64.0F, 88.0F, Mates.argb(pa, 16777215));
            float gx0 = -64.0F;
            float gx1 = 64.0F;
            float gy0 = -40.0F;
            float gy1 = 88.0F;
            Pintor.rect(m, "gema", gx0, gy0, gx1, gy1, Mates.argb(pa, tr.gema(t)));
            float vetas = pa * tr.veteado(t);
            if (vetas > 0.003F) {
               int colorVeta = tr.gemaVeta(t);
               int colorFranja = tr.gemaFranja(t);

               for (int k = 0; k < 3; k++) {
                  float w = Tirada.vetaPeso(k, t);
                  if (w > 0.003F) {
                     Pintor.rect(m, "gema_vetas_" + k, gx0, gy0, gx1, gy1, Mates.argb(vetas * w * 0.5F, colorVeta));
                     Pintor.rect(m, "gema_franja_" + k, gx0, gy0, gx1, gy1, Mates.argb(vetas * w * 0.55F, colorFranja));
                  }
               }
            }

            float bola = pa * tr.revelada(t);
            if (bola > 0.003F) {
               Pintor.rectSuma(m, "gema_luz", gx0, gy0, gx1, gy1, Mates.argb(bola, Mates.mezclar(tr.resultado.rgb, 16756800, 0.6F)));
               Pintor.rect(m, "gema_brillo", gx0, gy0, gx1, gy1, Mates.argb(bola * (0.85F + 0.15F * MathHelper.sin(t * 3.1F)), 16777215));
            }

            float pb = tr.punteroBlanco(t);
            if (pb > 0.003F) {
               Pintor.rect(m, "puntero_blanco", -64.0F, -40.0F, 64.0F, 88.0F, Mates.argb(pa * pb, 16777215));
            }

            pose.pop();
         }

         float r = tr.resplandor(t);
         if (r > 0.003F) {
            float medio = Math.min(128.0F * tr.resplandorEscala(t) * 2.0F, 245.0F);
            Pintor.rect(pose.peek().getPositionMatrix(), "resplandor", -medio, -medio, medio, medio, Mates.argb(alfa * r, 16777215));
         }

         pose.pop();
      }
   }

   public static void casillaLanzador(Matrix4f m, int i, float luz) {
      Pintor.empezar();

      try {
         String c = COLORES[Math.floorMod(i, 8)];
         Pintor.rect(m, "lanzador_" + c, -86.0F, -216.0F, 86.0F, 6.0F, -1);
         Pintor.rect(m, "destellos_" + c, -86.0F, -216.0F, 86.0F, 6.0F, -1);
         if (luz > 0.003F) {
            Pintor.rectSuma(m, "lanzador_" + c, -86.0F, -216.0F, 86.0F, 6.0F, Mates.argb(luz * 0.45F, 16777215));
         }
      } finally {
         Pintor.terminar();
      }
   }

   private static float respiro(float t, int i) {
      return 0.86F + 0.14F * MathHelper.sin(t * 2.6F + i * 0.8F);
   }

   public static void icono(DrawContext ctx, int x, int y, int lado, Color color) {
      Identifier id = ICONOS.computeIfAbsent(color, c -> Identifier.of("fabisafio", "textures/gui/icono_ruleta_" + c.id + ".png"));
      RenderSystem.enableBlend();
      ctx.drawTexture(id, x, y, lado, lado, 0.0F, 0.0F, 256, 256, 256, 256);
      RenderSystem.disableBlend();
   }
}

