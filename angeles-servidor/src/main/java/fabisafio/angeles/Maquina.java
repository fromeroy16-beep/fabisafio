package fabisafio.angeles;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Formatting;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Maquina {
   private Maquina() {
   }

   public static double probGuardian(Datos.Jugador d) {
      return Math.max(0.0, Math.min(100.0, Config.guardianBase + d.sinGuardian * Config.guardianPorMuerte));
   }

   public static Tipos.Angel sortear(double pctGuardian) {
      ThreadLocalRandom r = ThreadLocalRandom.current();
      boolean guardian = r.nextDouble() * 100.0 < pctGuardian;
      int total = 0;

      for (Tipos.Angel a : Tipos.TODOS) {
         if (a.guardian == guardian) {
            total += a.peso;
         }
      }

      if (total <= 0) {
         guardian = !guardian;

         for (Tipos.Angel a : Tipos.TODOS) {
            if (a.guardian == guardian) {
               total += a.peso;
            }
         }

         if (total <= 0) {
            return Tipos.TODOS.get(0);
         }
      }

      int x = r.nextInt(total);
      int acum = 0;

      for (Tipos.Angel a : Tipos.TODOS) {
         if (a.guardian == guardian) {
            acum += a.peso;
            if (x < acum) {
               return a;
            }
         }
      }

      return Tipos.TODOS.get(0);
   }

   public static boolean girar(ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      if (d.fantasma && d.puedeGirar) {
         double pct = probGuardian(d);
         asignar(p, d, sortear(pct), true, (int)Math.round(pct));
         return true;
      } else {
         Red.aviso(p, "Ahora no puedes girar la máquina.", Formatting.RED);
         return false;
      }
   }

   public static void asignar(ServerPlayerEntity p, Datos.Jugador d, Tipos.Angel a, boolean contarSuerte, int pct) {
      d.angel = a.id;
      d.puedeGirar = false;
      d.anclaUsada = false;
      d.anclaA = null;
      d.anclaNombre = "";
      d.cdHabMs = 0L;
      if (contarSuerte) {
         d.sinGuardian = a.guardian ? 0 : d.sinGuardian + 1;
      }

      Datos.registro(
         d.nombre
            + " saca "
            + a.nombreCompleto()
            + " ("
            + a.rareza.nombre
            + ", "
            + a.familia()
            + ")"
            + (contarSuerte ? " con " + pct + " % de Guardián" : " [forzado]")
      );
      Datos.marcar();
      Red.info(p, a);
      Red.enviar(p, new MaquinaPayload(a.idx, pct, d.sinGuardian));
      Red.estado(p);
      if (!Red.puede(p, MaquinaPayload.ID)) {
         Formatting col = Red.color(a.rareza);
         Red.decir(p, "★ Tu ángel: " + a.nombreCompleto() + " · " + a.rareza.nombre + " · " + a.familia(), col);
         Red.decir(p, a.habilidad + ": " + a.detalle, Formatting.GRAY);
      }
   }
}

