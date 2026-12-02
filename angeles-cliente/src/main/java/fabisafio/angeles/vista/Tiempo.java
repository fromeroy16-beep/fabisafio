package fabisafio.angeles.vista;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Tiempo {
   private static final Pattern COMPACTO = Pattern.compile("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?$");

   private Tiempo() {
   }

   public static String reloj(long seg) {
      seg = Math.max(0L, seg);
      return seg >= 3600L
         ? String.format(Locale.ROOT, "%d:%02d:%02d", seg / 3600L, seg % 3600L / 60L, seg % 60L)
         : String.format(Locale.ROOT, "%02d:%02d", seg / 60L, seg % 60L);
   }

   public static String duracion(long seg) {
      seg = Math.max(0L, seg);
      long h = seg / 3600L;
      long m = seg % 3600L / 60L;
      long s = seg % 60L;
      StringBuilder sb = new StringBuilder();
      if (h > 0L) {
         sb.append(h).append(" h");
      }

      if (m > 0L) {
         sb.append(sb.length() > 0 ? " " : "").append(m).append(" m");
      }

      if (s > 0L || sb.length() == 0) {
         sb.append(sb.length() > 0 ? " " : "").append(s).append(" s");
      }

      return sb.toString();
   }

   public static String compacto(long seg) {
      return duracion(seg).replace(" ", "");
   }

   public static int parsear(String texto) {
      String t = texto.trim().toLowerCase(Locale.ROOT);
      if (t.isEmpty()) {
         return -1;
      }

      try {
         if (t.chars().allMatch(Character::isDigit)) {
            return Integer.parseInt(t);
         }

         Matcher m = COMPACTO.matcher(t);
         if (!m.matches()) {
            return -1;
         }

         long h = m.group(1) == null ? 0L : Long.parseLong(m.group(1));
         long mi = m.group(2) == null ? 0L : Long.parseLong(m.group(2));
         long s = m.group(3) == null ? 0L : Long.parseLong(m.group(3));
         long total = h * 3600L + mi * 60L + s;
         return total > 2147483647L ? -1 : (int)total;
      } catch (NumberFormatException e) {
         return -1;
      }
   }
}

