package fabisafio.angeles.cliente;

import fabisafio.angeles.FabisafioAngeles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigCliente {
   public static int modo = 0;
   public static int destello = 60;
   public static boolean reducir = false;
   public static boolean borde = true;
   private static Path archivo;

   private ConfigCliente() {
   }

   public static void init() {
      archivo = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_angeles_cliente.txt");

      try {
         if (Files.exists(archivo)) {
            for (String l : Files.readAllLines(archivo)) {
               String[] p = l.split("=", 2);
               if (p.length == 2) {
                  String k = p[0].trim();
                  String v = p[1].trim();

                  try {
                     if (k.equals("modo")) {
                        modo = Math.max(0, Math.min(2, Integer.parseInt(v)));
                     } else if (k.equals("destello")) {
                        destello = Math.max(0, Math.min(100, Integer.parseInt(v)));
                     } else if (k.equals("reducir")) {
                        reducir = Boolean.parseBoolean(v);
                     } else if (k.equals("borde")) {
                        borde = Boolean.parseBoolean(v);
                     }
                  } catch (NumberFormatException var6) {
                  }
               }
            }
         }
      } catch (IOException e) {
         FabisafioAngeles.LOG.warn("No pude leer {}", archivo, e);
      }
   }

   public static void guardar() {
      try {
         Files.write(archivo, List.of("modo=" + modo, "destello=" + destello, "reducir=" + reducir, "borde=" + borde));
      } catch (IOException e) {
         FabisafioAngeles.LOG.warn("No pude guardar {}", archivo, e);
      }
   }
}

