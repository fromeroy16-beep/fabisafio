package fabisafio.angeles.cliente;

import fabisafio.angeles.AccionPayload;
import fabisafio.angeles.EstadoPayload;
import fabisafio.angeles.MaquinaPayload;
import fabisafio.angeles.ModSonidos;
import fabisafio.angeles.Tipos;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;

public class MaquinaScreen extends Screen {
   private static final int PW = 250;
   private static final int PH = 266;
   private static final int CELDA = 40;
   private static final int RW = 40;
   private static final int RH = 120;
   private static final int RX = 87;
   private static final int RY = 46;
   private static final int LX = 153;
   private static final int LY = 106;
   private static final int LARGO = 26;
   private static final double V0 = 18.0;
   private static final double DB = 32.0;
   private static final double CONSTANTE_MIN = 2.0;
   private static final int REPOSO = 0;
   private static final int ESPERA = 1;
   private static final int FRENA = 2;
   private static final int HECHO = 3;
   static boolean animando;
   private final boolean demo;
   private final int demoForzado;
   private final int semilla;
   private int estado = 0;
   private double pos;
   private double vel;
   private long ultimoNs;
   private long esperaDesdeMs;
   private long demoListoMs;
   private long hechoMs;
   private int tic;
   private int resIdx = -1;
   private int resPct;
   private double fP0;
   private double fC;
   private double fTa;
   private double fTb;
   private double fFinal;
   private long fInicioNs;
   private String mensaje = "";
   private double palanca;
   private boolean anunciado;
   private double k = 1.0;
   private double ox;
   private double oy;

   public MaquinaScreen(boolean demo) {
      this(demo, -1);
   }

   public MaquinaScreen(boolean demo, int demoForzado) {
      super(Text.literal("Máquina de ángel"));
      this.demo = demo;
      this.demoForzado = demoForzado;
      this.semilla = ThreadLocalRandom.current().nextInt(100000);
      if (!demo) {
         EstadoPayload e = EstadoCliente.ultimo;
         Tipos.Angel a = EstadoCliente.angel();
         if (e != null && e.activo() && e.fantasma() && !e.puedeGirar() && a != null) {
            this.resIdx = a.idx;
            this.estado = 3;
            this.anunciado = true;
         }
      }
   }

   public MaquinaScreen(MaquinaPayload p) {
      this(false, -1);
      this.resultado(p);
   }

   public boolean esDemo() {
      return this.demo;
   }

   public boolean shouldPause() {
      return false;
   }

   public void removed() {
      animando = false;
      if (this.estado == 2) {
         this.anunciar();
      }
   }

   private boolean puedeGirarAhora() {
      return this.demo ? this.estado == 0 || this.estado == 3 : this.estado == 0 && EstadoCliente.puedeGirar();
   }

   private void girar() {
      if (!this.puedeGirarAhora()) {
         if (!this.demo && this.estado == 0) {
            this.mensaje = "Ahora no puedes girar la máquina.";
         }
      } else {
         this.mensaje = "";
         long ahora = System.currentTimeMillis();
         if (!this.demo) {
            try {
               ClientPlayNetworking.send(new AccionPayload(0, ""));
            } catch (Throwable t) {
               this.mensaje = "No pude hablar con el servidor.";
               return;
            }
         } else {
            this.demoListoMs = ahora + 450L;
         }

         this.estado = 1;
         animando = true;
         this.tic = (int)Math.floor(this.pos);
         this.esperaDesdeMs = ahora;
      }
   }

   void resultado(MaquinaPayload p) {
      Tipos.Angel a = Tipos.porIdx(p.angelIdx());
      if (a == null) {
         this.estado = 0;
         animando = false;
      } else {
         if (this.estado == 0 || this.estado == 3) {
            this.tic = (int)Math.floor(this.pos);
            this.esperaDesdeMs = System.currentTimeMillis();
         }

         this.resIdx = a.idx;
         this.resPct = p.pctGuardian();
         double p0 = this.pos;
         this.fFinal = Math.ceil(p0 + 36.0 + 32.0);
         this.fP0 = p0;
         this.fC = this.fFinal - p0 - 32.0;
         this.fTa = this.fC / 18.0;
         this.fTb = 3.5555555555555554;
         this.fInicioNs = System.nanoTime();
         this.estado = 2;
         animando = true;
         this.mensaje = "";
      }
   }

