package fabisafio.bunker;

import java.util.BitSet;
import java.util.UUID;
import net.minecraft.entity.ItemEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Box;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;

final class Demolicion {
   private static final long PRESUPUESTO_NS = 4000000L;
   final Bunkers.Bunker bunker;
   final ServerWorld nivel;
   final UUID quien;
   private final BitSet solido;
   private final BitSet interior;
   private int y = Bunkers.SY - 1;
   private int z = 0;
   private int x = 0;
   private long visitadas = 0L;
   private final long total = (long) Bunkers.SX * Bunkers.SY * Bunkers.SZ;
   /** Si hay respaldo, en vez de dejar aire se devuelve el terreno original. */
   private final Respaldo respaldo;
   private int restaurados = 0;

   Demolicion(ServerWorld nivel, Bunkers.Bunker bunker, BitSet solido, BitSet interior, UUID quien, Respaldo respaldo) {
      this.respaldo = respaldo;
      this.nivel = nivel;
      this.bunker = bunker;
      this.solido = solido;
      this.interior = interior;
      this.quien = quien;
   }

   /** Devuelve el terreno original por partes (unos milisegundos por tick); el último paso borra lo que se cayó y el archivo. */
   private boolean restaurar() {
      long limite = System.nanoTime() + PRESUPUESTO_NS;
      BlockPos.Mutable pos = new BlockPos.Mutable();
      int n = this.respaldo.posiciones.size();
      int hechos = 0;
      while (this.restaurados < n) {
         this.respaldo.restaurar(this.nivel, this.restaurados++, pos);
         if ((++hechos & 127) == 0 && System.nanoTime() > limite) {
            break;
         }
      }
      if (hechos > 150) {
         this.nivel.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BLOCK_STONE_BREAK, SoundCategory.BLOCKS, 1.5F, 0.6F);
      }
      if (this.restaurados < n) {
         return false;
      }
      Box caja = new Box(this.bunker.ex(), this.bunker.ey(), this.bunker.ez(), this.bunker.ex() + Bunkers.SX, this.bunker.ey() + Bunkers.SY, this.bunker.ez() + Bunkers.SZ);
      for (ItemEntity it : this.nivel.getNonSpectatingEntities(ItemEntity.class, caja)) {
         it.discard();
      }
      Respaldo.borrar(this.nivel.getServer(), this.bunker);
      return true;
   }

   int porcentaje() {
      return (int)Math.min(99L, this.visitadas * 100L / this.total);
   }

   boolean paso() {
      if (this.respaldo != null) {
         return this.restaurar();
      }
      long limite = System.nanoTime() + 4000000L;
      BlockState aire = Blocks.AIR.getDefaultState();
      BlockPos.Mutable pos = new BlockPos.Mutable();
      int quitados = 0;
      double sx = 0.0;
      double sy = 0.0;
      double sz = 0.0;

      while (this.y >= 0) {
         int idx = (this.y * Bunkers.SZ + this.z) * Bunkers.SX + this.x;
         if (this.solido.get(idx) || this.interior.get(idx)) {
            pos.set(this.bunker.ex() + this.x, this.bunker.ey() + this.y, this.bunker.ez() + this.z);
            if (!this.nivel.getBlockState(pos).isAir()) {
               this.nivel.setBlockState(pos, aire, 18);
               quitados++;
               sx = pos.getX();
               sy = pos.getY();
               sz = pos.getZ();
            }
         }

         this.visitadas++;
         if (++this.x >= Bunkers.SX) {
            this.x = 0;
            if (++this.z >= Bunkers.SZ) {
               this.z = 0;
               this.y--;
            }
         }

         if ((this.visitadas & 255L) == 0L && System.nanoTime() > limite) {
            break;
         }
      }

      if (quitados > 150) {
         this.nivel.playSound(null, sx, sy, sz, SoundEvents.BLOCK_STONE_BREAK, SoundCategory.BLOCKS, 1.5F, 0.6F);
      }

      if (this.y >= 0) {
         return false;
      }

      Box caja = new Box(this.bunker.ex(), this.bunker.ey(), this.bunker.ez(), this.bunker.ex() + Bunkers.SX, this.bunker.ey() + Bunkers.SY, this.bunker.ez() + Bunkers.SZ);

      for (ItemEntity it : this.nivel.getNonSpectatingEntities(ItemEntity.class, caja)) {
         it.discard();
      }

      return true;
   }
}

