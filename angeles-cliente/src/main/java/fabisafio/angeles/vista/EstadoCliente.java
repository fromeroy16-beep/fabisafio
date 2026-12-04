package fabisafio.angeles.vista;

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
   /** Vida y efectos del jugador al que apunta el fantasma (null si no apunta a nadie). */
   static ObjetivoPayload objetivo;

   private EstadoCliente() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(EstadoPayload.ID, (p, ctx) -> ctx.client().execute(() -> recibir(p)));
      ClientPlayNetworking.registerGlobalReceiver(InfoPayload.ID, (p, ctx) -> ctx.client().execute(() -> CatalogoCliente.guardar(p)));
      ClientPlayNetworking.registerGlobalReceiver(ObjetivoPayload.ID, (p, ctx) -> ctx.client().execute(() -> objetivo = p.hay() ? p : null));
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
      objetivo = null;
      CatalogoCliente.limpiar();
      MaquinaScreen.animando = false;
   }

   private static void recibir(EstadoPayload p) {
      EstadoPayload antes = ultimo;
      ultimo = p;
      recibidoMs = System.currentTimeMillis();
      if (!p.fantasma()) {
         objetivo = null;
      }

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

   /** Es fantasma y tiene un jugador anclado. */
   public static boolean tieneAncla() {
      return fantasma() && ultimo.tieneAncla();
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

   public static AngelVista angel() {
      return ultimo != null && !MaquinaScreen.animando ? CatalogoCliente.porIdx(ultimo.angelIdx()) : null;
   }
}

