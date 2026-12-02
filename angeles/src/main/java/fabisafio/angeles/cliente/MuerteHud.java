package fabisafio.angeles.cliente;

import fabisafio.angeles.ModSonidos;
import fabisafio.angeles.MuertePayload;
import fabisafio.angeles.Tiempo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.RenderTickCounter;

public final class MuerteHud {
   private static final double DUR = 4.2;
   private static final int BL = 16777215;
   private static final String[] CALAVERA = new String[]{
      "..XXXXXX..", ".XXXXXXXX.", "XXXXXXXXXX", "XXooXXooXX", "XXooXXooXX", "XXXXXXXXXX", ".XXXooXXX.", "..XXXXXX..", "..X.XX.X.."
   };
   private static boolean activo;
   private static long inicio;
   private static String nombre = "";
   private static String espera = "";
   private static DrawContext G;
   private static TextRenderer TR;

   private MuerteHud() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(MuertePayload.ID, (p, ctx) -> ctx.client().execute(() -> iniciar(p.nombre(), p.segEspera())));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> activo = false);
      HudRenderCallback.EVENT.register(MuerteHud::dibujar);
   }

   public static void iniciar(String quien, int segEspera) {
      try {
         MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(ModSonidos.MUERTE, 1.0F, 1.0F));
      } catch (Throwable var3) {
      }

      if (ConfigCliente.modo != 2) {
         nombre = quien;
         espera = Tiempo.duracion(segEspera);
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

   private static void R(double x1, double y1, double x2, double y2, int rgb, double a) {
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

   private static void push(double x, double y, double s) {
      MatrixStack m = G.getMatrices();
      m.push();
      m.translate((float)x, (float)y, 0.0F);
      if (s != 1.0) {
         m.scale((float)s, (float)s, 1.0F);
      }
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

   private static void T(String s, double x, double y, double px, int rgb, double sc, double al) {
      int ia = (int)Math.round(clamp(al, 0.0, 1.0) * 255.0);
      if (ia >= 5) {
         double f = px / 9.0;
         double ancho = TR.getWidth(s) * f * sc;
         double fit = Math.min(1.0, 440.0 / Math.max(1.0, ancho));
         push(x, y, f * sc * fit);
         G.drawText(TR, s, -TR.getWidth(s) / 2, -4, ia << 24 | rgb & 16777215, true);
         pop();
      }
   }

   private static void calavera(double t, double sale) {
      double al = sstep(0.05, 0.45, t) * sale;
      if (!(al <= 0.01)) {
         double esc = lerp(1.35, 1.0, ease(t / 0.45));
         double temblor = !ConfigCliente.reducir && !(t > 0.5) ? Math.sin(t * 90.0) * 2.5 * (1.0 - t / 0.5) : 0.0;
         double c = 5.0;
         push(240.0 + temblor, 96.0, esc);
         R(-46.0, -40.0, 46.0, 40.0, 10489880, 0.1 * al);
         R(-36.0, -32.0, 36.0, 32.0, 10489880, 0.12 * al);

         for (int r = 0; r < CALAVERA.length; r++) {
            String fila = CALAVERA[r];
            int i = 0;

            while (i < fila.length()) {
               if (fila.charAt(i) == '.') {
                  i++;
               } else {
                  int j = i;

                  while (j < fila.length() && fila.charAt(j) == fila.charAt(i)) {
                     j++;
                  }

                  boolean hueso = fila.charAt(i) == 'X';
                  R((i - 5) * c, (r - 4.5) * c, (j - 5) * c, (r - 3.5) * c, hueso ? 15328472 : 1705224, al);
                  i = j;
               }
            }
         }

         pop();
      }
   }

   private static void texto(double t, double sale, boolean discreta) {
      double u = t - 0.35;
      double al = sstep(0.0, 0.2, u) * sale;
      if (!(u < 0.0) && !(al <= 0.01)) {
         double pop = u < 0.25 ? lerp(0.6, 1.08, ease(u / 0.25)) : lerp(1.08, 1.0, ease((u - 0.25) / 0.2));
         double y1 = discreta ? 34.0 : 150.0;
         double y2 = discreta ? 50.0 : 174.0;
         T(nombre, 240.0, y1, discreta ? 15.0 : 26.0, 16738922, pop, al);
         T("Fantasma · " + espera, 240.0, y2, discreta ? 10.0 : 13.0, 15127250, 1.0, al * 0.9);
      }
   }

   private static void dibujar(DrawContext g, RenderTickCounter delta) {
      if (activo) {
         double t = (System.currentTimeMillis() - inicio) / 1000.0;
         if (t >= 4.2) {
            activo = false;
         } else {
            MinecraftClient mc = MinecraftClient.getInstance();
            G = g;
            TR = mc.textRenderer;
            int w = g.getScaledWindowWidth();
            int h = g.getScaledWindowHeight();
            double k = Math.min(w / 480.0, h / 270.0);
            boolean discreta = ConfigCliente.modo == 1;
            boolean rm = ConfigCliente.reducir;
            double sale = 1.0 - sstep(3.4, 4.2, t);
            double v = sstep(0.0, 0.5, t) * sale;
            if (!discreta) {
               pantalla(w, h, 1310720, 0.42 * v);
            }

            double latido = rm ? 1.0 : 0.85 + 0.15 * Math.sin(t * 4.0);
            marco(w, h, k, 11735066, (discreta ? 0.18 : 0.38) * v * latido, 10, 6.0);
            MatrixStack m = g.getMatrices();
            m.push();
            m.translate((float)((w - 480.0 * k) / 2.0), (float)((h - 270.0 * k) / 2.0), 0.0F);
            m.scale((float)k, (float)k, 1.0F);
            if (!discreta) {
               calavera(t, sale);
            }

            texto(t, sale, discreta);
            m.pop();
            if (!discreta && t < 0.4) {
               double flash = ConfigCliente.destello / 100.0;
               double pk = Math.min(0.7, (rm ? Math.min(flash, 0.3) : flash) * 0.8);
               pantalla(w, h, 16722474, pk * Math.pow(1.0 - t / 0.4, 2.0));
            }
         }
      }
   }
}

