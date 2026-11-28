package fabisafio.cliente.baile;

// Adaptado del mod prototipo "Ruleta" (CC BY-NC-SA 4.0).

import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.util.Window;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.gl.PostEffectPass;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FiltroPantalla {
   private static final Logger LOG = LoggerFactory.getLogger("fabisafio");
   private static Field campoPasadas;
   private final Identifier ruta;
   private PostEffectProcessor cadena;
   private List<PostEffectPass> pasadas;
   private int ancho;
   private int alto;
   private boolean fallo;

   public FiltroPantalla(Identifier ruta) {
      this.ruta = ruta;
   }

   public void fijar(String nombre, float valor) {
      if (this.pasadas != null) {
         for (PostEffectPass p : this.pasadas) {
            p.getProgram().getUniformByNameOrDummy(nombre).set(valor);
         }
      }
   }

   public void fijar(String nombre, float a, float b, float c, float d) {
      if (this.pasadas != null) {
         for (PostEffectPass p : this.pasadas) {
            p.getProgram().getUniformByNameOrDummy(nombre).setAndFlip(a, b, c, d);
         }
      }
   }

   public boolean preparar() {
      if (this.fallo) {
         return false;
      }

      MinecraftClient mc = MinecraftClient.getInstance();

      try {
         Window v = mc.getWindow();
         if (this.cadena == null) {
            this.cadena = new PostEffectProcessor(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), this.ruta);
            this.cadena.setupDimensions(v.getFramebufferWidth(), v.getFramebufferHeight());
            this.ancho = v.getFramebufferWidth();
            this.alto = v.getFramebufferHeight();
            this.pasadas = pasadasDe(this.cadena);
         } else if (this.ancho != v.getFramebufferWidth() || this.alto != v.getFramebufferHeight()) {
            this.cadena.setupDimensions(v.getFramebufferWidth(), v.getFramebufferHeight());
            this.ancho = v.getFramebufferWidth();
            this.alto = v.getFramebufferHeight();
         }

         return true;
      } catch (Exception ex) {
         LOG.warn("No se pudo cargar el filtro {}", this.ruta, ex);
         this.fallo = true;
         this.cerrar();
         return false;
      }
   }

   public void pasar(float parcial) {
      if (this.cadena != null) {
         MinecraftClient mc = MinecraftClient.getInstance();
         RenderSystem.disableBlend();
         RenderSystem.disableDepthTest();
         RenderSystem.resetTextureMatrix();
         this.cadena.render(parcial);
         mc.getFramebuffer().beginWrite(true);
      }
   }

   public void cerrar() {
      if (this.cadena != null) {
         this.cadena.close();
         this.cadena = null;
         this.pasadas = null;
      }
   }

   public void reiniciar() {
      this.fallo = false;
      this.cerrar();
   }

   private static List<PostEffectPass> pasadasDe(PostEffectProcessor c) {
      try {
         if (campoPasadas == null) {
            for (Field f : PostEffectProcessor.class.getDeclaredFields()) {
               if (List.class.isAssignableFrom(f.getType())) {
                  f.setAccessible(true);
                  if (f.get(c) instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof PostEffectPass) {
                     campoPasadas = f;
                     break;
                  }
               }
            }
         }

         return campoPasadas == null ? null : (List)campoPasadas.get(c);
      } catch (Exception ex) {
         LOG.warn("No se pudieron leer las pasadas del filtro", ex);
         return null;
      }
   }
}

