package fabisafio.angeles;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.text.Text;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;

public final class Comandos {
   private Comandos() {
   }

   private static ServerPlayerEntity jug(CommandContext<ServerCommandSource> c, String nombre) throws CommandSyntaxException {
      return EntityArgumentType.getPlayer(c, nombre);
   }

   private static ServerPlayerEntity yo(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
      return ((ServerCommandSource)c.getSource()).getPlayerOrThrow();
   }

   private static int ok(CommandContext<ServerCommandSource> c, String texto) {
      ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal(texto), true);
      return 1;
   }

   private static int info(CommandContext<ServerCommandSource> c, String texto) {
      ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal(texto), false);
      return 1;
   }

   private static MinecraftServer srv(CommandContext<ServerCommandSource> c) {
      return ((ServerCommandSource)c.getSource()).getServer();
   }

   public static void registrar() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, access, env) -> {
               LiteralArgumentBuilder<ServerCommandSource> raiz = (LiteralArgumentBuilder<ServerCommandSource>)CommandManager.literal("angeles").requires(s -> s.hasPermissionLevel(2));
               raiz.executes(Comandos::estado);
               raiz.then(CommandManager.literal("estado").executes(Comandos::estado));
               raiz.then(CommandManager.literal("on").executes(c -> {
                  Config.activo = true;
                  Config.guardar();
                  return ok(c, "Ángeles: ACTIVADO. Si alguien muere ahora queda de fantasma. (Prueba: /angeles morir)");
               }));
               raiz.then(
                  CommandManager.literal("off")
                     .executes(
                        c -> {
                           Config.activo = false;
                           Config.guardar();
                           return ok(
                              c,
                              "Ángeles: APAGADO. La muerte vuelve a ser la de siempre (los fantasmas que haya siguen siéndolo hasta que acabe su espera o uses /angeles volver)."
                           );
                        }
                     )
               );
               raiz.then(
                  ((LiteralArgumentBuilder)CommandManager.literal("ver").executes(c -> ver(c, yo(c))))
                     .then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> ver(c, jug(c, "jugador"))))
               );
               raiz.then(
                  CommandManager.literal("muertes")
                     .then(
                        CommandManager.argument("jugador", EntityArgumentType.player())
                           .then(
                              CommandManager.literal("poner")
                                 .then(CommandManager.argument("n", IntegerArgumentType.integer(0, 100)).executes(Comandos::muertes))
                           )
                     )
               );
               raiz.then(
                  ((LiteralArgumentBuilder)CommandManager.literal("morir").executes(c -> morir(c, yo(c))))
                     .then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> morir(c, jug(c, "jugador"))))
               );
               raiz.then(
                  ((LiteralArgumentBuilder)CommandManager.literal("girar").executes(c -> girar(c, yo(c))))
                     .then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> girar(c, jug(c, "jugador"))))
               );
               raiz.then(
                  CommandManager.literal("angel")
                     .then(
                        CommandManager.argument("jugador", EntityArgumentType.player())
                           .then(
                              CommandManager.argument("id", StringArgumentType.word())
                                 .suggests((c, b) -> CommandSource.suggestMatching(Tipos.ids(), b))
                                 .executes(Comandos::angel)
                           )
                     )
               );
               raiz.then(
                  ((LiteralArgumentBuilder)CommandManager.literal("volver").then(CommandManager.literal("todos").executes(Comandos::volverTodos)))
                     .then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> volver(c, jug(c, "jugador"))))
               );
               raiz.then(
                  CommandManager.literal("espera")
                     .then(
                        CommandManager.argument("jugador", EntityArgumentType.player())
                           .then(CommandManager.argument("segundos", IntegerArgumentType.integer(0, 36000)).executes(Comandos::espera))
                     )
               );
               raiz.then(
                  CommandManager.literal("ancla")
                     .then(
                        CommandManager.argument("guardian", EntityArgumentType.player())
                           .then(CommandManager.argument("objetivo", EntityArgumentType.player()).executes(c -> {
                              boolean b = Habilidades.ancla(srv(c), jug(c, "guardian"), jug(c, "objetivo"));
                              return b ? ok(c, "Ancla puesta") : info(c, "No se pudo anclar (mira el aviso del Guardián)");
                           }))
                     )
               );
               raiz.then(CommandManager.literal("soltar").then(CommandManager.argument("guardian", EntityArgumentType.player()).executes(c -> {
                  Habilidades.soltar(jug(c, "guardian"));
                  return 1;
               })));
               raiz.then(
                  CommandManager.literal("bendecir")
                     .then(
                        CommandManager.argument("fantasma", EntityArgumentType.player())
                           .then(CommandManager.argument("objetivo", EntityArgumentType.player()).executes(c -> {
                              boolean b = Habilidades.bendecir(srv(c), jug(c, "fantasma"), jug(c, "objetivo"));
                              return b ? ok(c, "Bendición lanzada") : info(c, "No se pudo bendecir (mira el aviso del fantasma)");
                           }))
                     )
               );
               raiz.then(
                  CommandManager.literal("habilidad")
                     .then(
                        CommandManager.argument("fantasma", EntityArgumentType.player())
                           .then(CommandManager.argument("objetivo", EntityArgumentType.player()).executes(c -> {
                              boolean b = Habilidades.habilidad(srv(c), jug(c, "fantasma"), jug(c, "objetivo"));
                              return b ? ok(c, "Habilidad lanzada") : info(c, "No se pudo usar la habilidad (mira el aviso del fantasma)");
                           }))
                     )
               );
               raiz.then(
                  CommandManager.literal("salvar")
                     .then(
                        CommandManager.argument("objetivo", EntityArgumentType.player())
                           .then(
                              CommandManager.argument("id", StringArgumentType.word())
                                 .suggests((c, b) -> CommandSource.suggestMatching(guardianes(), b))
                                 .executes(Comandos::salvar)
                           )
                     )
               );
               raiz.then(
                  ((LiteralArgumentBuilder)CommandManager.literal("config").executes(Comandos::configTodo))
                     .then(
                        ((RequiredArgumentBuilder)CommandManager.argument("clave", StringArgumentType.word())
                              .suggests((c, b) -> CommandSource.suggestMatching(Config.claves(), b))
                              .executes(Comandos::configUno))
                           .then(CommandManager.argument("valor", StringArgumentType.greedyString()).executes(Comandos::configPoner))
                     )
               );
               raiz.then(CommandManager.literal("registro").executes(c -> {
                  List<String> l = Datos.ultimasLineas(15);
                  return info(c, l.isEmpty() ? "El registro está vacío." : "Registro (últimas " + l.size() + "):\n" + String.join("\n", l));
               }));
               raiz.then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("bot").executes(c -> bot(c, "Angelito")))
                        .then(
                           ((LiteralArgumentBuilder)CommandManager.literal("quitar").executes(c -> botQuitar(c, "Angelito")))
                              .then(
                                 CommandManager.argument("nombre", StringArgumentType.word())
                                    .executes(c -> botQuitar(c, StringArgumentType.getString(c, "nombre")))
                              )
                        ))
                     .then(CommandManager.argument("nombre", StringArgumentType.word()).executes(c -> bot(c, StringArgumentType.getString(c, "nombre"))))
               );
               d.register(raiz);
            }
         );
   }

   private static List<String> guardianes() {
      List<String> l = new ArrayList<>();

      for (Tipos.Angel a : Tipos.TODOS) {
         if (a.guardian) {
            l.add(a.id);
         }
      }

      return l;
   }

   private static int estado(CommandContext<ServerCommandSource> c) {
      MinecraftServer server = srv(c);
      long ahora = System.currentTimeMillis();
      StringBuilder sb = new StringBuilder();
      sb.append("Ángeles: ").append(Config.activo ? "ACTIVADO" : "APAGADO (enciéndelo con /angeles on)").append('\n');
      sb.append("Espera: ")
         .append(
            Config.esperaFijaSeg > 0
               ? "fija " + Tiempo.duracion(Config.esperaFijaSeg)
               : Config.esperasTexto() + " (el último, " + Config.esperaExtra + " veces más y vuelta a empezar)"
         )
         .append('\n');
      sb.append("Guardián: ")
         .append(Config.guardianBase)
         .append(" % (+")
         .append(Config.guardianPorMuerte)
         .append(" por muerte seguida sin Guardián)")
         .append(" · inventario al morir: ")
         .append(Config.soltarInventario ? "se suelta" : "se conserva")
         .append(" · Ascenso: ")
         .append(Config.ascenso ? "sí" : "no")
         .append('\n');
      int n = 0;

      for (Entry<String, Datos.Jugador> en : Datos.todos().entrySet()) {
         Datos.Jugador j = en.getValue();
         if (j.fantasma) {
            Tipos.Angel a = Tipos.porId(j.angel);
            sb.append("  \ud83d\udc7b ")
               .append(j.nombre)
               .append(": ")
               .append(a == null ? (j.puedeGirar ? "sin girar la máquina" : "sin ángel") : a.nombreCompleto())
               .append(", vuelve en ")
               .append(Red.reloj(j.vueltaMs - ahora))
               .append('\n');
            n++;
         }
      }

      if (n == 0) {
         sb.append("No hay fantasmas ahora mismo.\n");
      }

      sb.append("Prueba: /angeles morir · /angeles ver · /angeles config · /angeles bot (Carpet) · más pruebas en el LEEME.txt.");
      return info(c, sb.toString());
   }

   private static int ver(CommandContext<ServerCommandSource> c, ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      long ahora = System.currentTimeMillis();
      Tipos.Angel a = Tipos.porId(d.angel);
      StringBuilder sb = new StringBuilder();
      sb.append(p.getName().getString()).append(": ").append(d.fantasma ? "FANTASMA, vuelve en " + Red.reloj(d.vueltaMs - ahora) : "vivo").append('\n');
      sb.append("Ángel: ")
         .append(
            a == null ? (d.puedeGirar ? "aún no ha girado la máquina" : "ninguno") : a.nombreCompleto() + " (" + a.rareza.nombre + ", " + a.familia() + ")"
         )
         .append('\n');
      if (a != null && a.guardian) {
         sb.append("Ancla: ").append(d.anclaUsada ? "GASTADA" : (d.anclaA != null ? "puesta en " + d.anclaNombre : "sin elegir")).append('\n');
      }

      if (a != null && !a.guardian) {
         sb.append("Habilidad ").append(a.habilidad).append(": ").append(ahora < d.cdHabMs ? "lista en " + Red.reloj(d.cdHabMs - ahora) : "lista").append('\n');
      }

      if (d.fantasma) {
         sb.append("Bendición: ").append(ahora < d.cdBendMs ? "lista en " + Red.reloj(d.cdBendMs - ahora) : "lista").append('\n');
      }

      sb.append("Próxima muerte: n.º ")
         .append(Math.floorMod(d.muertesCiclo, Config.ciclo()) + 1)
         .append(" de ")
         .append(Config.ciclo())
         .append(" (espera ")
         .append(Tiempo.duracion(Config.esperaSeg(d.muertesCiclo)))
         .append(")")
         .append(" · seguidas sin Guardián: ")
         .append(d.sinGuardian)
         .append(" · próxima tirada de Guardián: ")
         .append(Math.round(Maquina.probGuardian(d)))
         .append(" %");
      return info(c, sb.toString());
   }

   private static int muertes(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
      ServerPlayerEntity p = jug(c, "jugador");
      Datos.Jugador d = Datos.de(p);
      d.muertesCiclo = Math.floorMod(IntegerArgumentType.getInteger(c, "n"), Config.ciclo());
      Datos.marcar();
      Datos.registro("Muertes del ciclo de " + p.getName().getString() + ": " + d.muertesCiclo + " (admin)");
      return ok(
         c,
         "A "
            + p.getName().getString()
            + " le quedan "
            + (Config.ciclo() - d.muertesCiclo)
            + " muertes para que el ciclo vuelva a empezar; la próxima espera "
            + Tiempo.duracion(Config.esperaSeg(d.muertesCiclo))
            + "."
      );
   }

   private static int morir(CommandContext<ServerCommandSource> c, ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      if (d.fantasma) {
         return info(c, p.getName().getString() + " ya es un fantasma.");
      }

      Fantasmas.forzarMorir(srv(c), p);
      return ok(c, p.getName().getString() + " queda de fantasma (muerte de prueba, sin daño).");
   }

   private static int girar(CommandContext<ServerCommandSource> c, ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      if (!d.fantasma) {
         return info(c, p.getName().getString() + " no es un fantasma: usa antes /angeles morir.");
      }

      if (!d.puedeGirar) {
         return info(c, p.getName().getString() + " ya giró la máquina (para otra tirada: /angeles morir tras /angeles volver).");
      }

      Maquina.girar(p);
      return ok(c, "Máquina girada para " + p.getName().getString());
   }

   private static int angel(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
      ServerPlayerEntity p = jug(c, "jugador");
      String id = StringArgumentType.getString(c, "id");
      Tipos.Angel a = Tipos.porId(id);
      if (a == null) {
         return info(c, "No existe ese ángel. Hay: " + String.join(", ", Tipos.ids()));
      }

      Datos.Jugador d = Datos.de(p);
      if (!d.fantasma) {
         Fantasmas.forzarMorir(srv(c), p);
      }

      Maquina.asignar(p, d, a, false, (int)Math.round(Maquina.probGuardian(d)));
      return ok(c, p.getName().getString() + " queda con " + a.nombreCompleto() + " (forzado, sin contar para la suerte).");
   }

   private static int volver(CommandContext<ServerCommandSource> c, ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      if (!d.fantasma) {
         return info(c, p.getName().getString() + " no es un fantasma.");
      }

      Fantasmas.volver(srv(c), p, d, "lo trajo un admin");
      return 1;
   }

   private static int volverTodos(CommandContext<ServerCommandSource> c) {
      MinecraftServer server = srv(c);
      int n = 0;

      for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
         Datos.Jugador d = Datos.existente(p.getUuidAsString());
         if (d != null && d.fantasma) {
            Fantasmas.volver(server, p, d, "lo trajo un admin");
            n++;
         }
      }

      return ok(c, n + " fantasma(s) han vuelto.");
   }

   private static int espera(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
      ServerPlayerEntity p = jug(c, "jugador");
      int seg = IntegerArgumentType.getInteger(c, "segundos");
      Datos.Jugador d = Datos.de(p);
      if (!d.fantasma) {
         return info(c, p.getName().getString() + " no es un fantasma.");
      }

      d.vueltaMs = System.currentTimeMillis() + seg * 1000L;
      Datos.marcar();
      Red.estado(p);
      return ok(c, "A " + p.getName().getString() + " le quedan " + seg + " s de espera.");
   }

   private static int salvar(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
      ServerPlayerEntity p = jug(c, "objetivo");
      Tipos.Angel a = Tipos.porId(StringArgumentType.getString(c, "id"));
      if (a != null && a.guardian) {
         Salvado.probar(srv(c), p, a);
         return ok(c, "Salvado de prueba de " + a.nombreCompleto() + " aplicado a " + p.getName().getString() + " (no gasta ningún ancla).");
      } else {
         return info(c, "Tiene que ser un Guardián: " + String.join(", ", guardianes()));
      }
   }

   private static int configTodo(CommandContext<ServerCommandSource> c) {
      StringBuilder sb = new StringBuilder("Ajustes (cámbialos con /angeles config clave valor):\n");

      for (String k : Config.claves()) {
         if (!k.startsWith("peso.")) {
            sb.append("  ").append(k).append(" = ").append(Config.valor(k)).append('\n');
         }
      }

      sb.append("  peso.<ángel> = ... (peso de cada ángel; mira /angeles config peso.cronos)");
      return info(c, sb.toString());
   }

   private static int configUno(CommandContext<ServerCommandSource> c) {
      String k = StringArgumentType.getString(c, "clave");
      String v = Config.valor(k);
      return info(c, v == null ? "Clave desconocida: " + k : k + " = " + v);
   }

   private static int configPoner(CommandContext<ServerCommandSource> c) {
      String k = StringArgumentType.getString(c, "clave");
      String v = StringArgumentType.getString(c, "valor");
      String error = Config.poner(k, v);
      if (error != null) {
         return info(c, error);
      }

      Config.guardar();
      if (k.equals("modoFantasma")) {
         ModoFantasma.reaplicarTodos(srv(c));
      }

      return ok(c, k + " = " + Config.valor(k));
   }

   private static int bot(CommandContext<ServerCommandSource> c, String nombre) {
      srv(c).getCommandManager().executeWithPrefix((ServerCommandSource)c.getSource(), "player " + nombre + " spawn");
      return info(
         c, "Intenté crear el bot «" + nombre + "» con Carpet (/player " + nombre + " spawn). Si no aparece, Carpet no está instalado o no tienes permiso."
      );
   }

   private static int botQuitar(CommandContext<ServerCommandSource> c, String nombre) {
      srv(c).getCommandManager().executeWithPrefix((ServerCommandSource)c.getSource(), "player " + nombre + " kill");
      return info(c, "Intenté quitar el bot «" + nombre + "» (/player " + nombre + " kill).");
   }
}

