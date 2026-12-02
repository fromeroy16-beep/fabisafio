package fabisafio.angeles;

import java.util.ArrayList;
import java.util.List;

public final class Tipos {
   public static final List<Tipos.Angel> TODOS = new ArrayList<>();

   private static void ayuda(String id, String nombre, Tipos.Rareza r, int peso, int c1, int c2, int cd, String hab, String det) {
      TODOS.add(new Tipos.Angel(TODOS.size(), id, nombre, r, false, peso, c1, c2, 0, 0.0, cd, hab, det, "", ""));
   }

   private static void guardian(
      String id, String nombre, Tipos.Rareza r, int peso, int c1, int c2, int vidaHp, double inm, String det, String titulo, String efecto
   ) {
      TODOS.add(new Tipos.Angel(TODOS.size(), id, nombre, r, true, peso, c1, c2, vidaHp, inm, 0, "Ancla", det, titulo, efecto));
   }

   private Tipos() {
   }

   public static Tipos.Angel porId(String id) {
      if (id == null) {
         return null;
      }

      for (Tipos.Angel a : TODOS) {
         if (a.id.equals(id)) {
            return a;
         }
      }

      return null;
   }

   public static Tipos.Angel porIdx(int i) {
      return i >= 0 && i < TODOS.size() ? TODOS.get(i) : null;
   }

   public static List<String> ids() {
      List<String> l = new ArrayList<>();

      for (Tipos.Angel a : TODOS) {
         l.add(a.id);
      }

      return l;
   }

   static {
      ayuda("guarda", "Guarda", Tipos.Rareza.COMUN, 13, 16052710, 16766042, 40, "Bendición larga", "Resistencia I, Regeneración II (10 s)");
      ayuda("escudo", "Escudo", Tipos.Rareza.COMUN, 11, 9417960, 15266559, 45, "Escudo de luz", "+4 corazones de absorción (10 s)");
      ayuda("sanador", "Sanador", Tipos.Rareza.COMUN, 11, 9167024, 16777215, 45, "Curación", "+4 corazones, Regeneración II (5 s)");
      ayuda("viento", "Viento", Tipos.Rareza.POCO, 6, 12577279, 16777215, 40, "Ráfaga", "Empuja a los monstruos a 6 bloques");
      ayuda("escarcha", "Escarcha", Tipos.Rareza.POCO, 5, 8382207, 16777215, 45, "Congelar", "Lentitud IV a monstruos a 8 bloques (4 s)");
      ayuda("tormenta", "Tormenta", Tipos.Rareza.POCO, 6, 16770138, 16775088, 30, "Impulso", "Velocidad III, Salto II (6 s)");
      ayuda("faro", "Faro", Tipos.Rareza.POCO, 5, 15267240, 16777215, 60, "Faro", "Visión nocturna (60 s); monstruos a 24 bloques brillan (10 s)");
      ayuda("fenix", "Fénix", Tipos.Rareza.RARO, 5, 16747069, 16765802, 60, "Llamarada", "Prende a monstruos a 5 bloques; Resistencia al fuego (30 s)");
      ayuda("sombra", "Sombra", Tipos.Rareza.RARO, 4, 9069270, 16739286, 60, "Velo", "Invisibilidad (10 s); los monstruos cercanos te olvidan");
      ayuda("juicio", "Juicio", Tipos.Rareza.RARO, 4, 10466559, 16773800, 60, "Juicio", "4 corazones de daño a los 3 monstruos más cercanos");
      guardian(
         "caido",
         "Caído",
         Tipos.Rareza.EPICO,
         4,
         12862810,
         16751242,
         4,
         2.5,
         "2 corazones, Fuerza II (15 s), Velocidad II (10 s)",
         "¡MUERTE EVITADA!",
         "Fuerza II y Velocidad II"
      );
      guardian(
         "hogar",
         "Hogar",
         Tipos.Rareza.EPICO,
         4,
         16758876,
         16773312,
         8,
         2.5,
         "4 corazones; te lleva a tu cama o al spawn",
         "¡MUERTE EVITADA!",
         "Te llevamos a casa"
      );
      guardian(
         "estelar",
         "Estelar",
         Tipos.Rareza.EPICO,
         5,
         16769658,
         10146047,
         20,
         2.5,
         "Vida completa, Resistencia I (10 s)",
         "¡MUERTE EVITADA!",
         "Vida completa y Resistencia"
      );
      guardian(
         "totem",
         "Tótem",
         Tipos.Rareza.EPICO,
         5,
         16765503,
         3135083,
         8,
         2.5,
         "4 corazones, Regeneración II (45 s), Absorción II (5 s), Resistencia al fuego (40 s)",
         "¡MUERTE EVITADA!",
         "Efectos de tótem"
      );
      guardian(
         "cronos",
         "Cronos",
         Tipos.Rareza.EPICO,
         4,
         12101375,
         16777215,
         8,
         2.5,
         "4 corazones; vuelves 6 s atrás (salva del vacío y /kill)",
         "¡MUERTE EVITADA!",
         "Vuelves 6 s atrás"
      );
      guardian(
         "centinela",
         "Centinela",
         Tipos.Rareza.EPICO,
         3,
         13617592,
         14238767,
         8,
         2.5,
         "4 corazones; golem de hierro aliado (30 s)",
         "¡MUERTE EVITADA!",
         "Un golem pelea por ti"
      );
      guardian(
         "arcangel",
         "Arcángel",
         Tipos.Rareza.LEYENDA,
         2,
         16773816,
         16761395,
         20,
         5.0,
         "Vida completa, 5 s sin daño, Absorción III; aviso a todos",
         "¡UN ARCÁNGEL HA DESCENDIDO!",
         "Vida completa y 5 s sin daño"
      );
      guardian(
         "serafin",
         "Serafín",
         Tipos.Rareza.LEYENDA,
         2,
         16767400,
         16738906,
         10,
         2.5,
         "5 corazones; Regeneración II, Resistencia I (10 s) a jugadores a 32 bloques",
         "¡BENDICIÓN DE GRUPO!",
         "Bendición para todos los cercanos"
      );
      guardian(
         "valquiria",
         "Valquiria",
         Tipos.Rareza.LEYENDA,
         1,
         13624319,
         16765503,
         8,
         2.5,
         "4 corazones; vuelve un fantasma",
         "¡UN FANTASMA VUELVE!",
         "Vuelve un fantasma"
      );
   }

