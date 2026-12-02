package fabisafio.angeles.cliente;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fabisafio.angeles.AccionPayload;
import fabisafio.angeles.MaquinaPayload;
import fabisafio.angeles.ModSonidos;
import fabisafio.angeles.Tipos;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.Text;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.util.InputUtil;

public class FabisafioAngelesCliente implements ClientModInitializer {
   static KeyBinding teclaMaquina;
   private static final SuggestionProvider<FabricClientCommandSource> IDS = (ctx, b) -> {
      String resto = b.getRemainingLowerCase();

      for (String id : Tipos.ids()) {
         if (id.startsWith(resto)) {
            b.suggest(id);
         }
      }

      return b.buildFuture();
   };

   public void onInitializeClient() {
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
            } else if (EstadoCliente.demoPendiente) {
               EstadoCliente.demoPendiente = false;
               mc.setScreen(new MaquinaScreen(true, EstadoCliente.demoForzado));
            } else if (EstadoCliente.abrirMaquina || maq) {
               EstadoCliente.abrirMaquina = false;
               mc.setScreen(new MaquinaScreen(false));
            }
         }
      }
   }

   private static void decir(CommandContext<FabricClientCommandSource> c, String t) {
      ((FabricClientCommandSource)c.getSource()).sendFeedback(Text.literal(t));
   }

   private static int preview(CommandContext<FabricClientCommandSource> c, String id) {
      Tipos.Angel a = Tipos.porId(id);
      if (a == null) {
         decir(c, "No existe el ángel «" + id + "».");
         return 0;
      }

      if (!a.guardian) {
         StringBuilder sb = new StringBuilder();

         for (Tipos.Angel g : Tipos.TODOS) {
            if (g.guardian) {
               sb.append(sb.length() == 0 ? "" : ", ").append(g.id);
            }
         }

         decir(c, "Pantalla de salvado solo para Guardianes: " + sb);
         return 0;
      } else {
         if (ConfigCliente.modo == 2) {
            decir(c, "Modo «solo sonido»: /angelesc modo completa para ver la animación.");
         }

         int ticks = (int)Math.round((2.0 + a.inm) * 20.0);
         SalvadoHud.iniciar(a, ticks);
         SoundEvent s = a.legendario() ? ModSonidos.SALVADO_LEYENDA : ModSonidos.SALVADO_EPICO;

         try {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, 1.0F, 1.0F));
         } catch (Throwable var6) {
         }

         return 1;
      }
   }

   private static void comandos(CommandDispatcher<FabricClientCommandSource> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal(
                                    "angelesc"
                                 )
                                 .then(((LiteralArgumentBuilder)ClientCommandManager.literal("maquina").executes(c -> {
                                    EstadoCliente.demoForzado = -1;
                                    EstadoCliente.demoPendiente = true;
                                    return 1;
                                 })).then(ClientCommandManager.argument("id", StringArgumentType.word()).suggests(IDS).executes(c -> {
                                    Tipos.Angel a = Tipos.porId(StringArgumentType.getString(c, "id"));
                                    if (a == null) {
                                       decir(c, "No existe ese ángel.");
                                       return 0;
                                    } else {
                                       EstadoCliente.demoForzado = a.idx;
                                       EstadoCliente.demoPendiente = true;
                                       return 1;
                                    }
                                 }))))
                              .then(
                                 ((LiteralArgumentBuilder)ClientCommandManager.literal("preview").executes(c -> preview(c, "arcangel")))
                                    .then(
                                       ClientCommandManager.argument("id", StringArgumentType.word())
                                          .suggests(IDS)
                                          .executes(c -> preview(c, StringArgumentType.getString(c, "id")))
                                    )
                              ))
                           .then(((LiteralArgumentBuilder)ClientCommandManager.literal("muerte").executes(c -> {
                              MuerteHud.iniciar("Steve", 90);
                              return 1;
                           })).then(ClientCommandManager.argument("segundos", IntegerArgumentType.integer(1, 86400)).executes(c -> {
                              MuerteHud.iniciar("Steve", IntegerArgumentType.getInteger(c, "segundos"));
                              return 1;
                           }))))
                        .then(ClientCommandManager.literal("modo").then(ClientCommandManager.argument("v", StringArgumentType.word()).suggests((c, b) -> {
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
                           } else {
                              ConfigCliente.modo = m;
                              ConfigCliente.guardar();
                              decir(c, "Animaciones (salvado y muerte): " + v + ".");
                              return 1;
                           }
                        }))))
                     .then(
                        ClientCommandManager.literal("destello").then(ClientCommandManager.argument("v", IntegerArgumentType.integer(0, 100)).executes(c -> {
                           ConfigCliente.destello = IntegerArgumentType.getInteger(c, "v");
                           ConfigCliente.guardar();
                           decir(c, "Destello: " + ConfigCliente.destello + " %.");
                           return 1;
                        }))
                     ))
                  .then(ClientCommandManager.literal("reducir").then(ClientCommandManager.argument("v", BoolArgumentType.bool()).executes(c -> {
                     ConfigCliente.reducir = BoolArgumentType.getBool(c, "v");
                     ConfigCliente.guardar();
                     decir(c, "Reducir movimiento: " + ConfigCliente.reducir + ".");
                     return 1;
                  }))))
               .then(ClientCommandManager.literal("borde").then(ClientCommandManager.argument("v", BoolArgumentType.bool()).executes(c -> {
                  ConfigCliente.borde = BoolArgumentType.getBool(c, "v");
                  ConfigCliente.guardar();
                  decir(c, "Borde dorado: " + ConfigCliente.borde + ".");
                  return 1;
               }))))
            .then(
               ClientCommandManager.literal("estado")
                  .executes(
                     c -> {
                        decir(
                           c,
                           "modo="
                              + (ConfigCliente.modo == 0 ? "completa" : (ConfigCliente.modo == 1 ? "discreta" : "sonido"))
                              + " · destello="
                              + ConfigCliente.destello
                              + " · reducir="
                              + ConfigCliente.reducir
                              + " · borde="
                              + ConfigCliente.borde
                        );
                        return 1;
                     }
                  )
            )
      );
   }
}