   private void terminar() {
      this.estado = 3;
      animando = false;
      this.pos = this.fFinal;
      this.vel = 0.0;
      this.hechoMs = System.currentTimeMillis();
      Tipos.Angel a = Tipos.porIdx(this.resIdx);
      if (a != null) {
         sonidoRevelar(a);
      }

      this.anunciar();
   }

   private void anunciar() {
      if (!this.anunciado && !this.demo) {
         Tipos.Angel a = Tipos.porIdx(this.resIdx);
         if (a != null) {
            this.anunciado = true;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.inGameHud != null) {
               int color = a.rareza.color;
               mc.inGameHud
                  .getChatHud()
                  .addMessage(
                     Text.literal("★ Tu ángel: " + a.nombreCompleto() + " · " + a.rareza.nombre + " · " + a.familia())
                        .styled(st -> st.withColor(color))
                  );
               mc.inGameHud.getChatHud().addMessage(Text.literal(a.habilidad + ": " + a.detalle).formatted(Formatting.GRAY));
            }
         }
      }
   }

   private void avanzar(double dt, long ahoraNs) {
      double v = 0.0;
      if (this.estado == 1) {
         this.pos += 18.0 * dt;
         v = 18.0;
         long ms = System.currentTimeMillis();
         if (this.demo && ms >= this.demoListoMs) {
            int idx = this.demoForzado >= 0 && this.demoForzado < Tipos.TODOS.size() ? this.demoForzado : sorteoDemo();
            this.resultado(new MaquinaPayload(idx, 30, 0));
         } else if (!this.demo && ms - this.esperaDesdeMs > 5000L) {
            this.estado = 0;
            animando = false;
            this.mensaje = "El servidor no ha contestado. Prueba otra vez.";

            try {
               ClientPlayNetworking.send(new AccionPayload(4, ""));
            } catch (Throwable var13) {
            }
         }
      } else if (this.estado == 2) {
         double u = (ahoraNs - this.fInicioNs) / 1.0E9;
         double np;
         if (u < this.fTa) {
            np = this.fP0 + 18.0 * u;
         } else if (u < this.fTa + this.fTb) {
            double w = u - this.fTa;
            np = this.fP0 + this.fC + 18.0 * w - 0.5 * (18.0 / this.fTb) * w * w;
         } else {
            np = this.fFinal;
         }

         v = dt > 0.0 ? (np - this.pos) / dt : 0.0;
         this.pos = np;
         if (u >= this.fTa + this.fTb + 0.05) {
            this.terminar();
         }
      }

      this.vel = v;
      int ti = (int)Math.floor(this.pos);
      if ((this.estado == 1 || this.estado == 2) && ti > this.tic) {
         this.tic = ti;
         sonar("block.note_block.hat", 1.5F + 0.15F * (ti % 3), 0.35F);
      }
   }

   private static int sorteoDemo() {
      ThreadLocalRandom r = ThreadLocalRandom.current();
      boolean guardian = r.nextInt(100) < 30;
      int total = 0;

      for (Tipos.Angel a : Tipos.TODOS) {
         if (a.guardian == guardian) {
            total += Math.max(1, a.peso);
         }
      }

      int x = r.nextInt(Math.max(1, total));
      int acum = 0;

      for (Tipos.Angel a : Tipos.TODOS) {
         if (a.guardian == guardian) {
            acum += Math.max(1, a.peso);
            if (x < acum) {
               return a.idx;
            }
         }
      }

      return 0;
   }

   private static void sonar(String ruta, float tono, float volumen) {
      SoundEvent s = ModSonidos.vanilla(ruta);
      if (s != null) {
         try {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, tono, volumen));
         } catch (Throwable var5) {
         }
      }
   }

   private static void sonidoRevelar(Tipos.Angel a) {
      switch (a.rareza) {
         case COMUN:
            sonar("entity.experience_orb.pickup", 0.9F, 0.7F);
            break;
         case POCO:
            sonar("entity.experience_orb.pickup", 1.2F, 0.8F);
            sonar("block.note_block.chime", 1.2F, 0.6F);
            break;
         case RARO:
            sonar("block.note_block.bell", 1.0F, 0.8F);
            sonar("block.note_block.bell", 1.5F, 0.7F);
            break;
         case EPICO:
            sonar("entity.player.levelup", 1.0F, 0.9F);
            sonar("block.note_block.bell", 1.5F, 0.8F);
            break;
         case LEYENDA:
            sonar("ui.toast.challenge_complete", 1.0F, 1.0F);
            sonar("entity.player.levelup", 1.2F, 0.9F);
      }
   }

   private static double rnd(double i) {
      double x = Math.sin(i * 127.1 + 311.7) * 43758.5453;
      return x - Math.floor(x);
   }

   private int celda(int i) {
      if (this.estado == 0 && this.resIdx < 0) {
         return i == 0 ? -1 : -2;
      }

      int n = Tipos.TODOS.size();
      boolean cerca = this.estado >= 2;
      if (cerca && i == (int)this.fFinal) {
         return this.resIdx;
      }

      int h = (int)(rnd(i + this.semilla * 1.37) * n);
      if (h >= n) {
         h = n - 1;
      }

      if (cerca && Math.abs(i - (int)this.fFinal) == 1 && h == this.resIdx) {
         h = (h + 1) % n;
      }

      return h;
   }

   private void texto(DrawContext g, String s, double cx, double y, double esc, int argb, int maxAncho) {
      int ancho = this.textRenderer.getWidth(s);
      double e = esc;
      if (ancho * e > maxAncho) {
         e = (double)maxAncho / ancho;
      }

      MatrixStack m = g.getMatrices();
      m.push();
      m.translate((float)cx, (float)y, 0.0F);
      m.scale((float)e, (float)e, 1.0F);
      g.drawText(this.textRenderer, s, -ancho / 2, 0, argb, true);
      m.pop();
   }

   public void render(DrawContext g, int mx, int my, float delta) {
      long ahoraNs = System.nanoTime();
      double dt = this.ultimoNs == 0L ? 0.0 : Math.min(0.1, (ahoraNs - this.ultimoNs) / 1.0E9);
      this.ultimoNs = ahoraNs;
      this.avanzar(dt, ahoraNs);
      this.moverPalanca(dt);
      long ms = System.currentTimeMillis();
      this.renderBackground(g, mx, my, delta);
      this.k = Math.min(Math.min(this.width / 250.0, this.height / 266.0), 2.5);
      this.ox = (this.width - 250.0 * this.k) / 2.0;
      this.oy = (this.height - 266.0 * this.k) / 2.0;
      double vx = (mx - this.ox) / this.k;
      double vy = (my - this.oy) / this.k;
      Tipos.Angel fin = this.estado >= 2 ? Tipos.porIdx(this.resIdx) : null;
      MatrixStack m = g.getMatrices();
      m.push();
      m.translate((float)this.ox, (float)this.oy, 0.0F);
      m.scale((float)this.k, (float)this.k, 1.0F);
      this.texto(g, "MÁQUINA DE ÁNGEL", 125.0, 14.0, 1.5, -11174, 230);
      this.texto(g, this.subtitulo(), 125.0, 30.0, 1.0, this.demo ? -24243 : -2827538, 236);
      this.rodillo(g, ms, fin);
      this.dibujarPalanca(g, sobrePalanca(vx, vy) && this.puedeGirarAhora());
      this.resultadoTexto(g, ms, fin);
      String tecla = FabisafioAngelesCliente.nombreTecla(FabisafioAngelesCliente.teclaMaquina);
      String pista = this.puedeGirarAhora() ? "Tira de la palanca (o pulsa Intro) · Esc o [" + tecla + "] para cerrar" : "Esc o [" + tecla + "] para cerrar";
      this.texto(g, pista, 125.0, 258.0, 0.85, -4669738, 240);
      m.pop();
   }

   private void moverPalanca(double dt) {
      boolean abajo = this.estado == 1 || this.estado == 2;
      double antes = this.palanca;
      if (abajo) {
         this.palanca = Math.min(1.0, this.palanca + 6.0 * dt);
      } else {
         this.palanca = Math.max(0.0, this.palanca - 2.5 * dt);
      }

      if (antes > 0.0 && this.palanca == 0.0) {
         sonar("block.lever.click", 0.7F, 0.5F);
      }
   }

   private static boolean sobrePalanca(double vx, double vy) {
      return vx >= 141.0 && vx <= 193.0 && vy >= 64.0 && vy <= 148.0;
   }

   private String subtitulo() {
      if (this.demo) {
         return "DEMO";
      } else {
         EstadoPayload e = EstadoCliente.ultimo;
         if (e == null) {
            return "Sin datos del servidor";
         } else if (!e.activo()) {
            return "Sistema apagado";
         } else {
            return !e.fantasma() ? "Aún estás vivo" : "Eres un fantasma · vuelves en " + HudFantasma.reloj(EstadoCliente.espera());
         }
      }
   }

   private static void ranura(DrawContext g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -7631989);
      g.fill(x, y, x + w - 1, y + 2, -13158601);
      g.fill(x, y, x + 2, y + h - 1, -13158601);
      g.fill(x + 1, y + h - 2, x + w, y + h, -1);
      g.fill(x + w - 2, y + 1, x + w, y + h, -1);
   }

   private void rodillo(DrawContext g, long ms, Tipos.Angel fin) {
      int color = this.estado == 3 && fin != null ? fin.rareza.color : 16766042;
      if (this.estado == 3 && fin != null && this.hechoMs > 0L) {
         double kk = Math.min(1.0, (ms - this.hechoMs) / 500.0);

         for (int j = 4; j >= 1; j--) {
            int a = (int)Math.round(0.1 * (5 - j) * kk * 255.0);
            if (a >= 5) {
               g.fill(87 - 4 * j, 86 - 4 * j, 127 + 4 * j, 126 + 4 * j, a << 24 | color);
            }
         }
      }

      for (int j = 0; j < 3; j++) {
         ranura(g, 87, 46 + j * 40, 40, 40);
      }

      int base = (int)Math.floor(this.pos);

      for (int i = base - 2; i <= base + 2; i++) {
         int idx = this.celda(i);
         if (idx != -2) {
            double cy = 106.0 + (i - this.pos) * 40.0;
            if (idx == -1) {
               this.texto(g, "?", 107.0, cy - 12.0, 3.0, -10855846, 36);
            } else {
               Tipos.Angel a = Tipos.porIdx(idx);
               int ix = 91;
               int iy = (int)Math.round(cy - 16.0);
               if (this.vel > 6.0) {
                  int off = (int)Math.round(this.vel * 0.012 * 40.0);
                  Icono.dibujar(g, ix, iy - off, 2, a, 0.3, 48, 164);
                  Icono.dibujar(g, ix, iy + off, 2, a, 0.3, 48, 164);
                  Icono.dibujar(g, ix, iy, 2, a, 0.75, 48, 164);
               } else {
                  Icono.dibujar(g, ix, iy, 2, a, 1.0, 48, 164);
               }
            }
         }
      }

      g.fill(89, 48, 125, 85, Integer.MIN_VALUE);
      g.fill(89, 127, 125, 164, Integer.MIN_VALUE);
      int cy0 = 86;
      int marco = 0xFF000000 | color;
      g.fill(84, cy0 - 3, 130, cy0, marco);
      g.fill(84, cy0 + 40, 130, cy0 + 40 + 3, marco);
      g.fill(84, cy0, 87, cy0 + 40, marco);
      g.fill(127, cy0, 130, cy0 + 40, marco);
   }

   private static void disco(DrawContext g, int cx, int cy, int r, int argb) {
      for (int yy = -r; yy <= r; yy++) {
         int dx = (int)Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
         g.fill(cx - dx, cy + yy, cx + dx + 1, cy + yy + 1, argb);
      }
   }

   private void dibujarPalanca(DrawContext g, boolean sobre) {
      double t = this.palanca * this.palanca * (3.0 - 2.0 * this.palanca);
      double ang = Math.toRadians(8.0 + 164.0 * t);
      double dx = Math.sin(ang);
      double dy = -Math.cos(ang);
      ranura(g, 144, 94, 18, 24);
      g.fill(149, 98, 157, 114, -14144970);
      g.fill(150, 99, 156, 113, -15197660);
      int[] xs = new int[27];
      int[] ys = new int[27];

      for (int i = 0; i <= 26; i++) {
         xs[i] = (int)Math.round(153.0 + dx * i);
         ys[i] = (int)Math.round(106.0 + dy * i);
      }

      for (int i = 0; i <= 26; i++) {
         disco(g, xs[i], ys[i], 3, -14802900);
      }

      for (int i = 0; i <= 26; i++) {
         disco(g, xs[i], ys[i], 2, -7695706);
      }

      for (int i = 0; i <= 26; i++) {
         g.fill(xs[i] - 1, ys[i] - 1, xs[i], ys[i], -2169616);
      }

      int bx = xs[26];
      int by = ys[26];
      disco(g, bx, by, 7, -12973040);
      disco(g, bx, by, 6, -5235672);
      disco(g, bx - 1, by - 1, 5, sobre ? -38033 : -1750963);
      disco(g, bx - 2, by - 2, 2, -21844);
      g.fill(bx - 3, by - 3, bx - 2, by - 2, -1);
      disco(g, 153, 106, 3, -14802900);
      disco(g, 153, 106, 2, -4274474);
      g.fill(152, 105, 153, 106, -1);
   }

   private void resultadoTexto(DrawContext g, long ms, Tipos.Angel fin) {
      int yb = 178;
      if (this.estado == 3 && fin != null) {
         int rc = 0xFF000000 | fin.rareza.color;
         this.texto(g, fin.nombreCompleto(), 125.0, yb, 1.5, rc, 234);
         this.texto(
            g, fin.rareza.nombre + " · " + fin.familia() + (this.resPct > 0 ? "  (Guardián " + this.resPct + " %)" : ""), 125.0, yb + 16, 1.0, -1906956, 234
         );
         String desc = fin.habilidad + ": " + fin.detalle;
         List<OrderedText> lineas = this.textRenderer.wrapLines(Text.literal(desc), 226);

         for (int i = 0; i < Math.min(4, lineas.size()); i++) {
            OrderedText l = lineas.get(i);
            g.drawText(this.textRenderer, l, (250 - this.textRenderer.getWidth(l)) / 2, yb + 31 + i * 10, -2564882, true);
         }
      } else if (this.estado != 1 && this.estado != 2) {
         boolean listo = this.demo || EstadoCliente.puedeGirar();
         if (listo) {
            this.texto(g, "Baja la palanca", 125.0, yb, 1.0, -1, 234);
            if (!this.demo && EstadoCliente.ultimo != null) {
               this.texto(g, "Guardián: " + EstadoCliente.ultimo.pctGuardian() + " %", 125.0, yb + 15, 1.0, -2827538, 234);
            }
         } else {
            this.texto(g, "Aquí girarás cuando mueras", 125.0, yb, 1.0, -1, 234);
         }

         if (!this.mensaje.isEmpty()) {
            this.texto(g, this.mensaje, 125.0, yb + 50, 1.0, -34182, 234);
         }
      } else {
         String puntos = ".".repeat((int)(ms / 300L % 4L));
         this.texto(g, "Girando" + puntos, 125.0, yb + 4, 1.3, -11174, 234);
      }
   }

   public boolean mouseClicked(double mx, double my, int boton) {
      if (boton == 0 && sobrePalanca((mx - this.ox) / this.k, (my - this.oy) / this.k)) {
         if (this.puedeGirarAhora()) {
            sonar("block.lever.click", 1.0F, 0.9F);
         }

         this.girar();
         return true;
      } else {
         return super.mouseClicked(mx, my, boton);
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (FabisafioAngelesCliente.teclaMaquina != null && FabisafioAngelesCliente.teclaMaquina.matchesKey(key, scan)) {
         this.close();
         return true;
      }

      if (key != 257 && key != 335 && key != 32) {
         return super.keyPressed(key, scan, mods);
      }

      this.girar();
      return true;
   }
}

