package fabisafio.cliente.bunker;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.block.BlockState;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import fabisafio.bunker.PuertaBunkerBE;
import fabisafio.bunker.PuertaBunkerBloque;

public class PuertaBunkerRenderer implements BlockEntityRenderer<PuertaBunkerBE> {
   private static final Identifier TEX_IZQ = Identifier.of("fabisafio", "textures/block/puerta_bunker_hoja_izq.png");
   private static final Identifier TEX_DER = Identifier.of("fabisafio", "textures/block/puerta_bunker_hoja_der.png");
   private static final Identifier TEX_BORDE = Identifier.of("fabisafio", "textures/block/puerta_bunker_borde.png");
   private static final Identifier TEX_MANIJA = Identifier.of("fabisafio", "textures/block/puerta_bunker_manija.png");
   private static final int ANCHO = 8;
   private static final int ALTO = 11;
   private static final float ZF = 1.0F;
   private static final float ZB = 0.0F;
   private static final float MEDIA = 4.0F;
   private static final float BISAGRA_X = 0.5F;
   private static final float BISAGRA_Z = 0.5F;
   private static final float ANGULO_ABIERTA = 90.0F;
   private static final float SENTIDO = 1.0F;
   private static final float MANIJA_Y = 1.75F;
   private static final float MANIJA_X = 2.1F;
   private static final float AMPLITUD_BALANCEO = 25.0F;

   public PuertaBunkerRenderer(BlockEntityRendererFactory.Context ctx) {
   }

   public boolean shouldRenderOffScreen(PuertaBunkerBE be) {
      return true;
   }

   public int getRenderDistance() {
      return 192;
   }

