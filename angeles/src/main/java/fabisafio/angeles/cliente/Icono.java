package fabisafio.angeles.cliente;

import fabisafio.angeles.Tipos;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;

final class Icono {
   private static final Map<String, String[]> SPR = new HashMap<>();

   private Icono() {
   }

   static int mezcla(int a, int b, double t) {
      int r = (int)Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = (int)Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = (int)Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static int color(char c, int c1, int c2) {
      return switch (c) {
         case 'M' -> 7041925;
         default -> -1;
         case 'W' -> 16316671;
         case 'a' -> c1;
         case 'b' -> 5941759;
         case 'c' -> 8382207;
         case 'd' -> mezcla(c1, 0, 0.5);
         case 'g' -> 6279306;
         case 'h' -> c2;
         case 'k' -> 2831184;
         case 'l' -> mezcla(c1, 16777215, 0.45);
         case 'm' -> 13160155;
         case 'n' -> 9067051;
         case 'o' -> 16752448;
         case 'p' -> 10771711;
         case 'r' -> 15026253;
         case 's' -> 16045750;
         case 'w' -> mezcla(c1, 1382963, 0.45);
         case 'y' -> 16770138;
      };
   }

   static void dibujar(DrawContext g, int x, int y, int px, Tipos.Angel a, double alpha) {
      dibujar(g, x, y, px, a, alpha, Integer.MIN_VALUE, Integer.MAX_VALUE);
   }

   static void dibujar(DrawContext g, int x, int y, int px, Tipos.Angel a, double alpha, int yMin, int yMax) {
      String[] spr = SPR.get(a.id);
      if (spr == null) {
         spr = SPR.get("guarda");
      }

      int ia = (int)Math.round(Math.max(0.0, Math.min(1.0, alpha)) * 255.0);
      if (ia >= 5) {
         for (int r = 0; r < spr.length; r++) {
            int y1 = y + r * px;
            int y2 = y1 + px;
            if (y2 > yMin && y1 < yMax) {
               y1 = Math.max(y1, yMin);
               y2 = Math.min(y2, yMax);
               String fila = spr[r];
               int c = 0;

               while (c < fila.length()) {
                  char ch = fila.charAt(c);
                  int fin = c;

                  while (fin < fila.length() && fila.charAt(fin) == ch) {
                     fin++;
                  }

                  int col = color(ch, a.c1, a.c2);
                  if (col >= 0) {
                     g.fill(x + c * px, y1, x + fin * px, y2, ia << 24 | col);
                  }

                  c = fin;
               }
            }
         }
      }
   }

   static {
      SPR.put(
         "guarda",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            ".......kk.......",
            "......kaak......",
            "......kaak......",
            "..wwkkkaakkkww..",
            ".wwwaaaaaaaawww.",
            "wwwwaaaaaaaawwww",
            "wwwwkkkaakkkwwww",
            ".www..kaak..www.",
            "..ww..kaak..ww..",
            "...w.khhhhk.w...",
            "......khhk......",
            ".......kk.......",
            "................"
         }
      );
      SPR.put(
         "escudo",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "....kkkkkkkk....",
            "....kaaWWaak....",
            "..wwkaaWWaakww..",
            ".wwwkWWWWWWkwww.",
            "wwwwkaaWWaakwwww",
            "wwwwkaaWWaakwwww",
            ".www.kaaaak.www.",
            "..ww.kaaaak.ww..",
            "...w..kaak..w...",
            ".......kk.......",
            "................",
            "................"
         }
      );
      SPR.put(
         "sanador",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".....kk..kk.....",
            "....kaakkaak....",
            "..wwaaaaaaaaww..",
            ".wwwaaaWWaaawww.",
            "wwwwaaWWWWaawwww",
            "wwwwaaaWWaaawwww",
            ".wwwkaaaaaakwww.",
            "..ww.kaaaak.ww..",
            "...w..kaak..w...",
            ".......kk.......",
            "................",
            "................"
         }
      );
      SPR.put(
         "viento",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "......kkkkk.....",
            ".....kaaaaak....",
            "....kakkkkka....",
            "..wwkkkkkkaaww..",
            ".wwwaaaaaaakwww.",
            "wwwwkkkkkkkkwwww",
            "wwwwkaaaaaaawwww",
            ".wwwakkkkkkawww.",
            "..wwakkkkkakww..",
            "...wkaaaaak.w...",
            ".....kkkkk......",
            "................",
            "................"
         }
      );
      SPR.put(
         "escarcha",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".......kk.......",
            ".....kkcckk.....",
            "..wwkckcckckww..",
            ".wwwkkcccckkwww.",
            "wwwwccccccccwwww",
            "wwwwccccccccwwww",
            ".wwwkkcccckkwww.",
            "..wwkckcckckww..",
            "...w.kkcckk.w...",
            ".......kk.......",
            "................",
            "................"
         }
      );
      SPR.put(
         "tormenta",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".........kkk....",
            "........kaaa....",
            "..ww...kaaakww..",
            ".www..kaaakkwww.",
            "wwww.kaaaaaawwww",
            "wwww..kkkaakwwww",
            ".www...kaak.www.",
            "..ww..kaak..ww..",
            "...w.kaak...w...",
            "......kk........",
            "................",
            "................"
         }
      );
      SPR.put(
         "faro",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            ".......kk.......",
            ".....kkhhkk.....",
            "....khkhhkhk....",
            "..ww.kaaaak.ww..",
            ".www.kaWWak.www.",
            "wwww.kaaaak.wwww",
            "wwww..kaak..wwww",
            ".www.kaaaak.www.",
            "..ww.kaaaak.ww..",
            "...w.kkkkkk.w...",
            "................",
            "................",
            "................"
         }
      );
      SPR.put(
         "fenix",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "........k.......",
            ".......kok......",
            "......kookk.....",
            "..ww.koookokww..",
            ".wwwkooooookwww.",
            "wwwwkooyyookwwww",
            "wwwwoooyyooowwww",
            ".wwwoooyyooowww.",
            "..wwkoyyyyokww..",
            "...w.koyyok.w...",
            "......kkkk......",
            "................",
            "................"
         }
      );
      SPR.put(
         "sombra",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "......kkkk......",
            ".....kaaaak.....",
            "..wwkaaaaaakww..",
            ".wwwaaWWWWaawww.",
            "wwwwaWWkkWWawwww",
            "wwwwaWWkkWWawwww",
            ".wwwaaWWWWaawww.",
            "..wwkaaaaaakww..",
            "...w.kaaaak.w...",
            "......kkkk......",
            "................",
            "................"
         }
      );
      SPR.put(
         "juicio",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            ".....kkkkkk.....",
            "....khhhhhhk....",
            ".....kknnkk.....",
            "..ww..khhk..ww..",
            ".www..kmmk..www.",
            "wwww..kmmk..wwww",
            "wwww..kmmk..wwww",
            ".www..kmmk..www.",
            "..ww.kmWWmk.ww..",
            "...w..kmmk..w...",
            ".......kmk......",
            "........k.......",
            "................"
         }
      );
      SPR.put(
         "caido",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".....kk..kk.....",
            "....krrkkrrk....",
            "..wwrrrrrrrrww..",
            ".wwwrrrkkrrrwww.",
            "wwwwrrrrkrrrwwww",
            "wwwwkrrkkrrkwwww",
            ".www.krrkrk.www.",
            "..ww..krrk..ww..",
            "...w...kk...w...",
            "................",
            "................",
            "................"
         }
      );
      SPR.put(
         "hogar",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            ".......kk.......",
            "......kaak......",
            ".....kaaaak.....",
            "..wwkaaaaaakww..",
            ".wwwaaaaaaaawww.",
            "wwwwkWWWWWWkwwww",
            "wwwwkWyWWyWkwwww",
            ".wwwkWWWWWWkwww.",
            "..wwkWWnnWWkww..",
            "...wkWWnnWWkw...",
            ".....kkkkkk.....",
            "................",
            "................"
         }
      );
      SPR.put(
         "estelar",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".......kk.......",
            "......kaak......",
            "..wwkkkaakkkww..",
            ".wwwaaaaaaaawww.",
            "wwwwkaaaaaakwwww",
            "wwww.kaaaak.wwww",
            ".www.kaaaak.www.",
            "..wwkaakkaakww..",
            "...wkak..kakw...",
            ".....k....k.....",
            "................",
            "................"
         }
      );
      SPR.put(
         "totem",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "......kkkk......",
            ".....kaaaak.....",
            "..wwkaakkaakww..",
            ".wwwaaaaaaaawww.",
            "wwwwkaaggaakwwww",
            "wwww.kaggak.wwww",
            ".www.kaaaak.www.",
            "..ww.kakkak.ww..",
            "...wkaakkaakw...",
            ".....kk..kk.....",
            "................",
            "................"
         }
      );
      SPR.put(
         "cronos",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "......kkkk......",
            ".....kaaaak.....",
            "..wwkaWWWWakww..",
            ".wwwaWWWkWWawww.",
            "wwwwaWWWkWWawwww",
            "wwwwaWWWkkWawwww",
            ".wwwaWWWWWWawww.",
            "..wwkaWWWWakww..",
            "...w.kaaaak.w...",
            "......kkkk......",
            "................",
            "................"
         }
      );
      SPR.put(
         "centinela",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            ".....kkkkkk.....",
            "....kaaaaaak....",
            "..wwaaaaaaaaww..",
            ".wwwahhaahhawww.",
            "wwwwaaaaaaaawwww",
            "wwwwaaadaaaawwww",
            ".wwwaaaddaaawww.",
            "..wwaaaddaaaww..",
            "...wkaaaaaakw...",
            ".....kkkkkk.....",
            "................",
            "................"
         }
      );
      SPR.put(
         "arcangel",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            ".......kk.......",
            "......khhk......",
            "......khhk......",
            "..ww..kaak..ww..",
            ".www.kkaakk.www.",
            "wwwwkhhhhhhkwwww",
            "wwww.kkaakk.wwww",
            ".www..kaak..www.",
            "..ww..kaak..ww..",
            "...w.khhhhk.w...",
            "......khhk......",
            ".......kk.......",
            "................"
         }
      );
      SPR.put(
         "serafin",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "....k..kk..k....",
            "....hkkhhkkh....",
            "..wwkhkhhkhkww..",
            ".wwwkkaaaakkwww.",
            "wwwwhhaaaahhwwww",
            "wwwwhhaaaahhwwww",
            ".wwwkkaaaakkwww.",
            "..wwkhkhhkhkww..",
            "...whkkhhkkhw...",
            "....k..kk..k....",
            "................",
            "................"
         }
      );
      SPR.put(
         "valquiria",
         new String[]{
            "......hhhh......",
            ".....h....h.....",
            "......hhhh......",
            "................",
            "....k......k....",
            "....hk....kh....",
            "..wwhhkkkkhhww..",
            ".wwwkhaaaahkwww.",
            "wwwwkaaaaaakwwww",
            "wwwwkakkkkakwwww",
            ".wwwkaaaaaakwww.",
            "..wwkaaaaaakww..",
            "...w.kaaaak.w...",
            "......kkkk......",
            "................",
            "................"
         }
      );
   }
}

