package fabisafio.angeles.vista;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;

final class Icono {
   private static final Map<String, String[]> SPR = new HashMap<>();

   private Icono() {
   }

   private static final int[] C1 = {16052710, 9417960, 9167024, 12577279, 8382207, 16770138, 15267240, 16747069, 9069270, 10466559, 12862810, 16758876, 16769658, 16765503, 12101375, 13617592, 16773816, 16767400, 13624319};
   private static final int[] C2 = {16766042, 15266559, 16777215, 16777215, 16777215, 16775088, 16777215, 16765802, 16739286, 16773800, 16751242, 16773312, 10146047, 3135083, 16777215, 14238767, 16761395, 16738906, 16765503};

   static int total() {
      return C1.length;
   }

   static int c1(int idx) {
      return C1[Math.floorMod(idx, C1.length)];
   }

   static int c2(int idx) {
      return C2[Math.floorMod(idx, C2.length)];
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

   static void dibujar(DrawContext g, int x, int y, int px, int idx, double alpha) {
      dibujar(g, x, y, px, idx, alpha, Integer.MIN_VALUE, Integer.MAX_VALUE);
   }

   static void dibujar(DrawContext g, int x, int y, int px, int idx, double alpha, int yMin, int yMax) {
      String[] spr = SPR.get(String.valueOf(idx));
      if (spr == null) {
         spr = SPR.get("0");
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

                  int col = color(ch, c1(idx), c2(idx));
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
         "0",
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
         "1",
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
         "2",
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
         "3",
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
         "4",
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
         "5",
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
         "6",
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
         "7",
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
         "8",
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
         "9",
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
         "10",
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
         "11",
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
         "12",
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
         "13",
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
         "14",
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
         "15",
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
         "16",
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
         "17",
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
         "18",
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