   public void render(PuertaBunkerBE be, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luzCelda, int overlay) {
      World level = be.getWorld();
      BlockState st = be.getCachedState();
      if (level != null && st.getBlock() instanceof PuertaBunkerBloque) {
         Direction f = (Direction)st.get(PuertaBunkerBloque.FACING);
         Direction r = PuertaBunkerBloque.derecha(f);
         BlockPos o = be.getPos();
         float p = MathHelper.lerp(parcial, be.anterior, be.progreso);
         float e = p * p * (3.0F - 2.0F * p);
         float angulo = 90.0F * e * 1.0F;
         int[] fIzq = new int[11];
         int[] bIzq = new int[11];
         int[] fDer = new int[11];
         int[] bDer = new int[11];

         for (int j = 0; j < 11; j++) {
            BlockPos a = o.offset(r, 1).up(j);
            BlockPos b = o.offset(r, 6).up(j);
            fIzq[j] = WorldRenderer.getLightmapCoordinates(level, a.offset(f));
            bIzq[j] = WorldRenderer.getLightmapCoordinates(level, a.offset(f.getOpposite()));
            fDer[j] = WorldRenderer.getLightmapCoordinates(level, b.offset(f));
            bDer[j] = WorldRenderer.getLightmapCoordinates(level, b.offset(f.getOpposite()));
         }

         ps.push();
         switch (f) {
            case WEST:
               ps.translate(1.0, 0.0, 0.0);
               break;
            case NORTH:
               ps.translate(1.0, 0.0, 1.0);
               break;
            case EAST:
               ps.translate(0.0, 0.0, 1.0);
         }

         ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-f.asRotation()));
         float balanceo = -(1.0F - 2.0F * p) * MathHelper.sin((float) Math.PI * p) * 25.0F * 1.0F;
         ps.push();
         ps.translate(0.5, 0.0, 0.5);
         ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angulo));
         ps.translate(-0.5, 0.0, -0.5);
         hoja(buf, ps, TEX_IZQ, TEX_DER, 0.0F, 4.0F, false, fIzq, bIzq, overlay);
         manijas(buf, ps, 2.1F, balanceo, fIzq[1], bIzq[1], overlay);
         ps.pop();
         ps.push();
         ps.translate(7.5, 0.0, 0.5);
         ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angulo));
         ps.translate(-7.5, 0.0, -0.5);
         hoja(buf, ps, TEX_DER, TEX_IZQ, 4.0F, 8.0F, true, fDer, bDer, overlay);
         manijas(buf, ps, 5.9F, balanceo, fDer[1], bDer[1], overlay);
         ps.pop();
         ps.pop();
      }
   }

   private static void hoja(
      VertexConsumerProvider buf, MatrixStack ps, Identifier texFrente, Identifier texDorso, float xa, float xb, boolean derecha, int[] luzF, int[] luzB, int ovl
   ) {
      MatrixStack.Entry pose = ps.peek();
      VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(texFrente));

      for (int j = 0; j < 11; j++) {
         float va = (11 - (j + 1)) / 11.0F;
         float vb = (11 - j) / 11.0F;
         cara(vc, pose, xa, xb, j, j + 1, 1.0F, 0.0F, 1.0F, va, vb, 1.0F, luzF[j], ovl);
      }

      vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(texDorso));

      for (int j = 0; j < 11; j++) {
         float va = (11 - (j + 1)) / 11.0F;
         float vb = (11 - j) / 11.0F;
         cara(vc, pose, xa, xb, j, j + 1, 0.0F, 1.0F, 0.0F, va, vb, -1.0F, luzB[j], ovl);
      }

      vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_BORDE));
      float xBisagra = derecha ? xb : xa;
      float xLibre = derecha ? xa : xb;

      for (int j = 0; j < 11; j++) {
         int luz = Math.max(luzF[j], luzB[j]);
         canto(vc, pose, xLibre, j, j + 1, derecha ? -1.0F : 1.0F, luz, ovl);
         canto(vc, pose, xBisagra, j, j + 1, derecha ? 1.0F : -1.0F, luz, ovl);
      }

      int ancho = Math.round(xb - xa);

      for (int i = 0; i < ancho; i++) {
         tapa(vc, pose, xa + i, xa + i + 1.0F, 11.0F, 1.0F, luzF[10], ovl);
         tapa(vc, pose, xa + i, xa + i + 1.0F, 0.0F, -1.0F, luzF[0], ovl);
      }
   }

   private static void manijas(VertexConsumerProvider buf, MatrixStack ps, float x, float balanceo, int luzF, int luzB, int ovl) {
      VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_MANIJA));
      manija(vc, ps, x, 1.75F, 1.0F, 1.0F, balanceo, luzF, ovl);
      manija(vc, ps, x, 1.75F, 0.0F, -1.0F, balanceo, luzB, ovl);
   }

   private static void cara(
      VertexConsumer vc, MatrixStack.Entry pose, float xa, float xb, float y0, float y1, float z, float ua, float ub, float va, float vb, float nz, int luz, int ovl
   ) {
      vert(vc, pose, xa, y0, z, ua, vb, 0.0F, 0.0F, nz, luz, ovl);
      vert(vc, pose, xb, y0, z, ub, vb, 0.0F, 0.0F, nz, luz, ovl);
      vert(vc, pose, xb, y1, z, ub, va, 0.0F, 0.0F, nz, luz, ovl);
      vert(vc, pose, xa, y1, z, ua, va, 0.0F, 0.0F, nz, luz, ovl);
   }

   private static void tapa(VertexConsumer vc, MatrixStack.Entry pose, float xa, float xb, float y, float ny, int luz, int ovl) {
      vert(vc, pose, xa, y, 0.0F, 0.0F, 0.0F, 0.0F, ny, 0.0F, luz, ovl);
      vert(vc, pose, xb, y, 0.0F, 1.0F, 0.0F, 0.0F, ny, 0.0F, luz, ovl);
      vert(vc, pose, xb, y, 1.0F, 1.0F, 1.0F, 0.0F, ny, 0.0F, luz, ovl);
      vert(vc, pose, xa, y, 1.0F, 0.0F, 1.0F, 0.0F, ny, 0.0F, luz, ovl);
   }

   private static void canto(VertexConsumer vc, MatrixStack.Entry pose, float x, float y0, float y1, float nx, int luz, int ovl) {
      vert(vc, pose, x, y0, 0.0F, 0.0F, 1.0F, nx, 0.0F, 0.0F, luz, ovl);
      vert(vc, pose, x, y0, 1.0F, 1.0F, 1.0F, nx, 0.0F, 0.0F, luz, ovl);
      vert(vc, pose, x, y1, 1.0F, 1.0F, 0.0F, nx, 0.0F, 0.0F, luz, ovl);
      vert(vc, pose, x, y1, 0.0F, 0.0F, 0.0F, nx, 0.0F, 0.0F, luz, ovl);
   }

   private static void manija(VertexConsumer vc, MatrixStack ps, float cx, float cy, float zCara, float dir, float grados, int luz, int ovl) {
      float radio = 0.4F;
      float tubo = 0.1F;
      float cuello = 0.55F;
      float separacion = 0.12F;
      ps.push();
      ps.translate(cx, cy + 0.4F + 0.55F, zCara);
      caja(vc, ps.peek(), -0.17F, -0.12F, 0.0F, 0.17F, 0.12F, dir * 0.07F, luz, ovl);
      ps.multiply(RotationAxis.POSITIVE_X.rotationDegrees(grados));
      caja(vc, ps.peek(), -0.08F, -0.55F, dir * 0.02F, 0.08F, 0.0F, dir * 0.22F, luz, ovl);
      toro(vc, ps.peek(), 0.0F, -0.95000005F, dir * 0.12F, dir, 0.4F, 0.1F, luz, ovl);
      ps.pop();
   }

   private static void caja(VertexConsumer vc, MatrixStack.Entry pose, float xa, float ya, float za, float xb, float yb, float zb, int luz, int ovl) {
      float xl = Math.min(xa, xb);
      float xh = Math.max(xa, xb);
      float yl = Math.min(ya, yb);
      float yh = Math.max(ya, yb);
      float zl = Math.min(za, zb);
      float zh = Math.max(za, zb);
      quad(vc, pose, xl, yl, zl, xh, yl, zl, xh, yh, zl, xl, yh, zl, 0.0F, 0.0F, -1.0F, luz, ovl);
      quad(vc, pose, xl, yl, zh, xh, yl, zh, xh, yh, zh, xl, yh, zh, 0.0F, 0.0F, 1.0F, luz, ovl);
      quad(vc, pose, xl, yl, zl, xl, yl, zh, xl, yh, zh, xl, yh, zl, -1.0F, 0.0F, 0.0F, luz, ovl);
      quad(vc, pose, xh, yl, zl, xh, yl, zh, xh, yh, zh, xh, yh, zl, 1.0F, 0.0F, 0.0F, luz, ovl);
      quad(vc, pose, xl, yl, zl, xh, yl, zl, xh, yl, zh, xl, yl, zh, 0.0F, -1.0F, 0.0F, luz, ovl);
      quad(vc, pose, xl, yh, zl, xh, yh, zl, xh, yh, zh, xl, yh, zh, 0.0F, 1.0F, 0.0F, luz, ovl);
   }

   private static void quad(
      VertexConsumer vc,
      MatrixStack.Entry pose,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float cx,
      float cy,
      float cz,
      float dx,
      float dy,
      float dz,
      float nx,
      float ny,
      float nz,
      int luz,
      int ovl
   ) {
      vert(vc, pose, ax, ay, az, 0.0F, 0.0F, nx, ny, nz, luz, ovl);
      vert(vc, pose, bx, by, bz, 1.0F, 0.0F, nx, ny, nz, luz, ovl);
      vert(vc, pose, cx, cy, cz, 1.0F, 1.0F, nx, ny, nz, luz, ovl);
      vert(vc, pose, dx, dy, dz, 0.0F, 1.0F, nx, ny, nz, luz, ovl);
   }

   private static void toro(VertexConsumer vc, MatrixStack.Entry pose, float cx, float cy, float cz, float dir, float radio, float tubo, int luz, int ovl) {
      int n = 16;
      int m = 6;

      for (int i = 0; i < 16; i++) {
         double a0 = (Math.PI * 2) * i / 16.0;
         double a1 = (Math.PI * 2) * (i + 1) / 16.0;

         for (int j = 0; j < 6; j++) {
            double b0 = (Math.PI * 2) * j / 6.0;
            double b1 = (Math.PI * 2) * (j + 1) / 6.0;
            punto(vc, pose, cx, cy, cz, dir, radio, tubo, a0, b0, i / 16.0F, j / 6.0F, luz, ovl);
            punto(vc, pose, cx, cy, cz, dir, radio, tubo, a1, b0, (i + 1) / 16.0F, j / 6.0F, luz, ovl);
            punto(vc, pose, cx, cy, cz, dir, radio, tubo, a1, b1, (i + 1) / 16.0F, (j + 1) / 6.0F, luz, ovl);
            punto(vc, pose, cx, cy, cz, dir, radio, tubo, a0, b1, i / 16.0F, (j + 1) / 6.0F, luz, ovl);
         }
      }
   }

   private static void punto(
      VertexConsumer vc, MatrixStack.Entry pose, float cx, float cy, float cz, float dir, float radio, float tubo, double a, double b, float u, float v, int luz, int ovl
   ) {
      float ca = (float)Math.cos(a);
      float sa = (float)Math.sin(a);
      float cb = (float)Math.cos(b);
      float sb = (float)Math.sin(b);
      float x = cx + (radio + tubo * cb) * ca;
      float y = cy + (radio + tubo * cb) * sa;
      float z = cz + dir * tubo * sb;
      vert(vc, pose, x, y, z, u, v, cb * ca, cb * sa, dir * sb, luz, ovl);
   }

   private static void vert(VertexConsumer vc, MatrixStack.Entry pose, float x, float y, float z, float u, float v, float nx, float ny, float nz, int luz, int ovl) {
      vc.vertex(pose.getPositionMatrix(), x, y, z)
         .color(255, 255, 255, 255)
         .texture(u, v)
         .overlay(ovl)
         .light(luz)
         .normal(pose, nx, ny, nz);
   }
}