   public static final class Angel {
      public final int idx;
      public final String id;
      public final String nombre;
      public final String habilidad;
      public final String detalle;
      public final String titulo;
      public final String efecto;
      public final Tipos.Rareza rareza;
      public final boolean guardian;
      public int peso;
      public final int c1;
      public final int c2;
      public final int vidaHp;
      public final double inm;
      public final int cd;

      Angel(
         int idx,
         String id,
         String nombre,
         Tipos.Rareza rareza,
         boolean guardian,
         int peso,
         int c1,
         int c2,
         int vidaHp,
         double inm,
         int cd,
         String habilidad,
         String detalle,
         String titulo,
         String efecto
      ) {
         this.idx = idx;
         this.id = id;
         this.nombre = nombre;
         this.rareza = rareza;
         this.guardian = guardian;
         this.peso = peso;
         this.c1 = c1;
         this.c2 = c2;
         this.vidaHp = vidaHp;
         this.inm = inm;
         this.cd = cd;
         this.habilidad = habilidad;
         this.detalle = detalle;
         this.titulo = titulo;
         this.efecto = efecto;
      }

      public boolean legendario() {
         return this.rareza == Tipos.Rareza.LEYENDA;
      }

      public String nombreCompleto() {
         return this.id.equals("arcangel") ? "Arcángel" : "Ángel " + this.nombre;
      }

      public String familia() {
         return this.guardian ? "Guardián" : "Ayudante";
      }
   }

   public enum Rareza {
      COMUN("Común", 11187143),
      POCO("Poco común", 6279306),
      RARO("Raro", 5941759),
      EPICO("Épico", 12744703),
      LEYENDA("Legendario", 16761395);

      public final String nombre;
      public final int color;

      Rareza(String nombre, int color) {
         this.nombre = nombre;
         this.color = color;
      }
   }
}

