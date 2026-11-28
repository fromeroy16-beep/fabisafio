package fabisafio.cliente.pilar;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BackgroundRenderer;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.VertexConsumerProvider;
import fabisafio.pilar.PilarBE;
import fabisafio.pilar.PilarBloque;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/** Animación de "misión completada" del pilar (portada del prototipo). */
public final class PilarEfecto {
   public static final float RADIO = 8.0F;
   public static final double VISIBLE = 30.0;
   private static final double VISIBLE_FIN = 32.0;
   private static final float ALTURA_ESFERA = 2.0F;
   private static final float TICKS = 20.0F;
   private static ShaderProgram shaderRueda;
   private static ShaderProgram shaderCielo;
   private static final float[][] ESTRELLAS = new float[9][8];
   private static final Map<BlockPos, PilarEfecto.Act> ACTIVOS;

   private PilarEfecto() {
   }

   public static void shaderRueda(ShaderProgram s) {
      shaderRueda = s;
   }

   public static void shaderCielo(ShaderProgram s) {
      shaderCielo = s;
   }

   private static void activar(PilarBE be) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null && be.getWorld() == mc.world) {
         long ahora = mc.world.getTime();
         if (ahora - be.inicio >= -80L && ahora - be.inicio < 216L) {
            BlockPos pos = be.getPos().toImmutable();
            PilarEfecto.Act a = ACTIVOS.get(pos);
            if (a == null || a.inicio != be.inicio) {
               ACTIVOS.put(pos, new PilarEfecto.Act(mc.world.getRegistryKey().getValue().toString(), pos, be.inicio));
            }
         }
      }
   }

   private static float suave(float x) {
      x = MathHelper.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float lin(float x, float a, float b) {
      return MathHelper.clamp((x - a) / (b - a), 0.0F, 1.0F);
   }

   private static float cerca(Vec3d cam, BlockPos p) {
      double dx = cam.x - (p.getX() + 0.5);
      double dy = cam.y - (p.getY() + 1.0);
      double dz = cam.z - (p.getZ() + 0.5);
      double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (d <= 30.0) {
         return 1.0F;
      } else {
         return d >= 32.0 ? 0.0F : 1.0F - suave((float)((d - 30.0) / 2.0));
      }
   }

   private static float negro(float s) {
      return suave(lin(s, 2.62F, 3.12F)) * (1.0F - suave(lin(s, 6.7F, 7.38F)));
   }

   private static float estrellas(float s) {
      return suave(lin(s, 2.8F, 3.5F)) * (1.0F - suave(lin(s, 6.6F, 7.2F)));
   }

   private static float espacio(Vec3d cam, String dim, long ahora, float pt) {
      float m = 0.0F;

      for (PilarEfecto.Act a : ACTIVOS.values()) {
         if (a.dim.equals(dim)) {
            float t = (float)(ahora - a.inicio) + pt;
            if (!(t < 0.0F) && !(t > 216.0F)) {
               m = Math.max(m, negro(t / 20.0F) * cerca(cam, a.pos));
            }
         }
      }

      return m;
   }

   private static float estrellasMax(Vec3d cam, String dim, long ahora, float pt) {
      float m = 0.0F;

      for (PilarEfecto.Act a : ACTIVOS.values()) {
         if (a.dim.equals(dim)) {
            float t = (float)(ahora - a.inicio) + pt;
            if (t >= 0.0F && t <= 216.0F) {
               m = Math.max(m, estrellas(t / 20.0F) * cerca(cam, a.pos));
            }
         }
      }

      return m;
   }

   public static void alDibujarMundo(WorldRenderContext e) {
      {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null) {
            for (PilarBE be : PilarBE.CLIENTES) {
               if (be.getWorld() == mc.world) {
                  activar(be);
               }
            }

            if (!ACTIVOS.isEmpty()) {
               CameraSubmersionType dentro = e.camera().getSubmersionType();
               if (dentro != CameraSubmersionType.LAVA && dentro != CameraSubmersionType.POWDER_SNOW) {
                  long ahora = mc.world.getTime();
                  String dim = mc.world.getRegistryKey().getValue().toString();
                  float pt = e.tickCounter().getTickDelta(false);
                  Camera camara = e.camera();
                  Vec3d cam = camara.getPos();
                  Iterator<PilarEfecto.Act> it = ACTIVOS.values().iterator();

                  while (it.hasNext()) {
                     if (ahora - it.next().inicio > 218L) {
                        it.remove();
                     }
                  }

                  float sky = espacio(cam, dim, ahora, pt);
                  float estr = estrellasMax(cam, dim, ahora, pt);
                  List<PilarEfecto.Act> visibles = new ArrayList<>();

                  for (PilarEfecto.Act a : ACTIVOS.values()) {
                     float t = (float)(ahora - a.inicio) + pt;
                     if (a.dim.equals(dim) && t >= 0.0F && t <= 216.0F && cerca(cam, a.pos) > 0.0F) {
                        visibles.add(a);
                     }
                  }

                  if (!(sky <= 0.001F) || !visibles.isEmpty()) {
                     Matrix4f vista = new Matrix4f()
                        .rotateX(camara.getPitch() * (float) (Math.PI / 180.0))
                        .rotateY((camara.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
                     float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
                     Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
                     VertexSorter ordenAntes = RenderSystem.getVertexSorting();
                     Matrix4fStack mv = RenderSystem.getModelViewStack();
                     mc.getFramebuffer().beginWrite(true);
                     RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
                     mv.pushMatrix();
                     mv.identity();
                     mv.mul(vista);
                     RenderSystem.applyModelViewMatrix();
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.depthMask(false);
                     RenderSystem.disableCull();

                     try {
                        float seg = (float)(System.nanoTime() % 100000000000000L) / 1.0E9F;
                        boolean espacioVisible = sky > 0.02F && shaderCielo != null;
                        if (espacioVisible) {
                           RenderSystem.enableDepthTest();
                           RenderSystem.depthFunc(519);
                           RenderSystem.depthMask(true);
                           ShaderProgram sh = shaderCielo;
                           sh.getUniformOrDefault("Tiempo").set(seg);
                           sh.getUniformOrDefault("Espacio").set(sky);
                           sh.getUniformOrDefault("Estrellas").set(estr);
                           RenderSystem.setShader(() -> sh);
                           cubo(lejos * 0.4F);
                           RenderSystem.depthMask(false);
                           RenderSystem.disableDepthTest();
                           RenderSystem.disableBlend();
                           RenderSystem.enableCull();
                           RenderSystem.enableDepthTest();
                           RenderSystem.depthFunc(515);
                           RenderSystem.depthMask(true);

                           for (PilarEfecto.Act a : visibles) {
                              volverADibujarPilar(a, cam, mc);
                           }

                           volverADibujarJugadores(visibles, cam, camara, pt, mc);
                           RenderSystem.depthMask(false);
                           RenderSystem.enableBlend();
                           RenderSystem.defaultBlendFunc();
                           RenderSystem.disableCull();
                        }

                        RenderSystem.enableDepthTest();
                        RenderSystem.depthFunc(515);
                        if (shaderRueda != null) {
                           ShaderProgram sh = shaderRueda;
                           sh.getUniformOrDefault("Tiempo").set(seg);
                           RenderSystem.setShader(() -> sh);

                           for (PilarEfecto.Act a : visibles) {
                              dibujarPilar(sh, a, ahora, pt, cam, camara, mc);
                           }
                        }
                     } finally {
                        RenderSystem.enableDepthTest();
                        RenderSystem.depthFunc(515);
                        RenderSystem.enableCull();
                        RenderSystem.depthMask(true);
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                        mv.popMatrix();
                        RenderSystem.applyModelViewMatrix();
                        RenderSystem.setProjectionMatrix(proyeccionAntes, ordenAntes);
                     }
                  }
               }
            }
         }
      }
   }

   private static void volverADibujarPilar(PilarEfecto.Act a, Vec3d cam, MinecraftClient mc) {
      BackgroundRenderer.clearFog();
      VertexConsumerProvider.Immediate fuente = mc.getBufferBuilders().getEntityVertexConsumers();
      MatrixStack ps = new MatrixStack();

      for (int k = 0; k < 2; k++) {
         BlockPos p = a.pos.up(k);
         BlockState st = mc.world.getBlockState(p);
         if (st.getBlock() instanceof PilarBloque) {
            ps.push();
            ps.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
            mc.getBlockRenderManager().renderBlockAsEntity(st, ps, fuente, 15728880, OverlayTexture.DEFAULT_UV);
            ps.pop();
         }
      }

      fuente.draw();
   }

   private static void volverADibujarJugadores(List<PilarEfecto.Act> visibles, Vec3d cam, Camera camara, float pt, MinecraftClient mc) {
      EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
      VertexConsumerProvider.Immediate fuente = mc.getBufferBuilders().getEntityVertexConsumers();
      MatrixStack ps = new MatrixStack();
      BackgroundRenderer.clearFog();

      for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
         if (p != camara.getFocusedEntity() || camara.isThirdPerson()) {
            boolean dentro = false;

            for (PilarEfecto.Act a : visibles) {
               double dx = p.getX() - (a.pos.getX() + 0.5);
               double dz = p.getZ() - (a.pos.getZ() + 0.5);
               if (dx * dx + dz * dz <= 1156.0 && Math.abs(p.getY() - a.pos.getY()) <= 80.0) {
                  dentro = true;
                  break;
               }
            }

            if (dentro) {
               double x = MathHelper.lerp(pt, p.lastRenderX, p.getX()) - cam.x;
               double y = MathHelper.lerp(pt, p.lastRenderY, p.getY()) - cam.y;
               double z = MathHelper.lerp(pt, p.lastRenderZ, p.getZ()) - cam.z;
               float giro = MathHelper.lerp(pt, p.prevYaw, p.getYaw());
               d.render(p, x, y, z, giro, pt, ps, fuente, 15728880);
            }
         }
      }

      fuente.draw();
   }

   private static float tamEsfera(float s) {
      if (s < 4.1F) {
         return 0.0F;
      }

      float base = 0.2F + 0.16F * suave(lin(s, 4.1F, 4.5F));
      float k = lin(s, 6.05F, 6.4F);
      float crece = suave(k);
      float rebote = k < 1.0F ? 0.18F * MathHelper.sin(k * 3.1416F) : 0.0F;
      float t = base + (0.92F - base) * crece;
      return t * (1.0F + rebote) * (1.0F - 0.25F * suave(lin(s, 9.0F, 9.6F)));
   }

   private static void dibujarPilar(ShaderProgram sh, PilarEfecto.Act a, long ahora, float pt, Vec3d cam, Camera camara, MinecraftClient mc) {
      float t = (float)(ahora - a.inicio) + pt;
      float s = t / 20.0F;
      float vis = cerca(cam, a.pos);
      double cx = a.pos.getX() + 0.5;
      double cz = a.pos.getZ() + 0.5;
      double base = a.pos.getY();
      Direction fr = Direction.NORTH;
      BlockState st = mc.world.getBlockState(a.pos);
      if (st.getBlock() instanceof PilarBloque) {
         fr = (Direction)st.get(PilarBloque.FACING);
      }

      float fx = fr.getOffsetX();
      float fz = fr.getOffsetZ();
      float expansion = lin(s, 0.0F, 1.5F);
      float crece = 1.0F - (1.0F - expansion) * (1.0F - expansion);
      float brillo = 0.5F;
      float[] viva = new float[8];
      float finRueda = 0.0F;

      for (int k = 0; k < 8; k++) {
         viva[k] = 1.0F - suave(lin(s, 4.6F + 0.15F * k, 4.6F + 0.15F * k + 0.8F));
         finRueda = Math.max(finRueda, viva[k]);
      }

      if (crece > 0.002F && finRueda > 0.002F) {
         sh.getUniformOrDefault("Modo").set(0.0F);
         sh.getUniformOrDefault("Rueda").setAndFlip(brillo, 0.62F * vis, crece, 0.0F);
         sh.getUniformOrDefault("Aux").setAndFlip(0.0F, 0.0F, 0.0F, 0.0F);
         sh.getUniformOrDefault("Vivas0").setAndFlip(viva[0], viva[1], viva[2], viva[3]);
         sh.getUniformOrDefault("Vivas1").setAndFlip(viva[4], viva[5], viva[6], viva[7]);
         plano(cam, cx, base + 0.02, cz, 9.28F, 1.16F, fx, fz, 1.0F);
      }

      float aro = suave(lin(s, 4.6F, 5.2F)) * (1.0F - suave(lin(s, 7.7F, 7.85F))) * vis;
      if (aro > 0.002F) {
         sh.getUniformOrDefault("Modo").set(2.0F);
         sh.getUniformOrDefault("Rueda").setAndFlip(1.0F, 1.0F, 1.0F, 0.0F);
         sh.getUniformOrDefault("Aux").setAndFlip(0.0F, 0.0F, aro, 0.0F);
         plano(cam, cx, base + 0.03, cz, 2.0F, 0.25F, fx, fz, 1.0F);
      }

      float onda = lin(s, 7.7F, 8.5F);
      if (onda > 0.0F && onda < 1.0F) {
         float sal = 1.0F - (1.0F - onda) * (1.0F - onda);
         sh.getUniformOrDefault("Modo").set(3.0F);
         sh.getUniformOrDefault("Rueda").setAndFlip(1.0F, 1.0F, 1.0F, 0.0F);
         sh.getUniformOrDefault("Aux").setAndFlip(0.16F + 0.97F * sal, (float)Math.pow(1.0F - onda, 1.2F) * vis, 0.0F, 0.0F);
         plano(cam, cx, base + 0.03, cz, 11.0F, 1.375F, fx, fz, 1.0F);
      }

      float dt = a.ultimoT < 0.0F ? 0.0F : Math.max(0.0F, Math.min(0.1F, s - a.ultimoT));
      a.ultimoT = s;
      float tasa = !(s < 4.1F) && !(s > 6.9F) ? 22.0F + 80.0F * suave(lin(s, 4.6F, 6.4F)) : 0.0F;
      a.resto += tasa * dt;

      while (a.resto >= 1.0F && a.chispas.size() < 260) {
         a.resto--;
         Random r = a.rnd;
         int k0 = r.nextInt(8);
         int sector = -1;
         int q = 0;

         while (true) {
            if (q < 8) {
               int kk = k0 + q & 7;
               if (!(viva[kk] > 0.04F)) {
                  q++;
                  continue;
               }

               sector = kk;
            }

            double ang;
            double rad;
            if (sector >= 0) {
               rad = Math.sqrt(r.nextDouble()) * 8.0 * viva[sector] * 0.95;
               ang = (sector + 0.1 + r.nextDouble() * 0.8) / 8.0 * Math.PI * 2.0;
            } else {
               rad = 0.5 + r.nextDouble() * 1.2;
               ang = r.nextDouble() * Math.PI * 2.0;
            }

            float rx = fz;
            float rz = -fx;
            double ex = Math.cos(ang) * fx + Math.sin(ang) * rx;
            double ez = Math.cos(ang) * fz + Math.sin(ang) * rz;
            PilarEfecto.Chispa c = new PilarEfecto.Chispa();
            c.x = cx + ex * rad;
            c.z = cz + ez * rad;
            c.y = base + 0.05 + r.nextDouble() * 1.4;
            double haciaX = cx - c.x;
            double haciaZ = cz - c.z;
            double dist = Math.max(0.5, Math.sqrt(haciaX * haciaX + haciaZ * haciaZ));
            double pull = 0.25 + r.nextDouble() * 0.5;
            c.vx = haciaX / dist * pull - haciaZ / dist * 0.3;
            c.vz = haciaZ / dist * pull + haciaX / dist * 0.3;
            c.vy = 0.45 + r.nextDouble() * 0.9;
            c.vida = 1.1F + r.nextFloat() * 1.1F;
            c.tam = 0.05F + r.nextFloat() * 0.05F;
            c.fase = r.nextFloat() * 6.28F;
            float h = r.nextFloat();
            if (h < 0.55F) {
               c.r = 1.0F;
               c.g = 1.0F;
               c.b = 1.0F;
            } else if (h < 0.72F) {
               c.r = 0.62F;
               c.g = 1.0F;
               c.b = 0.98F;
            } else if (h < 0.86F) {
               c.r = 1.0F;
               c.g = 0.95F;
               c.b = 0.62F;
            } else {
               c.r = 1.0F;
               c.g = 0.72F;
               c.b = 0.95F;
            }

            a.chispas.add(c);
            break;
         }
      }

      if (!a.rafaga && s >= 9.0F) {
         a.rafaga = true;
         Random r = a.rnd;
         double oy = base + 2.0 + 0.4;

         for (int i = 0; i < 70; i++) {
            PilarEfecto.Chispa c = new PilarEfecto.Chispa();
            double ang = r.nextDouble() * Math.PI * 2.0;
            double v = 1.0 + r.nextDouble() * 3.2;
            c.x = cx;
            c.y = oy;
            c.z = cz;
            c.vx = Math.cos(ang) * v;
            c.vz = Math.sin(ang) * v;
            c.vy = (r.nextDouble() - 0.25) * 2.4;
            c.vida = 0.6F + r.nextFloat() * 0.7F;
            c.tam = 0.05F + r.nextFloat() * 0.07F;
            c.fase = r.nextFloat() * 6.28F;
            c.r = 1.0F;
            c.g = 1.0F;
            c.b = 0.85F + 0.15F * r.nextFloat();
            c.tipo = 0;
            a.chispas.add(c);
         }

         float[][] colores = new float[][]{
            {0.45F, 1.0F, 1.0F}, {1.0F, 0.55F, 0.9F}, {0.55F, 1.0F, 0.55F}, {1.0F, 0.95F, 0.45F}, {1.0F, 0.65F, 0.3F}, {1.0F, 1.0F, 1.0F}, {0.7F, 0.6F, 1.0F}
         };

         for (int i = 0; i < 18; i++) {
            PilarEfecto.Chispa c = new PilarEfecto.Chispa();
            double ang = r.nextDouble() * Math.PI * 2.0;
            double v = 1.2 + r.nextDouble() * 2.2;
            c.x = cx;
            c.y = oy;
            c.z = cz;
            c.vx = Math.cos(ang) * v;
            c.vz = Math.sin(ang) * v;
            c.vy = (r.nextDouble() - 0.15) * 2.0;
            c.vida = 0.55F + r.nextFloat() * 0.3F;
            c.tam = 0.17F + r.nextFloat() * 0.12F;
            c.fase = r.nextFloat() * 6.28F;
            float[] col = colores[r.nextInt(colores.length)];
            c.r = col[0];
            c.g = col[1];
            c.b = col[2];
            c.tipo = 1;
            a.chispas.add(c);
         }
      }

      float tam = tamEsfera(s);
      float apagar = 1.0F - suave(lin(s, 9.0F, 9.6F));
      if (tam > 0.01F && apagar > 0.002F) {
         sh.getUniformOrDefault("Modo").set(1.0F);
         sh.getUniformOrDefault("Rueda").setAndFlip(1.0F, 1.0F, 1.0F, 0.0F);
         float pulso = 1.0F + 0.04F * (float)Math.sin(s * 11.0F);
         billboard(cam, camara, cx, base + 2.0 + 0.3F * tam, cz, tam * 2.1F * pulso, vis * apagar * Math.min(1.0F, 0.55F + tam * 0.6F));
      }

      Iterator<PilarEfecto.Chispa> it = a.chispas.iterator();

      while (it.hasNext()) {
         PilarEfecto.Chispa c = it.next();
         c.edad += dt;
         if (c.edad >= c.vida) {
            it.remove();
         } else {
            if (c.tipo == 0) {
               double ox = cx - c.x;
               double oz = cz - c.z;
               double oy = base + 2.0 - c.y;
               double d = Math.max(0.6, Math.sqrt(ox * ox + oy * oy + oz * oz));
               double atr = 0.6 * (c.edad / c.vida);
               c.vx += ox / d * atr * dt;
               c.vz += oz / d * atr * dt;
               c.vy += oy / d * atr * dt;
            } else {
               c.vy -= 1.2 * dt;
               double amort = Math.exp(-1.6 * dt);
               c.vx *= amort;
               c.vz *= amort;
            }

            c.x = c.x + c.vx * dt;
            c.y = c.y + c.vy * dt;
            c.z = c.z + c.vz * dt;
         }
      }

      if (!a.chispas.isEmpty()) {
         sh.getUniformOrDefault("Modo").set(4.0F);
         sh.getUniformOrDefault("Rueda").setAndFlip(1.0F, 1.0F, 1.0F, 0.0F);
         Vector3f izq = new Vector3f(camara.getDiagonalPlane());
         Vector3f arr = new Vector3f(camara.getVerticalPlane());
         BufferBuilder b = abrir(VertexFormats.POSITION_TEXTURE_COLOR);

         for (PilarEfecto.Chispa c : a.chispas) {
            float v = c.edad / c.vida;
            float entra = Math.min(1.0F, c.edad / 0.12F);
            float sale = 1.0F - suave(lin(v, 0.7F, 1.0F));
            float titila = 0.7F + 0.3F * (float)Math.sin(s * 14.0F + c.fase);
            float al = entra * sale * titila * vis;
            float medio = c.tipo == 1 ? c.tam * (1.0F + 0.4F * v) : c.tam;
            float x = (float)(c.x - cam.x);
            float y = (float)(c.y - cam.y);
            float z = (float)(c.z - cam.z);
            float lx = izq.x * medio;
            float ly = izq.y * medio;
            float lz = izq.z * medio;
            float ax = arr.x * medio;
            float ay = arr.y * medio;
            float az = arr.z * medio;
            vc(b, x + lx + ax, y + ly + ay, z + lz + az, -1.0F, 1.0F, c.r, c.g, c.b, al);
            vc(b, x + lx - ax, y + ly - ay, z + lz - az, -1.0F, -1.0F, c.r, c.g, c.b, al);
            vc(b, x - lx - ax, y - ly - ay, z - lz - az, 1.0F, -1.0F, c.r, c.g, c.b, al);
            vc(b, x - lx + ax, y - ly + ay, z - lz + az, 1.0F, 1.0F, c.r, c.g, c.b, al);
         }

         cerrar(b);
      }
   }

   private static void estrellasGrandes(Camera camara, float seg, float intensidad) {
      Vector3f izq = new Vector3f(camara.getDiagonalPlane());
      Vector3f arr = new Vector3f(camara.getVerticalPlane());
      BufferBuilder b = abrir(VertexFormats.POSITION_TEXTURE_COLOR);

      for (float[] e : ESTRELLAS) {
         float titilar = 0.65F + 0.35F * MathHelper.sin(seg * (0.8F + e[7] % 1.0F * 2.2F) + e[7]);
         float al = intensidad * titilar;
         float medio = 60.0F * e[3] * 2.4F;
         float x = e[0] * 60.0F;
         float y = e[1] * 60.0F;
         float z = e[2] * 60.0F;
         float lx = izq.x * medio;
         float ly = izq.y * medio;
         float lz = izq.z * medio;
         float ax = arr.x * medio;
         float ay = arr.y * medio;
         float az = arr.z * medio;
         vc(b, x + lx + ax, y + ly + ay, z + lz + az, -1.0F, 1.0F, e[4], e[5], e[6], al);
         vc(b, x + lx - ax, y + ly - ay, z + lz - az, -1.0F, -1.0F, e[4], e[5], e[6], al);
         vc(b, x - lx - ax, y - ly - ay, z - lz - az, 1.0F, -1.0F, e[4], e[5], e[6], al);
         vc(b, x - lx + ax, y - ly + ay, z - lz + az, 1.0F, 1.0F, e[4], e[5], e[6], al);
      }

      cerrar(b);
   }

   private static void plano(Vec3d cam, double cx, double cy, double cz, float medio, float uvr, float fx, float fz, float alfa) {
      float x = (float)(cx - cam.x);
      float y = (float)(cy - cam.y);
      float z = (float)(cz - cam.z);
      float rx = fz;
      float rz = -fx;
      BufferBuilder b = abrir(VertexFormats.POSITION_TEXTURE_COLOR);
      float[][] q = new float[][]{{-1.0F, -1.0F}, {-1.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, -1.0F}};

      for (float[] c : q) {
         float f = c[0];
         float r = c[1];
         v(b, x + (fx * f + rx * r) * medio, y, z + (fz * f + rz * r) * medio, f * uvr, r * uvr, alfa);
      }

      cerrar(b);
   }

   private static void billboard(Vec3d cam, Camera camara, double cx, double cy, double cz, float medio, float alfa) {
      billboardColor(cam, camara, cx, cy, cz, medio, 1.0F, 1.0F, 1.0F, alfa);
   }

   private static void billboardColor(Vec3d cam, Camera camara, double cx, double cy, double cz, float medio, float r, float g, float bl, float alfa) {
      Vector3f izq = new Vector3f(camara.getDiagonalPlane()).mul(medio);
      Vector3f arr = new Vector3f(camara.getVerticalPlane()).mul(medio);
      float x = (float)(cx - cam.x);
      float y = (float)(cy - cam.y);
      float z = (float)(cz - cam.z);
      BufferBuilder b = abrir(VertexFormats.POSITION_TEXTURE_COLOR);
      vc(b, x + izq.x + arr.x, y + izq.y + arr.y, z + izq.z + arr.z, -1.0F, 1.0F, r, g, bl, alfa);
      vc(b, x + izq.x - arr.x, y + izq.y - arr.y, z + izq.z - arr.z, -1.0F, -1.0F, r, g, bl, alfa);
      vc(b, x - izq.x - arr.x, y - izq.y - arr.y, z - izq.z - arr.z, 1.0F, -1.0F, r, g, bl, alfa);
      vc(b, x - izq.x + arr.x, y - izq.y + arr.y, z - izq.z + arr.z, 1.0F, 1.0F, r, g, bl, alfa);
      cerrar(b);
   }

   private static void cubo(float s) {
      float[][] caras = new float[][]{
         {-s, s, -s, s, s, -s, s, s, s, -s, s, s},
         {-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
         {-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
         {s, -s, s, -s, -s, s, -s, s, s, s, s, s},
         {-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
         {s, -s, -s, s, -s, s, s, s, s, s, s, -s}
      };
      BufferBuilder b = abrir(VertexFormats.POSITION);

      for (float[] c : caras) {
         for (int k = 0; k < 12; k += 3) {
            vp(b, c[k], c[k + 1], c[k + 2]);
         }
      }

      cerrar(b);
   }

   private static BufferBuilder abrir(VertexFormat f) {
      return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, f);
   }

   private static void v(BufferBuilder b, float x, float y, float z, float u, float w, float a) {
      b.vertex(x, y, z).texture(u, w).color(1.0F, 1.0F, 1.0F, a);
   }

   private static void vc(BufferBuilder b, float x, float y, float z, float u, float w, float r, float g, float bl, float a) {
      b.vertex(x, y, z).texture(u, w).color(r, g, bl, a);
   }

   private static void vp(BufferBuilder b, float x, float y, float z) {
      b.vertex(x, y, z);
   }

   private static void cerrar(BufferBuilder b) {
      BufferRenderer.drawWithGlobalProgram(b.end());
   }

   public static float nivelNiebla(Camera camara) {
      MinecraftClient mc = MinecraftClient.getInstance();
      return !ACTIVOS.isEmpty() && mc.world != null
         ? espacio(camara.getPos(), mc.world.getRegistryKey().getValue().toString(), mc.world.getTime(), 0.0F) * 0.95F
         : 0.0F;
   }

   static {
      Random r = new Random(7331L);

      for (float[] e : ESTRELLAS) {
         double ang = r.nextDouble() * Math.PI * 2.0;
         double y = r.nextDouble() * 2.0 - 1.0;
         double h = Math.sqrt(1.0 - y * y);
         e[0] = (float)(Math.cos(ang) * h);
         e[1] = (float)y;
         e[2] = (float)(Math.sin(ang) * h);
         e[3] = 0.012F + r.nextFloat() * r.nextFloat() * 0.05F;
         float t = r.nextFloat();
         e[4] = 0.75F + 0.25F * MathHelper.sin(t * 6.28F);
         e[5] = 0.8F + 0.2F * MathHelper.sin(t * 6.28F + 2.1F);
         e[6] = 0.9F + 0.1F * MathHelper.sin(t * 6.28F + 4.2F);
         e[7] = r.nextFloat() * 60.0F;
      }

      ACTIVOS = new HashMap<>();
   }

   private static final class Act {
      final String dim;
      final BlockPos pos;
      final long inicio;
      boolean rafaga;
      final List<PilarEfecto.Chispa> chispas = new ArrayList<>();
      final Random rnd;
      float ultimoT = -1.0F;
      float resto;

      Act(String dim, BlockPos pos, long inicio) {
         this.dim = dim;
         this.pos = pos;
         this.inicio = inicio;
         this.rnd = new Random(pos.asLong() * 31L + inicio);
      }
   }

   private static final class Chispa {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      float vida;
      float edad;
      float tam;
      float r;
      float g;
      float b;
      float fase;
      int tipo;
   }
}

