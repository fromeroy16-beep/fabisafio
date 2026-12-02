package fabisafio.angeles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;
import net.minecraft.server.MinecraftServer;

public final class Datos {
   public static final long DIA_MS = 86400000L;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Datos.Archivo datos = new Datos.Archivo();
   private static Path ruta;
   private static boolean sucio;

   private Datos() {
   }

   public static void cargar(MinecraftServer server) {
      ruta = server.getSavePath(WorldSavePath.ROOT).resolve("fabisafio_angeles.json");
      datos = new Datos.Archivo();

      try {
         if (Files.exists(ruta)) {
            Datos.Archivo a = (Datos.Archivo)GSON.fromJson(Files.readString(ruta), Datos.Archivo.class);
            if (a != null) {
               datos = a;
            }

            if (datos.jugadores == null) {
               datos.jugadores = new HashMap<>();
            }

            if (datos.registro == null) {
               datos.registro = new ArrayList<>();
            }
         }
      } catch (Exception e) {
         FabisafioAngeles.LOG.warn("No pude leer {}", ruta, e);
      }

      sucio = false;
   }

   public static void guardar() {
      if (ruta != null) {
         try {
            Path tmp = ruta.resolveSibling("fabisafio_angeles.json.tmp");
            Files.writeString(tmp, GSON.toJson(datos));
            Files.move(tmp, ruta, StandardCopyOption.REPLACE_EXISTING);
            sucio = false;
         } catch (IOException e) {
            FabisafioAngeles.LOG.warn("No pude guardar {}", ruta, e);
         }
      }
   }

   public static void guardarSiHaceFalta() {
      if (sucio) {
         guardar();
      }
   }

   public static void marcar() {
      sucio = true;
   }

   public static Datos.Jugador de(ServerPlayerEntity p) {
      Datos.Jugador j = de(p.getUuidAsString());
      String n = p.getName().getString();
      if (!n.equals(j.nombre)) {
         j.nombre = n;
         sucio = true;
      }

      return j;
   }

   public static Datos.Jugador de(String uuid) {
      Datos.Jugador j = datos.jugadores.get(uuid);
      if (j == null) {
         j = new Datos.Jugador();
         datos.jugadores.put(uuid, j);
         sucio = true;
      }

      return j;
   }

   public static Datos.Jugador existente(String uuid) {
      return datos.jugadores.get(uuid);
   }

   public static Map<String, Datos.Jugador> todos() {
      return datos.jugadores;
   }

   public static void registro(String linea) {
      datos.registro.add(LocalDateTime.now().withNano(0).toString().replace('T', ' ') + "  " + linea);

      while (datos.registro.size() > 300) {
         datos.registro.remove(0);
      }

      sucio = true;
   }

   public static List<String> ultimasLineas(int n) {
      int d = datos.registro.size();
      return new ArrayList<>(datos.registro.subList(Math.max(0, d - n), d));
   }

   public static final class Archivo {
      public Map<String, Datos.Jugador> jugadores = new HashMap<>();
      public List<String> registro = new ArrayList<>();
   }

   public static final class Jugador {
      public String nombre = "";
      public boolean fantasma;
      public boolean puedeGirar;
      public String angel;
      public int sinGuardian;
      public int muertesCiclo;
      public long inicioMs;
      public long vueltaMs;
      public long esperaMs;
      public boolean anclaUsada;
      public String anclaA;
      public String anclaNombre = "";
      public String equipoPrevio;
      public long cdBendMs;
      public long cdHabMs;
      public Map<String, Long> ascensos = new HashMap<>();
   }
}

