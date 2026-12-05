package fabisafio.cliente.supernova;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import fabisafio.supernova.SupernovaState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.Camera;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.render.VertexFormat;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

public class SupernovaRender {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static long lastErrLog;
   private static long lastNullLog;
   private static final boolean dbgFlip = false;
   private static final boolean dbgNoCull = false;
   private static final boolean dbgNoDepth = false;
   private static final boolean dbgMagenta = false;
   private static final boolean dbgNoChain = false;
   private static final int ALPHA = 0;
   private static final int ADD = 1;
   private static final int MUL = 2;
   private static float rayNear;
   private static final float JET_GIRO = 0.32F;
   private static final float JET_INCLINA = 42.0F;
   private static final float JET_VAIVEN = 12.0F;
   private static SimpleFramebuffer profCopia;
   private static ShaderProgram esfera;
   private static ShaderProgram aditivo;
   private static ShaderProgram multiplo;
   public static final float BLANCO_FIJO = 120.0F;
   public static final float BLANCO_FUNDE = 210.0F;

   public static void alDibujar(WorldRenderContext e) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         return;
      }
      float pt = e.tickCounter().getTickDelta(false);
      float now = (float)mc.world.getTime() + pt;
      List<SupernovaState> list = SupernovaGhosts.active(now);
      if (list.isEmpty()) {
         return;
      }
      if (!fabisafio.cliente.Minima.activo() && (esfera == null || aditivo == null || multiplo == null)) {
         if (System.nanoTime() - lastNullLog > 5000000000L) {
            lastNullLog = System.nanoTime();
            LOGGER.warn("Supernova: los shaders no se cargaron, no se dibuja nada (revisa el log al iniciar)");
         }
         return;
      }
      SupernovaEfectos.compute(pt);
      Camera camera = e.camera();
      Vec3d cam = camera.getPos();
      Matrix4f view = new Matrix4f()
         .rotateX(camera.getPitch() * (float) (Math.PI / 180.0))
         .rotateY((camera.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
      Matrix4f proj = new Matrix4f(e.projectionMatrix());
      float far = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
      Matrix4f prevProj = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorter prevSort = RenderSystem.getVertexSorting();
      Matrix4fStack mv = RenderSystem.getModelViewStack();
      mc.getFramebuffer().beginWrite(true);
      RenderSystem.setProjectionMatrix(proj, VertexSorter.BY_DISTANCE);
      mv.pushMatrix();
      mv.identity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(false);

      try {
         if (fabisafio.cliente.Minima.activo()) {
            dibujarMinima(list, cam, view, far, now);
            return;
         }

         float skyTime = ((float)(mc.world.getTime() % 72000L) + pt) / 20.0F;
         worldTint(proj);
         skyDome(view, far, skyTime, cam.y, proj);
         godRays(proj, view);
         rayNear = 0.0F;

         for (SupernovaState n : list) {
            drawSupernova(n, cam, view, far, now);
         }

         overlays(proj, view);
      } catch (RuntimeException ex) {
         if (System.nanoTime() - lastErrLog > 2000000000L) {
            lastErrLog = System.nanoTime();
            LOGGER.error("Supernova: error al dibujar", ex);
         }
      } finally {
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
         RenderSystem.defaultBlendFunc();
         mv.popMatrix();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(prevProj, prevSort);
      }
   }

   public static ShaderProgram esfera() {
      return esfera;
   }

   /** Registra los tres shaders de la supernova (esfera normal, aditivo y multiplicativo). */
   public static void registrarShaders(net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.RegistrationContext ctx) throws java.io.IOException {
      ctx.register(Identifier.of("fabisafio", "supernova"), VertexFormats.POSITION_TEXTURE_COLOR, s -> esfera = s);
      ctx.register(Identifier.of("fabisafio", "supernova_add"), VertexFormats.POSITION_TEXTURE_COLOR, s -> aditivo = s);
      ctx.register(Identifier.of("fabisafio", "supernova_mul"), VertexFormats.POSITION_TEXTURE_COLOR, s -> multiplo = s);
   }

   private static ShaderProgram use(int blend) {
      RenderSystem.enableBlend();
      Supplier<ShaderProgram> sup;
      switch (blend) {
         case 1:
            sup = () -> aditivo;
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
            break;
         case 2:
            sup = () -> multiplo;
            RenderSystem.blendFunc(GlStateManager.SrcFactor.DST_COLOR, GlStateManager.DstFactor.ZERO);
            break;
         default:
            sup = () -> esfera;
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
      }

      RenderSystem.setShader(sup);
      ShaderProgram sh = sup.get();
      sh.getUniformOrDefault("Debug").set(dbgMagenta ? 1.0F : 0.0F);
      sh.getUniformOrDefault("Fade").set(1.0F);
      sh.getUniformOrDefault("Intensity").set(1.0F);
      sh.getUniformOrDefault("Charge").set(0.0F);
      sh.getUniformOrDefault("Expl").set(0.0F);
      sh.getUniformOrDefault("SkyMix").set(0.0F);
      sh.getUniformOrDefault("SkyBright").set(0.0F);
      sh.getUniformOrDefault("SkyDark").set(0.0F);
      sh.getUniformOrDefault("SphereCenter").set(0.0F, 0.0F, 0.0F);
      sh.getUniformOrDefault("ViewDirW").set(0.0F, 0.0F, 1.0F);
      sh.getUniformOrDefault("Radius").set(1.0F);
      sh.getUniformOrDefault("Apoc").set(0.0F);
      sh.getUniformOrDefault("CamY").set(64.0F);
      sh.getUniformOrDefault("CloudQ").set((float)(fabisafio.cliente.Opciones.base() + 1));
      sh.getUniformOrDefault("Calidad").set((float)fabisafio.cliente.Opciones.base());
      return sh;
   }

   private static void depth(boolean test) {
      if (test && !dbgNoDepth) {
         RenderSystem.enableDepthTest();
      } else {
         RenderSystem.disableDepthTest();
      }
   }

   private static void worldTint(Matrix4f proj) {
      boolean mul = SupernovaEfectos.mulR < 0.999F || SupernovaEfectos.mulG < 0.999F || SupernovaEfectos.mulB < 0.999F;
      boolean add = SupernovaEfectos.addR + SupernovaEfectos.addG + SupernovaEfectos.addB > 0.003F;
      if (mul || add) {
         if (mul) {
            ShaderProgram sh = use(2);
            sh.getUniformOrDefault("Mode").set(6.0F);
            fullscreen(proj, SupernovaEfectos.mulR, SupernovaEfectos.mulG, SupernovaEfectos.mulB, 1.0F);
         }

         if (add) {
            ShaderProgram sh = use(1);
            sh.getUniformOrDefault("Mode").set(6.0F);
            fullscreen(proj, SupernovaEfectos.addR, SupernovaEfectos.addG, SupernovaEfectos.addB, 1.0F);
         }
      }
   }

   private static void skyDome(Matrix4f view, float far, float time, double camY, Matrix4f proj) {
      if (!(SupernovaEfectos.skyMix <= 0.002F)) {
         ShaderProgram sh = use(0);
         sh.getUniformOrDefault("Mode").set(3.0F);
         sh.getUniformOrDefault("Time").set(time);
         sh.getUniformOrDefault("SkyMix").set(SupernovaEfectos.skyMix);
         sh.getUniformOrDefault("SkyBright").set(SupernovaEfectos.skyBright);
         sh.getUniformOrDefault("SkyDark").set(SupernovaEfectos.skyDark);
         sh.getUniformOrDefault("Intensity").set(SupernovaEfectos.dia);
         sh.getUniformOrDefault("Charge").set(SupernovaEfectos.naranja);
         sh.getUniformOrDefault("SphereCenter").set(SupernovaEfectos.fogOutR, SupernovaEfectos.fogOutG, SupernovaEfectos.fogOutB);
         sh.getUniformOrDefault("Aparece").set(SupernovaEfectos.aparece);
         sh.getUniformOrDefault("Apoc").set(SupernovaEfectos.apoc);
         sh.getUniformOrDefault("CamY").set((float)camY);
         sh.getUniformOrDefault("StarDirW").set(SupernovaEfectos.starX, SupernovaEfectos.starY, SupernovaEfectos.starZ);
         RenderSystem.disableCull();
         depth(true);
         MinecraftClient mc = MinecraftClient.getInstance();
         boolean bajo = fabisafio.cliente.CieloReducido.empezar(mc);
         try {
            drawSphere(view, far * 0.7F, true);
         } finally {
            if (bajo) {
               fabisafio.cliente.CieloReducido.terminar(mc, proj, fabisafio.cliente.CieloReducido.zCielo(mc));
            }
         }
      }
   }

   private static final Vector3f EJE_X = new Vector3f(1.0F, 0.0F, 0.0F);
   private static final Vector3f EJE_Y = new Vector3f(0.0F, 1.0F, 0.0F);

   /** Calidad mínima: una esfera con textura que late y su resplandor; al estallar, una esfera transparente que crece y un anillo. */
   private static void dibujarMinima(List<SupernovaState> list, Vec3d cam, Matrix4f view, float far, float now) {
      fabisafio.cliente.Minima.colores(false);
      boolean mul = SupernovaEfectos.mulR < 0.999F || SupernovaEfectos.mulG < 0.999F || SupernovaEfectos.mulB < 0.999F;
      boolean add = SupernovaEfectos.addR + SupernovaEfectos.addG + SupernovaEfectos.addB > 0.003F;
      if (mul) {
         fabisafio.cliente.Minima.plano(MathHelper.clamp(SupernovaEfectos.mulR, 0.0F, 1.0F), MathHelper.clamp(SupernovaEfectos.mulG, 0.0F, 1.0F),
            MathHelper.clamp(SupernovaEfectos.mulB, 0.0F, 1.0F), 1.0F, 2);
      }

      if (add) {
         fabisafio.cliente.Minima.plano(MathHelper.clamp(SupernovaEfectos.addR, 0.0F, 1.0F), MathHelper.clamp(SupernovaEfectos.addG, 0.0F, 1.0F),
            MathHelper.clamp(SupernovaEfectos.addB, 0.0F, 1.0F), 1.0F, 1);
      }

      if (SupernovaEfectos.skyMix > 0.002F) {
         float[] hor = {SupernovaEfectos.fogOutR, SupernovaEfectos.fogOutG, SupernovaEfectos.fogOutB};
         float[] alto = {hor[0] * 0.55F, hor[1] * 0.55F, hor[2] * 0.55F};
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(false);
         fabisafio.cliente.Minima.colores(false);
         Matrix4fStack mv = RenderSystem.getModelViewStack();
         mv.pushMatrix();
         mv.mul(view);
         RenderSystem.applyModelViewMatrix();
         try {
            fabisafio.cliente.Minima.cielo(far * 0.3F, alto, hor, MathHelper.clamp(SupernovaEfectos.skyMix, 0.0F, 1.0F) * 0.9F);
         } finally {
            mv.popMatrix();
            RenderSystem.applyModelViewMatrix();
         }
      }

      for (SupernovaState n : list) {
         minimaSupernova(n, cam, view, far, now);
      }

      if (SupernovaEfectos.flash > 0.003F) {
         fabisafio.cliente.Minima.plano(1.0F, 0.98F, 1.0F, Math.min(1.0F, SupernovaEfectos.flash * 1.15F), 0);
      }

      if (SupernovaEfectos.inside > 0.003F) {
         fabisafio.cliente.Minima.plano(1.0F, 0.7F, 0.85F, 0.62F * SupernovaEfectos.inside, 0);
      }
   }

   private static void minimaSupernova(SupernovaState n, Vec3d cam, Matrix4f view, float far, float now) {
      float fade = n.fade(now);
      if (fade <= 0.002F) {
         return;
      }

      float time = n.age(now) / 20.0F;
      Vec3d c = n.center();
      Vector3f cv = view.transformPosition(new Vector3f((float)(c.x - cam.x), (float)(c.y - cam.y), (float)(c.z - cam.z)));
      float dist = cv.length();
      if (dist < 0.001F) {
         return;
      }

      float maxD = far * 0.4F;
      float scale = dist > maxD ? maxD / dist : 1.0F;
      Vector3f cs = new Vector3f(cv).mul(scale);
      float dS = dist * scale;
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      if (!n.isBlasting(now)) {
         float charge = n.charge(now);
         float R = n.starRadius(now) * n.breath(now) * scale;
         if (dS > R * 1.02F) {
            fabisafio.cliente.Minima.textura(fabisafio.cliente.Minima.ESTRELLA, false);
            Matrix4fStack mv = RenderSystem.getModelViewStack();
            mv.pushMatrix();
            mv.translate(cs.x, cs.y, cs.z);
            mv.mul(view);
            RenderSystem.applyModelViewMatrix();
            try {
               fabisafio.cliente.Minima.esferaTextura(0.0F, 0.0F, 0.0F, R, 12, time * 0.01F, 1.0F, 1.0F - 0.25F * charge, 1.0F - 0.55F * charge, fade);
            } finally {
               mv.popMatrix();
               RenderSystem.applyModelViewMatrix();
            }
         }

         fabisafio.cliente.Minima.colores(true);
         fabisafio.cliente.Minima.disco(cs.x, cs.y, cs.z, R * 3.2F, EJE_X, EJE_Y, 1.0F, 0.62F, 0.22F, 0.55F * fade, true);
      } else {
         float bt = n.blastTicks(now);
         float R = n.radius(now) * scale;
         if (dS > R * 1.02F) {
            fabisafio.cliente.Minima.colores(false);
            fabisafio.cliente.Minima.esferaColor(cs.x, cs.y, cs.z, R, 12, 1.0F, 0.7F, 0.28F, 0.42F * fade);
            float ang = n.id * 2.39996F + bt / 20.0F * 0.2F;
            Matrix4f giro = new Matrix4f().rotateY(ang).rotateX(1.1F);
            Vector3f e1 = view.transformDirection(giro.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)));
            Vector3f e2 = view.transformDirection(giro.transformDirection(new Vector3f(0.0F, 0.0F, 1.0F)));
            fabisafio.cliente.Minima.colores(true);
            fabisafio.cliente.Minima.anillo(cs.x, cs.y, cs.z, e1, e2, R * 0.96F, R * 1.02F, 48, 1.0F, 0.95F, 0.82F, 0.9F * fade);
         }

         fabisafio.cliente.Minima.colores(true);
         float glow = MathHelper.lerp(SupernovaState.smooth((bt - 60.0F) / 240.0F), R * 0.6F, Math.min(dS * 0.6F, R * 1.2F));
         fabisafio.cliente.Minima.disco(cs.x, cs.y, cs.z, Math.max(glow, scale), EJE_X, EJE_Y, 1.0F, 0.85F, 0.55F, 0.7F * fade, true);
      }
   }

   private static void drawSupernova(SupernovaState n, Vec3d cam, Matrix4f view, float far, float now) {
      float fade = n.fade(now);
      if (!(fade <= 0.002F)) {
         float time = n.age(now) / 20.0F;
         Vec3d c = n.center();
         Vector3f cv = view.transformPosition(
            new Vector3f((float)(c.x - cam.x), (float)(c.y - cam.y), (float)(c.z - cam.z))
         );
         float dist = cv.length();
         if (!(dist < 0.001F)) {
            float maxD = far * 0.4F;
            float scale = dist > maxD ? maxD / dist : 1.0F;
            Vector3f cs = new Vector3f(cv).mul(scale);
            float dS = dist * scale;
            Vec3d toCam = cam.subtract(c);
            Vec3d vd = toCam.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : toCam.normalize();
            Matrix4f sphereM = new Matrix4f().translation(cs).mul(view);
            if (!n.isBlasting(now)) {
               float charge = n.charge(now);
               float R = n.starRadius(now) * n.breath(now) * scale;
               if (dS > R * 1.02F) {
                  ShaderProgram sh = use(0);
                  setSphere(sh, 0.0F, time, charge, 0.0F, fade, cs, vd);
                  sh.getUniformOrDefault("SkyBright").set(n.activation(now));
                  if (dbgNoCull) {
                     RenderSystem.disableCull();
                  } else {
                     RenderSystem.enableCull();
                  }

                  depth(true);
                  drawSphere(sphereM, R, dbgFlip);
               }

               float gasR = R * 1.9F;
               if (dS > gasR * 1.02F) {
                  ShaderProgram gs = use(1);
                  setSphere(gs, 9.0F, time, charge, 0.0F, fade, cs, vd);
                  gs.getUniformOrDefault("Radius").set(R);
                  gs.getUniformOrDefault("Intensity").set(1.0F);
                  gs.getUniformOrDefault("SkyBright").set(n.activation(now));
                  RenderSystem.enableCull();
                  depth(true);
                  drawSphere(sphereM, gasR, false);
               }

               float k = SupernovaState.smooth(charge);
               float size = MathHelper.lerp(k, R * 4.4F, R * 1.8F);
               size = Math.max(size, dS * 0.22F);
               ShaderProgram sh = use(1);
               setSphere(sh, 4.0F, time, charge, 0.0F, fade, cs, vd);
               sh.getUniformOrDefault("Intensity").set(0.8F + 0.35F * charge);
               sh.getUniformOrDefault("SkyBright").set(n.activation(now));
               sh.getUniformOrDefault("Radius").set(MathHelper.clamp(R / size, 0.08F, 0.8F));
               RenderSystem.disableCull();
               depth(true);
               billboard(cs, size);
               float dk = SupernovaState.smooth(MathHelper.clamp((charge - 0.35F) / 0.65F, 0.0F, 1.0F));
               if (dk > 0.02F && dS > R * 1.02F) {
                  ShaderProgram fd = use(1);
                  setSphere(fd, 15.0F, time, dk, 0.0F, fade, cs, vd);
                  fd.getUniformOrDefault("Intensity").set(0.95F * dk * dk);
                  RenderSystem.disableCull();
                  depth(true);
                  billboard(cs, MathHelper.lerp(dk, R * 6.0F, R * 1.35F));
               }
            } else {
               float bt = n.blastTicks(now);
               float expl = SupernovaState.sat(bt / 30.0F);
               float rReal = n.radius(now) * 1.0F;
               float R = rReal * scale;
               if (dS > R * 1.02F) {
                  ShaderProgram sh = use(0);
                  setSphere(sh, 2.0F, time, 1.0F, expl, fade, cs, vd);
                  if (dbgNoCull) {
                     RenderSystem.disableCull();
                  } else {
                     RenderSystem.enableCull();
                  }

                  depth(true);
                  drawSphere(sphereM, R, dbgFlip);
                  float shellR = R * 1.12F;
                  sh = use(1);
                  setSphere(sh, 7.0F, time, 1.0F, expl, fade, cs, vd);
                  sh.getUniformOrDefault("Radius").set(R);
                  sh.getUniformOrDefault("Intensity").set(SupernovaState.smooth(bt / 20.0F));
                  RenderSystem.enableCull();
                  depth(true);
                  drawSphere(sphereM, shellR, dS < shellR);
               }

               float jetI = SupernovaState.smooth(bt / 40.0F) * 1.0F;
               if (jetI > 0.002F) {
                  float secs = bt / 20.0F;
                  float ang = n.id * 2.39996F + secs * 0.32F;
                  float tilt = (42.0F + 12.0F * MathHelper.sin(secs * 0.45F)) * (float) (Math.PI / 180.0);
                  Vector3f axisW = new Vector3f(
                     MathHelper.sin(tilt) * MathHelper.cos(ang),
                     MathHelper.cos(tilt),
                     MathHelper.sin(tilt) * MathHelper.sin(ang)
                  );
                  Vector3f axis = view.transformDirection(axisW).normalize();
                  float len = Math.min(Math.max(R * 3.0F, 40.0F * scale), far * 0.55F);
                  float width = Math.max(R * 0.9F, 8.0F * scale);
                  ShaderProgram sh = use(1);
                  setSphere(sh, 5.0F, time, 1.0F, expl, fade, cs, vd);
                  sh.getUniformOrDefault("Intensity").set(jetI);
                  RenderSystem.disableCull();
                  depth(true);
                  beam(cs, axis, len, width);
               }

               float big = 1.0F - SupernovaState.smooth((bt - 120.0F) / 270.0F);
               float size = Math.max(MathHelper.lerp(big, R * 0.45F, Math.min(dS * 0.75F, R * 1.5F)), 1.0F * scale);
               ShaderProgram sh = use(1);
               setSphere(sh, 4.0F, time, 1.0F, 1.0F, fade, cs, vd);
               sh.getUniformOrDefault("Intensity").set(0.25F + 0.6F * big);
               RenderSystem.disableCull();
               depth(true);
               billboard(cs, size);
               float flDisco = 1.0F - SupernovaState.smooth((bt - 120.0F) / 210.0F);
               if (flDisco > 0.01F && dS > R * 1.02F) {
                  ShaderProgram fd = use(1);
                  setSphere(fd, 15.0F, time, 1.0F, 1.0F, fade, cs, vd);
                  fd.getUniformOrDefault("Intensity").set(flDisco);
                  RenderSystem.disableCull();
                  depth(true);
                  billboard(cs, R * 1.6F);
               }

               ShaderProgram ls = use(1);
               setSphere(ls, 11.0F, time, 1.0F, 1.0F, fade, cs, vd);
               ls.getUniformOrDefault("Intensity").set(0.55F);
               RenderSystem.disableCull();
               depth(true);
               streak(cs, dS * 2.2F, Math.max(dS * 0.006F, 0.02F));
            }
         }
      }
   }

   private static void setSphere(ShaderProgram sh, float mode, float time, float charge, float expl, float fade, Vector3f center, Vec3d viewDirW) {
      sh.getUniformOrDefault("Mode").set(mode);
      sh.getUniformOrDefault("Time").set(time);
      sh.getUniformOrDefault("Charge").set(charge);
      sh.getUniformOrDefault("Expl").set(expl);
      sh.getUniformOrDefault("Fade").set(fade);
      sh.getUniformOrDefault("SphereCenter").set(center.x(), center.y(), center.z());
      sh.getUniformOrDefault("ViewDirW").set((float)viewDirW.x, (float)viewDirW.y, (float)viewDirW.z);
   }

   private static int copiarProfundidad(MinecraftClient mc) {
      Framebuffer main = mc.getFramebuffer();
      if (profCopia == null) {
         profCopia = new SimpleFramebuffer(main.textureWidth, main.textureHeight, true, MinecraftClient.IS_SYSTEM_MAC);
      } else if (profCopia.textureWidth != main.textureWidth || profCopia.textureHeight != main.textureHeight) {
         profCopia.resize(main.textureWidth, main.textureHeight, MinecraftClient.IS_SYSTEM_MAC);
      }

      profCopia.copyDepthFrom(main);
      main.beginWrite(true);
      return profCopia.getDepthAttachment();
   }

   private static void godRays(Matrix4f proj, Matrix4f view) {
      if (!SupernovaEfectos.luces.isEmpty()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         float asp = mc.getWindow().getFramebufferWidth() / Math.max(1.0F, mc.getWindow().getFramebufferHeight());
         int prof = -1;
         int dibujadas = 0;
         List<float[]> luces = new ArrayList<>(SupernovaEfectos.luces);
         luces.sort((p, q) -> Float.compare(q[3], p[3]));

         for (float[] l : luces) {
            if (dibujadas >= (fabisafio.cliente.Opciones.base() >= 2 ? 6 : (fabisafio.cliente.Opciones.base() == 1 ? 4 : 3))) {
               break;
            }

            float inten = l[3];
            if (!(inten <= 0.01F)) {
               Vector3f v = view.transformDirection(new Vector3f(l[0], l[1], l[2]));
               float len = v.length();
               if (!(len < 1.0E-4F)) {
                  float frente = -v.z() / len;
                  if (!(frente <= 0.02F)) {
                     Vector4f clip = proj.transform(new Vector4f(v.x(), v.y(), v.z(), 1.0F));
                     if (!(clip.w() <= 1.0E-4F)) {
                        float uvx = clip.x() / clip.w() * 0.5F + 0.5F;
                        float uvy = clip.y() / clip.w() * 0.5F + 0.5F;
                        if (prof < 0) {
                           prof = copiarProfundidad(mc);
                        }

                        ShaderProgram sh = use(1);
                        sh.getUniformOrDefault("Mode").set(14.0F);
                        sh.getUniformOrDefault("SphereCenter").set(uvx, uvy, asp);
                        sh.getUniformOrDefault("Intensity").set(inten * SupernovaState.smooth(frente / 0.35F));
                        sh.getUniformOrDefault("Charge").set(l[4]);
                        sh.getUniformOrDefault("Fade").set(1.0F);
                        sh.addSampler("DepthSampler", prof);
                        fullscreen(proj, 1.0F, 1.0F, 1.0F, 1.0F);
                        dibujadas++;
                     }
                  }
               }
            }
         }
      }
   }

   private static void overlays(Matrix4f proj, Matrix4f view) {
      if (rayNear > 0.01F) {
         ShaderProgram sh = use(1);
         sh.getUniformOrDefault("Mode").set(6.0F);
         fullscreen(proj, 0.55F, 0.5F, 0.95F, 0.2F * Math.min(1.0F, rayNear));
      }

      if (SupernovaEfectos.flash > 0.003F) {
         ShaderProgram sh = use(1);
         sh.getUniformOrDefault("Mode").set(16.0F);
         sh.addSampler("DepthSampler", copiarProfundidad(MinecraftClient.getInstance()));
         float f = SupernovaEfectos.flash;
         fullscreen(proj, 1.0F, 0.98F, 1.0F, Math.min(1.0F, f * 1.15F));
      }

      if (SupernovaEfectos.inside > 0.003F) {
         ShaderProgram sh = use(0);
         sh.getUniformOrDefault("Mode").set(6.0F);
         fullscreen(proj, 1.0F, 0.7F, 0.85F, 0.62F * SupernovaEfectos.inside);
         sh = use(1);
         sh.getUniformOrDefault("Mode").set(6.0F);
         fullscreen(proj, 0.45F, 0.95F, 0.9F, 0.18F * SupernovaEfectos.inside);
      }
   }

   private static void fullscreen(Matrix4f proj, float r, float g, float b, float a) {
      r = MathHelper.clamp(r, 0.0F, 1.0F);
      g = MathHelper.clamp(g, 0.0F, 1.0F);
      b = MathHelper.clamp(b, 0.0F, 1.0F);
      a = MathHelper.clamp(a, 0.0F, 1.0F);
      RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorter.BY_Z);
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bb.vertex(-1.0F, -1.0F, 0.0F).color(r, g, b, a).texture(0.0F, 0.0F);
      bb.vertex(1.0F, -1.0F, 0.0F).color(r, g, b, a).texture(1.0F, 0.0F);
      bb.vertex(1.0F, 1.0F, 0.0F).color(r, g, b, a).texture(1.0F, 1.0F);
      bb.vertex(-1.0F, 1.0F, 0.0F).color(r, g, b, a).texture(0.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
      RenderSystem.setProjectionMatrix(proj, VertexSorter.BY_DISTANCE);
   }

   private static void streak(Vector3f c, float halfW, float halfH) {
      BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bb.vertex(c.x() - halfW, c.y() - halfH, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 0.0F);
      bb.vertex(c.x() + halfW, c.y() - halfH, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 0.0F);
      bb.vertex(c.x() + halfW, c.y() + halfH, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 1.0F);
      bb.vertex(c.x() - halfW, c.y() + halfH, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
   }

   private static void billboard(Vector3f c, float h) {
      BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bb.vertex(c.x() - h, c.y() - h, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 0.0F);
      bb.vertex(c.x() + h, c.y() - h, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 0.0F);
      bb.vertex(c.x() + h, c.y() + h, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 1.0F);
      bb.vertex(c.x() - h, c.y() + h, c.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
   }

   private static void beam(Vector3f c, Vector3f axis, float len, float width) {
      Vector3f side = new Vector3f(axis).cross(c);
      if (side.lengthSquared() < 1.0E-6F) {
         side = new Vector3f(axis).cross(0.0F, 1.0F, 0.0F);
      }

      if (side.lengthSquared() < 1.0E-6F) {
         side = new Vector3f(1.0F, 0.0F, 0.0F);
      }

      side.normalize().mul(width);
      Vector3f a = new Vector3f(axis).mul(len);
      Vector3f p0 = new Vector3f(c).sub(a);
      Vector3f p1 = new Vector3f(c).add(a);
      BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bb.vertex(p0.x() - side.x(), p0.y() - side.y(), p0.z() - side.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 0.0F);
      bb.vertex(p1.x() - side.x(), p1.y() - side.y(), p1.z() - side.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 0.0F);
      bb.vertex(p1.x() + side.x(), p1.y() + side.y(), p1.z() + side.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(1.0F, 1.0F);
      bb.vertex(p0.x() + side.x(), p0.y() + side.y(), p0.z() + side.z()).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
   }

   private static void drawSphere(Matrix4f m, float r, boolean inside) {
      BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      // la esfera de menos cuadros en calidad baja/media: se ve igual porque el detalle lo pone el shader
      int lat = fabisafio.cliente.Opciones.base() >= 2 ? 40 : (fabisafio.cliente.Opciones.base() == 1 ? 32 : 24);
      int lon = lat * 2;

      for (int i = 0; i < lat; i++) {
         float a0 = (float) Math.PI * i / lat;
         float a1 = (float) Math.PI * (i + 1) / lat;

         for (int j = 0; j < lon; j++) {
            float b0 = (float) (Math.PI * 2) * j / lon;
            float b1 = (float) (Math.PI * 2) * (j + 1) / lon;
            if (inside) {
               vert(bb, m, r, a0, b0);
               vert(bb, m, r, a1, b0);
               vert(bb, m, r, a1, b1);
               vert(bb, m, r, a0, b1);
            } else {
               vert(bb, m, r, a0, b0);
               vert(bb, m, r, a0, b1);
               vert(bb, m, r, a1, b1);
               vert(bb, m, r, a1, b0);
            }
         }
      }

      BufferRenderer.drawWithGlobalProgram(bb.end());
   }

   private static void vert(BufferBuilder bb, Matrix4f m, float r, float a, float b) {
      float nx = MathHelper.sin(a) * MathHelper.cos(b);
      float ny = MathHelper.cos(a);
      float nz = MathHelper.sin(a) * MathHelper.sin(b);
      bb.vertex(m, nx * r, ny * r, nz * r)
         .color(nx * 0.5F + 0.5F, ny * 0.5F + 0.5F, nz * 0.5F + 0.5F, 1.0F)
         .texture(b / (float) (Math.PI * 2), a / (float) Math.PI);
   }
}

