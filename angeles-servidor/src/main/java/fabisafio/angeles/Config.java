package fabisafio.angeles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
   public static boolean activo = false;
   public static int[] esperas = new int[]{15, 30, 45, 60, 90, 120, 150, 240, 300, 600, 900, 1200, 1800, 2400, 3000, 3600};
   public static int esperaExtra = 2;
   public static int esperaFijaSeg = 0;
   public static boolean muerteGlobal = true;
   public static double guardianBase = 30.0;
   public static double guardianPorMuerte = 8.0;
   public static int girarAutoSeg = 0;
   public static boolean soltarInventario = true;
   public static boolean avisoMuerte = true;
   public static boolean ascenso = true;
   public static boolean volverEnCama = false;
   public static int proteccionVolverSeg = 5;
   public static int bendicionSeg = 15;
   public static String modoFantasma = "aventura";
   public static boolean fantasmaUsaObjetos = false;
   public static String alMorir = "";
   public static String alVolver = "";
   public static boolean correa = true;
   public static int radioFantasma = 16;
   public static int cercaniaFantasma = 50;
   public static int zonaFantasma = 8;
   private static Path archivo;

   private Config() {
   }

   public static void init() {
      archivo = FabricLoader.getInstance().getConfigDir().resolve("fabisafio_angeles.txt");

      try {
         if (Files.exists(archivo)) {
            for (String l : Files.readAllLines(archivo)) {
               String t = l.trim();
               if (!t.isEmpty() && !t.startsWith("#")) {
                  int i = t.indexOf(61);
                  if (i > 0) {
                     poner(t.substring(0, i).trim(), t.substring(i + 1).trim());
                  }
               }
            }
         }
      } catch (Exception e) {
         FabisafioAngeles.LOG.warn("No pude leer {}", archivo, e);
      }

      guardar();
   }

   public static void guardar() {
      List<String> l = new ArrayList<>();
      l.add("# Fabisafio: ángeles. Una línea clave=valor. Se puede cambiar en el juego con /angeles config clave valor.");
      l.add("# activo: el sistema entero (false = la muerte es la de siempre).");
      l.add("activo=" + activo);
      l.add(
         "# Espera del fantasma según tus muertes seguidas (15s, 1m30s, 1h...). El último valor se repite esperaExtra veces más y el ciclo vuelve a empezar."
      );
      l.add("esperas=" + esperasTexto());
      l.add("esperaExtra=" + esperaExtra);
      l.add("# esperaFijaSeg: si es mayor que 0 manda sobre la tabla (útil para probar: por ejemplo 60).");
      l.add("esperaFijaSeg=" + esperaFijaSeg);
      l.add("# Máquina: % de Guardián la primera vez y lo que sube por cada muerte seguida sin Guardián.");
      l.add("guardianBase=" + guardianBase);
      l.add("guardianPorMuerte=" + guardianPorMuerte);
      l.add("# girarAutoSeg: si es mayor que 0, la máquina gira sola pasados esos segundos (0 = solo cuando tú pulses).");
      l.add("girarAutoSeg=" + girarAutoSeg);
      l.add("soltarInventario=" + soltarInventario);
      l.add("avisoMuerte=" + avisoMuerte);
      l.add("ascenso=" + ascenso);
      l.add("volverEnCama=" + volverEnCama);
      l.add("proteccionVolverSeg=" + proteccionVolverSeg);
      l.add("bendicionSeg=" + bendicionSeg);
      l.add(
         "# modoFantasma: aventura = el fantasma vuela, es invisible, nadie lo apunta y no puede tocar nada (solo usa sus dos clics). espectador = el modo espectador de siempre."
      );
      l.add("modoFantasma=" + modoFantasma);
      l.add("# correa: true = el fantasma no explora; acompaña a un jugador vivo (rueda del ratón o 1-9 para cambiar) y no se aleja más de radioFantasma bloques.");
      l.add("correa=" + correa);
      l.add("radioFantasma=" + radioFantasma);
      l.add("# cercaniaFantasma: si al morir no hay un jugador vivo a menos de estos bloques, el fantasma espera donde murió, moviéndose solo en zonaFantasma x zonaFantasma bloques.");
      l.add("cercaniaFantasma=" + cercaniaFantasma);
      l.add("zonaFantasma=" + zonaFantasma);
      l.add(
         "# fantasmaUsaObjetos: true = el fantasma puede usar lo que lleve en la mano (comer, lanzar, arco...). Bloques, cofres y mobs siguen vedados. (Con soltarInventario=true no lleva nada.)"
      );
      l.add("fantasmaUsaObjetos=" + fantasmaUsaObjetos);
      l.add("# muerteGlobal: al morir un jugador, a todos les suena el aviso y les sale la animación.");
      l.add("muerteGlobal=" + muerteGlobal);
      l.add("# Comandos opcionales sin la barra, ejecutados como el jugador (por ejemplo: scoreboard players add @s muertes 1).");
      l.add("alMorir=" + alMorir);
      l.add("alVolver=" + alVolver);
      l.add("# Peso de cada ángel dentro de su familia (más alto = sale más). Solo cambia los que quieras.");

      for (Tipos.Angel a : Tipos.TODOS) {
         l.add("peso." + a.id + "=" + a.peso);
      }

      try {
         Files.write(archivo, l);
      } catch (IOException e) {
         FabisafioAngeles.LOG.warn("No pude guardar {}", archivo, e);
      }
   }

   public static String poner(String clave, String v) {
      try {
         if (clave.startsWith("peso.")) {
            Tipos.Angel a = Tipos.porId(clave.substring(5));
            if (a == null) {
               return "No existe ese ángel";
            }

            a.peso = Math.max(0, Integer.parseInt(v.trim()));
            return null;
         } else {
            switch (clave) {
               case "activo":
                  activo = bool(v);
                  break;
               case "esperas":
                  int[] n = parsearEsperas(v);
                  if (n == null) {
                     return "esperas: una lista como 15s,30s,1m,1m30s,1h (de 1 a 40 valores, entre 1 s y 24 h)";
                  }

                  esperas = n;
                  break;
               case "esperaExtra":
                  esperaExtra = limitar(Integer.parseInt(v.trim()), 0, 20);
                  break;
               case "esperaFijaSeg":
                  esperaFijaSeg = Math.max(0, Integer.parseInt(v.trim()));
                  break;
               case "guardianBase":
                  guardianBase = Math.max(0.0, Math.min(100.0, dec(v)));
                  break;
               case "guardianPorMuerte":
                  guardianPorMuerte = Math.max(0.0, Math.min(100.0, dec(v)));
                  break;
               case "girarAutoSeg":
                  girarAutoSeg = Math.max(0, Integer.parseInt(v.trim()));
                  break;
               case "soltarInventario":
                  soltarInventario = bool(v);
                  break;
               case "avisoMuerte":
                  avisoMuerte = bool(v);
                  break;
               case "ascenso":
                  ascenso = bool(v);
                  break;
               case "volverEnCama":
                  volverEnCama = bool(v);
                  break;
               case "proteccionVolverSeg":
                  proteccionVolverSeg = limitar(Integer.parseInt(v.trim()), 0, 60);
                  break;
               case "bendicionSeg":
                  bendicionSeg = limitar(Integer.parseInt(v.trim()), 0, 600);
                  break;
               case "modoFantasma":
                  String m = v.trim().toLowerCase(Locale.ROOT);
                  if (!m.equals("aventura") && !m.equals("espectador")) {
                     return "modoFantasma solo admite: aventura o espectador";
                  }

                  modoFantasma = m;
                  break;
               case "fantasmaUsaObjetos":
                  fantasmaUsaObjetos = bool(v);
                  break;
               case "correa":
                  correa = bool(v);
                  break;
               case "radioFantasma":
                  radioFantasma = limitar(Integer.parseInt(v.trim()), 4, 128);
                  break;
               case "cercaniaFantasma":
                  cercaniaFantasma = limitar(Integer.parseInt(v.trim()), 0, 1000);
                  break;
               case "zonaFantasma":
                  zonaFantasma = limitar(Integer.parseInt(v.trim()), 2, 64);
                  break;
               case "muerteGlobal":
                  muerteGlobal = bool(v);
                  break;
               case "alMorir":
                  alMorir = limpiarCmd(v);
                  break;
               case "alVolver":
                  alVolver = limpiarCmd(v);
                  break;
               default:
                  return "Clave desconocida: " + clave;
            }

            return null;
         }
      } catch (NumberFormatException e) {
         return "Valor no válido para " + clave + ": " + v;
      }
   }

   public static String valor(String clave) {
      if (clave.startsWith("peso.")) {
         Tipos.Angel a = Tipos.porId(clave.substring(5));
         return a == null ? null : String.valueOf(a.peso);
      }

      return switch (clave) {
         case "activo" -> String.valueOf(activo);
         case "esperas" -> esperasTexto();
         case "esperaExtra" -> String.valueOf(esperaExtra);
         case "esperaFijaSeg" -> String.valueOf(esperaFijaSeg);
         case "guardianBase" -> String.valueOf(guardianBase);
         case "guardianPorMuerte" -> String.valueOf(guardianPorMuerte);
         case "girarAutoSeg" -> String.valueOf(girarAutoSeg);
         case "soltarInventario" -> String.valueOf(soltarInventario);
         case "avisoMuerte" -> String.valueOf(avisoMuerte);
         case "ascenso" -> String.valueOf(ascenso);
         case "volverEnCama" -> String.valueOf(volverEnCama);
         case "proteccionVolverSeg" -> String.valueOf(proteccionVolverSeg);
         case "bendicionSeg" -> String.valueOf(bendicionSeg);
         case "modoFantasma" -> modoFantasma;
         case "fantasmaUsaObjetos" -> String.valueOf(fantasmaUsaObjetos);
         case "correa" -> String.valueOf(correa);
         case "radioFantasma" -> String.valueOf(radioFantasma);
         case "cercaniaFantasma" -> String.valueOf(cercaniaFantasma);
         case "zonaFantasma" -> String.valueOf(zonaFantasma);
         case "muerteGlobal" -> String.valueOf(muerteGlobal);
         case "alMorir" -> alMorir;
         case "alVolver" -> alVolver;
         default -> null;
      };
   }

   public static List<String> claves() {
      List<String> l = new ArrayList<>(
         List.of(
            "activo",
            "esperas",
            "esperaExtra",
            "esperaFijaSeg",
            "guardianBase",
            "guardianPorMuerte",
            "girarAutoSeg",
            "soltarInventario",
            "avisoMuerte",
            "ascenso",
            "volverEnCama",
            "proteccionVolverSeg",
            "bendicionSeg",
            "modoFantasma",
            "fantasmaUsaObjetos",
            "correa",
            "radioFantasma",
            "cercaniaFantasma",
            "zonaFantasma",
            "muerteGlobal",
            "alMorir",
            "alVolver"
         )
      );

      for (Tipos.Angel a : Tipos.TODOS) {
         l.add("peso." + a.id);
      }

      return l;
   }

   private static boolean bool(String v) {
      String s = v.trim().toLowerCase(Locale.ROOT);
      return s.equals("true") || s.equals("on") || s.equals("si") || s.equals("sí") || s.equals("1");
   }

   private static double dec(String v) {
      return Double.parseDouble(v.trim().replace(',', '.'));
   }

   private static int limitar(int x, int a, int b) {
      return Math.max(a, Math.min(b, x));
   }

   private static String limpiarCmd(String v) {
      String s = v.trim();
      return s.startsWith("/") ? s.substring(1) : s;
   }

   public static String esperasTexto() {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < esperas.length; i++) {
         sb.append(i == 0 ? "" : ",").append(Tiempo.compacto(esperas[i]));
      }

      return sb.toString();
   }

   private static int[] parsearEsperas(String v) {
      String[] t = v.trim().split("[,;\\s]+");
      if (t.length >= 1 && t.length <= 40) {
         int[] r = new int[t.length];

         for (int i = 0; i < t.length; i++) {
            r[i] = Tiempo.parsear(t[i]);
            if (r[i] < 1 || r[i] > 86400) {
               return null;
            }
         }

         return r;
      } else {
         return null;
      }
   }

   public static int ciclo() {
      return esperas.length + esperaExtra;
   }

   public static int esperaSeg(int n) {
      if (esperaFijaSeg > 0) {
         return esperaFijaSeg;
      }

      int i = Math.floorMod(n, ciclo());
      return esperas[Math.min(i, esperas.length - 1)];
   }
}

