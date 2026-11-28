package fabisafio.cliente.ruleta;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceManager;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.VertexFormat;
import org.joml.Matrix4f;

public final class Pintor {
   private static ShaderProgram shader;
   private static final Map<String, Identifier> TEXTURAS = new HashMap<>();
   private static final Map<String, NativeImage[]> LISTAS = new ConcurrentHashMap<>();
   private static final ConcurrentLinkedQueue<String> POR_SUBIR = new ConcurrentLinkedQueue<>();
   private static boolean precargando;

   private Pintor() {
   }

   static void shader(ShaderProgram s) {
      shader = s;
   }

   static Identifier textura(String nombre) {
      return TEXTURAS.computeIfAbsent(
         nombre,
         n -> {
            Identifier id = Identifier.of("fabisafio", "hd/" + n);
            MinecraftClient.getInstance()
               .getTextureManager()
               .registerTexture(id, new TexturaHD(Identifier.of("fabisafio", "textures/ruleta/" + n + ".png"), LISTAS.remove(n)));
            return id;
         }
      );
   }

   public static void precargar() {
      if (!precargando) {
         precargando = true;
         ResourceManager rm = MinecraftClient.getInstance().getResourceManager();
         List<Identifier> archivos = new ArrayList<>();

         for (Identifier rl : rm.findResources("textures/ruleta", r -> r.getNamespace().equals("fabisafio") && r.getPath().endsWith(".png")).keySet()) {
            archivos.add(rl);
         }

         ExecutorService hilos = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "ruleta-precarga");
            t.setDaemon(true);
            t.setPriority(1);
            return t;
         });

         for (Identifier rl : archivos) {
            String n = rl.getPath().substring("textures/ruleta/".length(), rl.getPath().length() - ".png".length());
            if (!TEXTURAS.containsKey(n)) {
               hilos.execute(() -> {
                  try (InputStream in = rm.getResourceOrThrow(rl).getInputStream()) {
                     LISTAS.put(n, TexturaHD.preparar(in));
                     POR_SUBIR.add(n);
                  } catch (Exception var8) {
                  }
               });
            }
         }

         hilos.shutdown();
      }
   }

   public static void subirPendientes() {
      String n = POR_SUBIR.poll();
      if (n != null) {
         if (!TEXTURAS.containsKey(n)) {
            if (LISTAS.containsKey(n)) {
               textura(n);
            }
         } else {
            NativeImage[] sobra = LISTAS.remove(n);
            if (sobra != null) {
               for (NativeImage i : sobra) {
                  i.close();
               }
            }
         }
      }
   }

   static void empezar() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
      RenderSystem.setShader(() -> shader != null ? shader : GameRenderer.getPositionTexColorProgram());
   }

   static void terminar() {
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   static void rectTono(Matrix4f m, String textura, float x0, float y0, float x1, float y1, int argb, float giro, float luz, float saturacion) {
      GlUniform u = shader == null ? null : shader.getUniform("Recolor");
      if (u == null) {
         rect(m, textura, x0, y0, x1, y1, argb);
      } else {
         u.setAndFlip(giro / 360.0F, luz, saturacion, 2.0F);

         try {
            rect(m, textura, x0, y0, x1, y1, argb);
         } finally {
            u.setAndFlip(0.0F, 0.0F, 1.0F, 0.0F);
         }
      }
   }

   static void rectSuma(Matrix4f m, String textura, float x0, float y0, float x1, float y1, int argb) {
      RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE, GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);

      try {
         rect(m, textura, x0, y0, x1, y1, argb);
      } finally {
         RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
      }
   }

   static void rect(Matrix4f m, String textura, float x0, float y0, float x1, float y1, int argb) {
      if (argb >>> 24 != 0) {
         RenderSystem.setShaderTexture(0, textura(textura));
         float a = (argb >>> 24) / 255.0F;
         float r = (argb >> 16 & 0xFF) / 255.0F;
         float g = (argb >> 8 & 0xFF) / 255.0F;
         float b = (argb & 0xFF) / 255.0F;
         BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
         bb.vertex(m, x0, y0, 0.0F).texture(0.0F, 0.0F).color(r, g, b, a);
         bb.vertex(m, x0, y1, 0.0F).texture(0.0F, 1.0F).color(r, g, b, a);
         bb.vertex(m, x1, y1, 0.0F).texture(1.0F, 1.0F).color(r, g, b, a);
         bb.vertex(m, x1, y0, 0.0F).texture(1.0F, 0.0F).color(r, g, b, a);
         BufferRenderer.drawWithGlobalProgram(bb.end());
      }
   }
}

