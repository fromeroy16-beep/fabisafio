package fabisafio.angeles.vista;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FabisafioAngelesCliente implements ClientModInitializer {
   public static final Logger LOG = LoggerFactory.getLogger("fabisafio_angeles_vista");
   static KeyBinding teclaMaquina;

   public void onInitializeClient() {
      PayloadTypeRegistry.playS2C().register(EstadoPayload.ID, EstadoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(InfoPayload.ID, InfoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MaquinaPayload.ID, MaquinaPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(SalvadoPayload.ID, SalvadoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MuertePayload.ID, MuertePayload.CODEC);
      PayloadTypeRegistry.playC2S().register(AccionPayload.ID, AccionPayload.CODEC);
      ConfigCliente.init();
      EstadoCliente.init();
      SalvadoHud.init();
      MuerteHud.init();
      HudFantasma.init();
      teclaMaquina = KeyBindingHelper.registerKeyBinding(
         new KeyBinding("key.fabisafio_angeles.maquina", InputUtil.Type.KEYSYM, 86, "key.categories.fabisafio_angeles")
      );
      ClientTickEvents.START_CLIENT_TICK.register(FabisafioAngelesCliente::clics);
      ClientTickEvents.END_CLIENT_TICK.register(FabisafioAngelesCliente::tick);
      ClientCommandRegistrationCallback.EVENT.register((ClientCommandRegistrationCallback)(dispatcher, registro) -> comandos(dispatcher));
   }

   static String nombreTecla(KeyBinding k) {
      if (k == null) {
         return "?";
      }

      try {
         String s = k.getBoundKeyLocalizedText().getString();
         return s.length() > 6 ? s.substring(0, 6) : s;
      } catch (Throwable t) {
         return "?";
      }
   }

   private static void enviar(int accion) {
      try {
         ClientPlayNetworking.send(new AccionPayload(accion, ""));
      } catch (Throwable var2) {
      }
   }

   private static void clics(MinecraftClient mc) {
      if (mc.player != null && mc.currentScreen == null && EstadoCliente.fantasma()) {
         boolean izq = false;
         boolean der = false;

         while (mc.options.attackKey.wasPressed()) {
            izq = true;
         }

         while (mc.options.useKey.wasPressed()) {
            der = true;
         }

         mc.options.attackKey.setPressed(false);
         mc.options.useKey.setPressed(false);
         if (izq) {
            enviar(1);
         }

         if (der) {
            enviar(2);
         }
      }
   }

   private static void tick(MinecraftClient mc) {
      if (mc.player != null) {
         boolean maq = false;

         while (teclaMaquina.wasPressed()) {
            maq = true;
         }

         if (mc.currentScreen == null) {
            if (EstadoCliente.resultadoPendiente != null) {
               MaquinaPayload p = EstadoCliente.resultadoPendiente;
               EstadoCliente.resultadoPendiente = null;
               EstadoCliente.abrirMaquina = false;
               mc.setScreen(new MaquinaScreen(p));
            } else if (EstadoCliente.abrirMaquina || maq) {
               EstadoCliente.abrirMaquina = false;
               mc.setScreen(new MaquinaScreen(false));
            }
         }
      }
   }

   private static void decir(CommandContext<FabricClientCommandSource> c, String t) {
      c.getSource().sendFeedback(Text.literal(t));
   }

   /** Solo opciones personales de pantalla (animaciones, destello, movimiento, borde). */
   private static void comandos(CommandDispatcher<FabricClientCommandSource> d) {
      var raiz = ClientCommandManager.literal("angelesc");
      raiz.then(ClientCommandManager.literal("modo").then(ClientCommandManager.argument("v", StringArgumentType.word()).suggests((c, b) -> {
         b.suggest("completa");
         b.suggest("discreta");
         b.suggest("sonido");
         return b.buildFuture();
      }).executes(c -> {
         String v = StringArgumentType.getString(c, "v");
         int m = v.equals("completa") ? 0 : (v.equals("discreta") ? 1 : (v.equals("sonido") ? 2 : -1));
         if (m < 0) {
            decir(c, "Elige: completa, discreta o sonido.");
            return 0;
         }
         ConfigCliente.modo = m;
         ConfigCliente.guardar();
         decir(c, "Animaciones (salvado y muerte): " + v + ".");
         return 1;
      })));
      raiz.then(ClientCommandManager.literal("destello").then(ClientCommandManager.argument("v", IntegerArgumentType.integer(0, 100)).executes(c -> {
         ConfigCliente.destello = IntegerArgumentType.getInteger(c, "v");
         ConfigCliente.guardar();
         decir(c, "Destello: " + ConfigCliente.destello + " %.");
         return 1;
      })));
      raiz.then(ClientCommandManager.literal("reducir").then(ClientCommandManager.argument("v", BoolArgumentType.bool()).executes(c -> {
         ConfigCliente.reducir = BoolArgumentType.getBool(c, "v");
         ConfigCliente.guardar();
         decir(c, "Reducir movimiento: " + ConfigCliente.reducir + ".");
         return 1;
      })));
      raiz.then(ClientCommandManager.literal("borde").then(ClientCommandManager.argument("v", BoolArgumentType.bool()).executes(c -> {
         ConfigCliente.borde = BoolArgumentType.getBool(c, "v");
         ConfigCliente.guardar();
         decir(c, "Borde dorado: " + ConfigCliente.borde + ".");
         return 1;
      })));
      raiz.then(ClientCommandManager.literal("estado").executes(c -> {
         decir(c, "modo=" + (ConfigCliente.modo == 0 ? "completa" : (ConfigCliente.modo == 1 ? "discreta" : "sonido"))
            + " · destello=" + ConfigCliente.destello + " · reducir=" + ConfigCliente.reducir + " · borde=" + ConfigCliente.borde);
         return 1;
      }));
      d.register(raiz);
   }
}
