package fabisafio.cliente.supernova;

import fabisafio.supernova.SupernovaState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

public class SupernovaEfectos {
   public static float skyMix;
   public static float skyBright;
   public static float skyDark;
   public static boolean haySupernova;
   public static float mulR = 1.0F;
   public static float mulG = 1.0F;
   public static float mulB = 1.0F;
   public static float addR;
   public static float addG;
   public static float addB;
   public static float flash;
   public static float fogOutR;
   public static float fogOutG;
   public static float fogOutB;
   public static float naranja;
   public static float dia = 1.0F;
   public static float inside;
   public static float fogAmt;
   public static float fogR;
   public static float fogG;
   public static float fogB;
   public static float starX;
   public static float starY = 1.0F;
   public static float starZ;
   public static float aparece = 99.0F;
   public static float apoc;
   public static float rayosI;
   public static float rayosW;
   public static final List<float[]> luces = new ArrayList<>();

   private static float[] rayosDe(SupernovaState s, float now) {
      float ri = 0.55F;
      float rw = 0.0F;
      if (s.isBlasting(now)) {
         float bt2 = s.blastTicks(now);
         float k2 = smooth(bt2 / 10.0F);
         ri = (MathHelper.lerp(k2, 0.75F, 1.0F) * (0.55F + 0.45F * (float)Math.exp(-bt2 / 160.0F)) + 1.1F * flashRayos(bt2)) * s.fade(now);
         rw = 1.0F;
      } else if (s.isDetonating()) {
         float k = s.charge(now);
         ri = 0.55F + 0.25F * smooth(s.activation(now));
         rw = smooth((k - 0.5F) / 0.5F);
      } else {
         ri *= s.fade(now);
      }

      return new float[]{ri * smooth(s.age(now) / 60.0F), rw};
   }

   private static float flashRayos(float bt) {
      return bt < 4.0F ? 1.0F : (float)Math.exp(-(bt - 4.0F) / 14.0F);
   }

   private static float sat(float v) {
      return MathHelper.clamp(v, 0.0F, 1.0F);
   }

   private static float smooth(float v) {
      return SupernovaState.smooth(v);
   }

   private static void reset() {
      luces.clear();
      skyDark = 0.0F;
      skyBright = 0.0F;
      skyMix = 0.0F;
      mulB = 1.0F;
      mulG = 1.0F;
      mulR = 1.0F;
      addB = 0.0F;
      addG = 0.0F;
      addR = 0.0F;
      naranja = 0.0F;
      inside = 0.0F;
      flash = 0.0F;
      rayosW = 0.0F;
      rayosI = 0.0F;
      apoc = 0.0F;
      fogB = 0.0F;
      fogG = 0.0F;
      fogR = 0.0F;
      fogAmt = 0.0F;
   }

