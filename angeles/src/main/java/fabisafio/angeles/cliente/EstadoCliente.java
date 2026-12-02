package fabisafio.angeles.cliente;

import fabisafio.angeles.EstadoPayload;
import fabisafio.angeles.MaquinaPayload;
import fabisafio.angeles.Tipos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.MinecraftClient;

public final class EstadoCliente {
   public static EstadoPayload ultimo;
   static long recibidoMs;
   static int esperaTotal;
   static int cdBendMax;
   static int cdHabMax;
   static boolean abrirMaquina;
   static MaquinaPayload resultadoPendiente;
   static boolean demoPendiente;
   static int demoForzado = -1;

   private EstadoCliente() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(EstadoPayload.ID, (p, ctx) -> ctx.client().execute(() -> recibir(p)));
      ClientPlayNetworking.registerGlobalReceiver(MaquinaPayload.ID, (p, ctx) -> ctx.client().execute(() -> maquina(p)));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> reiniciar());
   }

   static void reiniciar() {
      ultimo = null;
      cdHabMax = 0;
      cdBendMax = 0;
      esperaTotal = 0;
      abrirMaquina = false;
      resultadoPendiente = null;
      demoPendiente = false;
      demoForzado = -1;
      MaquinaScreen.animando = false;
   }

   private static void recibir(EstadoPayload p) {
      EstadoPayload antes = ultimo;
      ultimo = p;
      recibidoMs = System.currentTimeMillis();
      if (p.fantasma()) {
         if (antes == null || !antes.fantasma()) {
            esperaTotal = 0;
            cdBendMax = 0;
            cdHabMax = 0;
         }

         esperaTotal = Math.max(esperaTotal, p.segEspera());
         cdBendMax = Math.max(cdBendMax, p.cdBend());
         cdHabMax = Math.max(cdHabMax, p.cdHab());
      } else {
         cdHabMax = 0;
         cdBendMax = 0;
         esperaTotal = 0;
      }

      if (!p.activo() || !p.fantasma() || !p.puedeGirar()) {
         abrirMaquina = false;
      }
   }

   private static void maquina(MaquinaPayload p) {
      abrirMaquina = false;
      if (MinecraftClient.getInstance().currentScreen instanceof MaquinaScreen ms && !ms.esDemo()) {
         ms.resultado(p);
      } else {
         resultadoPendiente = p;
      }
   }

   public static boolean activo() {
      return ultimo != null && ultimo.activo();
   }

   public static boolean fantasma() {
      return activo() && ultimo.fantasma();
   }

   public static boolean puedeGirar() {
      return fantasma() && ultimo.puedeGirar();
   }

   private static double transcurrido() {
      return (System.currentTimeMillis() - recibidoMs) / 1000.0;
   }

   public static int espera() {
      return ultimo == null ? 0 : (int)Math.max(0.0, Math.ceil(ultimo.segEspera() - transcurrido()));
   }

   public static int cdBend() {
      return ultimo == null ? 0 : (int)Math.max(0.0, Math.ceil(ultimo.cdBend() - transcurrido()));
   }

   public static int cdHab() {
      return ultimo == null ? 0 : (int)Math.max(0.0, Math.ceil(ultimo.cdHab() - transcurrido()));
   }

   public static Tipos.Angel angel() {
      return ultimo != null && !MaquinaScreen.animando ? Tipos.porIdx(ultimo.angelIdx()) : null;
   }
}

