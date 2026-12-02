package fabisafio.angeles.cliente;

import fabisafio.angeles.SalvadoPayload;
import fabisafio.angeles.Tipos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.RenderTickCounter;

public final class SalvadoHud {
   private static final int BL = 16777215;
   private static final double TAU = Math.PI * 2;
   private static final float ROT = 1.0F;
   private static boolean activo;
   private static long inicio;
   private static Tipos.Angel ang;
   private static double protegido;
   private static DrawContext G;
   private static TextRenderer TR;
   private static double GA = 1.0;

   private SalvadoHud() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(SalvadoPayload.ID, (p, ctx) -> ctx.client().execute(() -> {
         Tipos.Angel a = Tipos.porIdx(p.angelIdx());
         if (a != null) {
            iniciar(a, p.protegidoTicks());
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> activo = false);
      HudRenderCallback.EVENT.register(SalvadoHud::dibujar);
   }

   public static void iniciar(Tipos.Angel a, int protegidoTicks) {
      if (ConfigCliente.modo != 2) {
         ang = a;
         protegido = Math.max(2.0, protegidoTicks / 20.0);
         inicio = System.currentTimeMillis();
         activo = true;
      }
   }

   private static double clamp(double x, double a, double b) {
      return Math.max(a, Math.min(b, x));
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static double sstep(double a, double b, double x) {
      double t = clamp((x - a) / (b - a), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double ease(double x) {
      x = clamp(x, 0.0, 1.0);
      return 1.0 - Math.pow(1.0 - x, 3.0);
   }

   private static double back(double x) {
      x = clamp(x, 0.0, 1.0);
      return 1.0 + 2.70158 * Math.pow(x - 1.0, 3.0) + 1.70158 * Math.pow(x - 1.0, 2.0);
   }

   private static double rnd(double i) {
      double x = Math.sin(i * 127.1 + 311.7) * 43758.5453;
      return x - Math.floor(x);
   }

   private static int mix(int a, int b, double t) {
      int r = (int)Math.round(lerp(a >> 16 & 0xFF, b >> 16 & 0xFF, t));
      int g = (int)Math.round(lerp(a >> 8 & 0xFF, b >> 8 & 0xFF, t));
      int bl = (int)Math.round(lerp(a & 0xFF, b & 0xFF, t));
      return r << 16 | g << 8 | bl;
   }

   private static void R(double x1, double y1, double x2, double y2, int rgb, double a) {
      a *= GA;
      if (!(a <= 0.003)) {
         int ia = (int)Math.round(clamp(a, 0.0, 1.0) * 255.0);
         if (ia >= 5) {
            int X1 = (int)Math.round(x1);
            int Y1 = (int)Math.round(y1);
            int X2 = (int)Math.round(x2);
            int Y2 = (int)Math.round(y2);
            if (X1 != X2 && Y1 != Y2) {
               G.fill(Math.min(X1, X2), Math.min(Y1, Y2), Math.max(X1, X2), Math.max(Y1, Y2), ia << 24 | rgb & 16777215);
            }
         }
      }
   }

   private static void push(double x, double y, double rot, double s) {
      MatrixStack m = G.getMatrices();
      m.push();
      m.translate((float)x, (float)y, 0.0F);
      if (rot != 0.0) {
         m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(1.0F * (float)Math.toDegrees(rot)));
      }

      if (s != 1.0) {
         m.scale((float)s, (float)s, 1.0F);
      }
   }

   private static void pushRot(double rot) {
      MatrixStack m = G.getMatrices();
      m.push();
      m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(1.0F * (float)Math.toDegrees(rot)));
   }

   private static void pop() {
      G.getMatrices().pop();
   }

   private static void pantalla(int w, int h, int rgb, double a) {
      int ia = (int)Math.round(clamp(a, 0.0, 1.0) * 255.0);
      if (ia >= 5) {
         G.fill(0, 0, w, h, ia << 24 | rgb & 16777215);
      }
   }

   private static void marco(int w, int h, double k, int rgb, double a, int n, double grosorVirtual) {
      double paso = grosorVirtual * k;

      for (int i = 0; i < n; i++) {
         double f = a * Math.pow(1.0 - (double)i / n, 1.6);
         int ia = (int)Math.round(clamp(f, 0.0, 1.0) * 255.0);
         if (ia >= 5) {
            int d = (int)Math.round(i * paso);
            int e = Math.max(1, (int)Math.round((i + 1) * paso) - d);
            int c = ia << 24 | rgb & 16777215;
            G.fill(0, d, w, d + e, c);
            G.fill(0, h - d - e, w, h - d, c);
            G.fill(d, d + e, d + e, h - d - e, c);
            G.fill(w - d - e, d + e, w - d, h - d - e, c);
         }
      }
   }

   private static void plumas(int sg, int n, double L0, double dL, double w, double a0, double a1, int c, double al) {
      for (int i = 0; i < n; i++) {
         double p = n > 1 ? (double)i / (n - 1) : 0.0;
         double L = L0 - Math.abs(p - 0.5) * 2.0 * dL;
         pushRot(lerp(a0, a1, p) * sg);
         int col = mix(c, 16777215, 0.25 + 0.3 * p);
         if (sg > 0) {
            R(0.0, -w / 2.0, L, w / 2.0, col, al);
            R(0.0, -w / 2.0, L, -w / 2.0 + 1.0, 16777215, al * 0.45);
         } else {
            R(-L, -w / 2.0, 0.0, w / 2.0, col, al);
            R(-L, -w / 2.0, 0.0, -w / 2.0 + 1.0, 16777215, al * 0.45);
         }

         pop();
      }
   }

   private static void angel(double t, Tipos.Angel a, int c1, int c2, boolean leg, boolean pequeno) {
      double s = (leg ? 3.8 : 3.3) * (pequeno ? 0.45 : 1.0);
      double kr = ease(t / 0.6);
      double y = (pequeno ? 118.0 + (1.0 - kr) * 90.0 : 158.0 + (1.0 - kr) * 150.0) + (t > 0.6 ? Math.sin((t - 0.6) * 3.2) * 3.0 : 0.0);
      double sc = s * lerp(0.55, 1.0, back(t / 0.6));
      double al = sstep(0.0, 0.22, t) * (1.0 - sstep(1.3, 2.0, t)) * (t < 0.6 ? 1.0 : lerp(1.0, 0.78, sstep(0.6, 1.2, t)));
      if (!(al <= 0.01)) {
         double open = t < 0.6 ? back(t / 0.6) : 1.0;
         double flap = t < 0.6 ? 0.0 : Math.sin((t - 0.6) * 12.5) * 0.28;
         double hz = 0.85 + 0.15 * Math.sin(t * 6.0);
         int skin = 16045750;
         int hair = mix(c2, 16777215, 0.25);
         GA = al;
         push(240.0, y, 0.0, sc);
         G.getMatrices().translate(0.0F, -14.0F, 0.0F);
         R(-27.0, -8.0, 27.0, 36.0, c2, 0.05);
         R(-21.0, -4.0, 21.0, 32.0, c2, 0.07);
         R(-15.0, 0.0, 15.0, 28.0, c2, 0.09);
         push(0.0, 14.0, 0.785, 1.0);
         R(-17.0, -17.0, 17.0, 17.0, c2, 0.07);
         pop();

         for (int sg = -1; sg <= 1; sg += 2) {
            push(sg * 3, 9.0, 0.0, 1.0);
            plumas(sg, leg ? 7 : 6, 27.0, 9.0, 3.0, lerp(1.45, -1.25, open) + flap, lerp(1.6, 0.15, open) + flap, c1, 1.0);
            if (leg) {
               G.getMatrices().translate(0.0F, 3.0F, 0.0F);
               plumas(sg, 5, 19.0, 6.0, 3.0, lerp(1.5, 0.35, open) - flap * 0.6, lerp(1.7, 1.15, open) - flap * 0.6, c1, 0.95);
            }

            pop();
         }

         R(-5.0, -5.0, 5.0, -4.0, c2, hz);
         R(-5.0, -2.0, 5.0, -1.0, c2, hz);
         R(-6.0, -4.0, -5.0, -2.0, c2, hz);
         R(5.0, -4.0, 6.0, -2.0, c2, hz);
         if (leg) {
            R(-7.0, -9.0, 7.0, -8.0, c2, hz * 0.7);
            R(-7.0, -6.0, 7.0, -5.0, c2, hz * 0.7);
            R(-8.0, -8.0, -7.0, -6.0, c2, hz * 0.7);
            R(7.0, -8.0, 8.0, -6.0, c2, hz * 0.7);
         }

         R(-4.0, 20.0, 4.0, 24.0, c1, 0.95);
         R(-3.0, 24.0, 3.0, 27.0, c1, 0.75);
         R(-2.0, 27.0, 2.0, 30.0, c1, 0.55);
         R(-1.0, 30.0, 1.0, 32.0, c1, 0.35);
         R(-4.0, 8.0, 4.0, 20.0, c1, 1.0);
         R(-1.0, 8.0, 1.0, 20.0, mix(c1, 16777215, 0.35), 1.0);
         R(-5.0, 8.0, 5.0, 10.0, mix(c1, 16777215, 0.2), 1.0);
         R(-4.0, 14.0, 4.0, 15.0, c2, 1.0);
         push(-4.0, 9.0, 0.75 + 0.06 * Math.sin(t * 4.0), 1.0);
         R(-3.0, 0.0, 0.0, 10.0, c1, 1.0);
         R(-3.0, 10.0, 0.0, 13.0, skin, 1.0);
         pop();
         push(4.0, 9.0, -0.75 - 0.06 * Math.sin(t * 4.0), 1.0);
         R(0.0, 0.0, 3.0, 10.0, c1, 1.0);
         R(0.0, 10.0, 3.0, 13.0, skin, 1.0);
         pop();
         R(-4.0, 0.0, 4.0, 8.0, skin, 1.0);
         R(-4.0, 0.0, 4.0, 2.0, hair, 1.0);
         R(-4.0, 2.0, -3.0, 5.0, hair, 1.0);
         R(3.0, 2.0, 4.0, 5.0, hair, 1.0);
         R(-3.0, 4.0, -1.0, 5.0, 2831184, 1.0);
         R(1.0, 4.0, 3.0, 5.0, 2831184, 1.0);
         R(-1.0, 6.0, 1.0, 7.0, 12482670, 1.0);
         pop();
         GA = 1.0;
      }
   }

   private static void rayos(double t, int c2, boolean leg) {
      double k = sstep(0.6, 0.9, t) * (1.0 - sstep(1.7, 2.3, t));
      int n = leg ? 24 : 16;
      if (!(k <= 0.0)) {
         push(240.0, 150.0, t * 0.14, 1.0);

         for (int i = 0; i < n; i++) {
            double w = i % 2 != 0 ? 1.2 : 2.4;
            pushRot(i * (Math.PI * 2) / n);
            R(0.0, -w, 340.0, w, c2, (leg ? 0.2 : 0.15) * k);
            pop();
         }

         pop();
      }
   }

   private static void aros(double t, int c2, boolean leg) {
      for (int r = 0; r < 2; r++) {
         double u = t - 0.6 - r * 0.12;
         if (!(u < 0.0) && !(u > 0.8)) {
            double rad = lerp(14.0, leg ? 340.0 : 280.0, ease(u / 0.8));
            double al = (1.0 - u / 0.8) * 0.9;
            int col = r != 0 ? c2 : mix(c2, 16777215, 0.6);

            for (int k = 0; k < 48; k++) {
               double an = k * (Math.PI * 2) / 48.0;
               double x = 240.0 + Math.cos(an) * rad;
               double y = 150.0 + Math.sin(an) * rad;
               R(x - 1.5, y - 1.5, x + 1.5, y + 1.5, col, al);
            }
         }
      }
   }

   private static void particulas(double t, int c1, int c2, boolean leg) {
      int nP = leg ? 74 : 46;

      for (int i = 0; i < nP; i++) {
         double ts = 0.6 + 0.5 * rnd(i * 3 + 1);
         double life = 1.1 + 0.9 * rnd(i * 5 + 2);
         double age = t - ts;
         if (!(age < 0.0) && !(age > life)) {
            double an = rnd(i * 7 + 3) * (Math.PI * 2);
            double sp = 70.0 + 150.0 * rnd(i * 11 + 4);
            double al = Math.pow(1.0 - age / life, 0.8);
            double x = 240.0 + Math.cos(an) * sp * age * (1.0 - 0.3 * age);
            double y = 150.0 + Math.sin(an) * sp * age * 0.75 * (1.0 - 0.3 * age) + 40.0 * age * age;
            if (i % 3 != 0) {
               push(x, y, rnd(i * 13 + 5) * (Math.PI * 2) + age * (2.0 + 3.0 * rnd(i)), 1.0);
               R(-1.0, -4.0, 1.0, 4.0, mix(rnd(i * 17) < 0.5 ? c1 : c2, 16777215, 0.45), al);
               R(-1.0, -4.0, 0.0, 4.0, 16777215, al * 0.5);
               pop();
            } else {
               double tw = 0.6 + 0.4 * Math.sin(age * 16.0 + i);
               double q = 3.0 + 2.0 * rnd(i * 19);
               R(x - q, y, x + q + 1.0, y + 1.0, 16777215, al * tw);
               R(x, y - q, x + 1.0, y + q + 1.0, 16777215, al * tw);
               R(x - 1.0, y - 1.0, x + 2.0, y + 2.0, c2, al * tw);
            }
         }
      }

      for (int i = 0; i < (leg ? 90 : 64); i++) {
         double tb = 1.4 + 0.65 * rnd(i * 23 + 6);
         double ag = t - tb;
         if (!(ag < 0.0) && !(ag > 0.9)) {
            double bx = 240.0 + (rnd(i * 29 + 7) - 0.5) * 70.0;
            double by = 150.0 + (rnd(i * 31 + 8) - 0.5) * 120.0;
            double x2 = bx + (rnd(i * 37 + 9) - 0.5) * 40.0 * ag;
            double y2 = by - (30.0 + 90.0 * rnd(i * 41 + 10)) * ag;
            R(x2, y2, x2 + 3.0, y2 + 3.0, i % 2 != 0 ? c2 : mix(c1, 16777215, 0.5), 1.0 - ag / 0.9);
         }
      }
   }

   private static void T(String s, double x, double y, double px, int rgb, double sc, double al) {
      int ia = (int)Math.round(clamp(al, 0.0, 1.0) * 255.0);
      if (ia >= 5) {
         double f = px / 9.0;
         double ancho = TR.getWidth(s) * f * sc;
         double fit = Math.min(1.0, 440.0 / Math.max(1.0, ancho));
         push(x, y, 0.0, f * sc * fit);
         G.drawText(TR, s, -TR.getWidth(s) / 2, -4, ia << 24 | rgb & 16777215, true);
         pop();
      }
   }

   private static void texto(double t, Tipos.Angel a, int c1) {
      double u = t - 0.62;
      double al = sstep(0.0, 0.15, u) * (1.0 - sstep(1.7, 2.3, t));
      if (!(u < 0.0) && !(al <= 0.01)) {
         double pop = u < 0.3 ? lerp(0.5, 1.12, ease(u / 0.3)) : lerp(1.12, 1.0, ease((u - 0.3) / 0.2));
         T(a.titulo, 240.0, 24.0, 28.0, 16769658, pop, al);
         T(a.nombreCompleto(), 240.0, 47.0, 15.0, mix(c1, 16777215, 0.4), Math.min(1.0, pop), al);
         T(a.efecto, 240.0, 62.0, 11.0, 14212850, 1.0, al);
      }
   }

   private static double tmax() {
      return ConfigCliente.borde ? Math.max(2.7, protegido + 0.35) : 2.7;
   }

   private static void dibujar(DrawContext g, RenderTickCounter delta) {
      if (activo && ang != null) {
         double t = (System.currentTimeMillis() - inicio) / 1000.0;
         if (t >= tmax()) {
            activo = false;
         } else {
            MinecraftClient mc = MinecraftClient.getInstance();
            G = g;
            TR = mc.textRenderer;
            GA = 1.0;
            int w = g.getScaledWindowWidth();
            int h = g.getScaledWindowHeight();
            double k = Math.min(w / 480.0, h / 270.0);
            int c1 = ang.c1;
            int c2 = ang.c2;
            boolean leg = ang.legendario();
            boolean rm = ConfigCliente.reducir;
            boolean pequeno = ConfigCliente.modo == 1;
            if (!pequeno) {
               pantalla(w, h, 395810, 0.3 * sstep(0.02, 0.2, t) * (1.0 - sstep(1.7, 2.4, t)));
            }

            MatrixStack m = g.getMatrices();
            m.push();
            m.translate((float)((w - 480.0 * k) / 2.0), (float)((h - 270.0 * k) / 2.0), 0.0F);
            m.scale((float)k, (float)k, 1.0F);
            if (!pequeno) {
               rayos(t, c2, leg);
               aros(t, c2, leg);
            }

            angel(t, ang, c1, c2, leg, pequeno);
            if (!pequeno) {
               particulas(t, c1, c2, leg);
            }

            texto(t, ang, c1);
            m.pop();
            double fu = t - 0.6;
            double flash = ConfigCliente.destello / 100.0;
            double pk = Math.min(0.85, (rm ? Math.min(flash, 0.3) : flash) * 0.9 * (leg ? 1.15 : 1.0));
            if (!pequeno && fu > 0.0 && fu < 0.24) {
               pantalla(w, h, mix(c2, 16777215, 0.65), pk * Math.pow(1.0 - fu / 0.24, 2.0));
            }

            if (ConfigCliente.borde) {
               double u = t - 0.6;
               if (u > 0.0 && t < protegido) {
                  double kb = sstep(0.0, 0.3, u) * (1.0 - sstep(protegido - 0.6, protegido, t));
                  double pul = 0.5 + 0.5 * Math.sin(t * 9.4);
                  double warn = t > protegido - 0.8 && !rm && (long)Math.floor(t * 5.0) % 2L != 0L ? 0.35 : 1.0;
                  marco(w, h, k, 16764230, (0.2 + 0.12 * pul) * kb * warn, 9, 5.0);
               }
            }
         }
      }
   }
}