   public static void compute(float pt) {
      reset();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null && mc.player != null) {
         Vec3d eye = mc.player.getCameraPosVec(pt);
         float now = (float)mc.world.getTime() + pt;
         SupernovaState best = null;
         float bestNear = 0.0F;
         float edad = 0.0F;
         float queda = 0.0F;

         for (SupernovaState s : SupernovaGhosts.active(now)) {
            edad = Math.max(edad, s.age(now));
            queda = Math.max(queda, s.fade(now));
         }

         haySupernova = false;
         int bestRank = -1;

         for (SupernovaState s : SupernovaGhosts.active(now)) {
            Vec3d haciaS = s.center().subtract(eye);
            float d = (float)haciaS.length();
            float near = 1.0F + 1.0F / (1.0F + d);
            int rank = s.isBlasting(now) ? 2 : (s.isDetonating() ? 1 : 0);
            if (rank > bestRank || rank == bestRank && near > bestNear) {
               bestRank = rank;
               bestNear = near;
               best = s;
            }

            if (haciaS.lengthSquared() > 1.0E-6) {
               Vec3d u = haciaS.normalize();
               float[] r = rayosDe(s, now);
               luces.add(new float[]{(float)u.x, (float)u.y, (float)u.z, r[0], r[1]});
            }
         }

         if (best != null && !(bestNear <= 0.001F)) {
            haySupernova = true;
            SupernovaState s = best;
            aparece = s.age(now) / 20.0F;
            Vec3d haciaEstrella = s.center().subtract(eye);
            if (haciaEstrella.lengthSquared() > 1.0E-6) {
               haciaEstrella = haciaEstrella.normalize();
               starX = (float)haciaEstrella.x;
               starY = (float)haciaEstrella.y;
               starZ = (float)haciaEstrella.z;
            }

            float d = (float)eye.distanceTo(s.center());
            float amount = Math.min(1.0F, bestNear) * smooth(edad / 100.0F) * queda;
            float diaL = mc.world.getSkyBrightness(pt);
            float mr = MathHelper.lerp(diaL, 0.86F, 0.88F);
            float mg = MathHelper.lerp(diaL, 0.66F, 0.82F);
            float mb = MathHelper.lerp(diaL, 0.84F, 1.0F);
            float ar = MathHelper.lerp(diaL, 0.04F, 0.045F);
            float ag = MathHelper.lerp(diaL, 0.008F, 0.035F);
            float ab = MathHelper.lerp(diaL, 0.035F, 0.085F);
            float fr = MathHelper.lerp(diaL, 0.28F, 0.4F);
            float fg = MathHelper.lerp(diaL, 0.07F, 0.32F);
            float fb = MathHelper.lerp(diaL, 0.2F, 0.55F);
            float bright = 0.0F;
            float darkSky = 0.0F;
            float fl = 0.0F;
            float nar = 0.0F;
            if (s.isDetonating() && !s.isBlasting(now)) {
               float k = s.charge(now);
               float kk = smooth(k / 0.12F);
               mr = MathHelper.lerp(kk, mr, 0.96F);
               mg = MathHelper.lerp(kk, mg, 0.84F);
               mb = MathHelper.lerp(kk, mb, 1.0F);
               float lit = kk * (0.7F + 0.3F * k);
               ar += 0.2F * lit;
               ag += 0.17F * lit;
               ab += 0.3F * lit;
               float white = smooth((k - 0.88F) / 0.12F);
               ar += 0.5F * white;
               ag += 0.48F * white;
               ab += 0.5F * white;
               fr = MathHelper.lerp(kk, fr, 0.72F);
               fg = MathHelper.lerp(kk, fg, 0.46F);
               fb = MathHelper.lerp(kk, fb, 0.82F);
               bright = kk;
            } else if (s.isBlasting(now)) {
               float bt = s.blastTicks(now);
               float sec = bt / 20.0F;
               fl = (bt < 8.0F ? 1.0F : (float)Math.exp(-(bt - 8.0F) / 14.0F)) * s.fade(now);
               float r = s.radius(now);
               if (d < r) {
                  inside = sat((r - d) / 15.0F) * s.fade(now);
               }
            }

            float ri = 0.55F;
            float rw = 0.0F;
            if (s.isBlasting(now)) {
               float bt2 = s.blastTicks(now);
               float k2 = smooth(bt2 / 10.0F);
               ri = (MathHelper.lerp(k2, 0.75F, 1.0F) * (0.55F + 0.45F * (float)Math.exp(-bt2 / 160.0F)) + 1.1F * flashRayos(bt2)) * s.fade(now);
               rw = 1.0F;
            } else if (s.isDetonating()) {
               float k = s.charge(now);
               ri = 0.55F + 0.25F * smooth(s.activation(now));
               rw = smooth((k - 0.5F) / 0.5F);
            }

            rayosI = ri * Math.min(1.0F, bestNear) * smooth(edad / 60.0F);
            rayosW = rw;
            naranja = nar;
            dia = diaL;
            skyMix = amount;
            skyBright = bright;
            skyDark = darkSky;
            mulR = MathHelper.lerp(amount, 1.0F, mr);
            mulG = MathHelper.lerp(amount, 1.0F, mg);
            mulB = MathHelper.lerp(amount, 1.0F, mb);
            addR = ar * amount;
            addG = ag * amount;
            addB = ab * amount;
            flash = fl;
            fogAmt = amount;
            fogR = fr;
            fogG = fg;
            fogB = fb;
            if (fabisafio.cliente.CieloRojo.visible()) {
               skyMix = 0.0F;
               skyDark = 0.0F;
               fogAmt = 0.0F;
            }
         }
      }
   }

   /** Color de la niebla: se llama desde el mixin del fondo con el color de ese momento; devuelve null si la supernova no lo toca. */
   public static float[] niebla(float r, float g, float b, float pt) {
      compute(pt);
      if (fogAmt > 0.001F) {
         r = MathHelper.lerp(fogAmt, r, fogR);
         g = MathHelper.lerp(fogAmt, g, fogG);
         b = MathHelper.lerp(fogAmt, b, fogB);
         fogOutR = r;
         fogOutG = g;
         fogOutB = b;
         return new float[] {r, g, b};
      }
      fogOutR = r;
      fogOutG = g;
      fogOutB = b;
      return null;
   }
}
