package fabisafio.bunker;

import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryWrapper;

public class PuertaBunkerBE extends BlockEntity {
   public static final int DURACION = 60;
   private boolean alimentada;
   private long cierraEn = -1L;
   private long abreEn = -1L;
   public float progreso;
   public float anterior;
   private boolean iniciada;

   public PuertaBunkerBE(BlockPos pos, BlockState state) {
      super(PuertaBunker.BE, pos, state);
   }

   public static void tickCliente(World level, BlockPos pos, BlockState state, PuertaBunkerBE be) {
      float meta = state.get(PuertaBunkerBloque.OPEN) ? 1.0F : 0.0F;
      if (!be.iniciada) {
         be.iniciada = true;
         be.progreso = meta;
         be.anterior = meta;
      } else {
         be.anterior = be.progreso;
         float paso = 0.016666668F;
         if (be.progreso < meta) {
            be.progreso = Math.min(meta, be.progreso + paso);
         } else if (be.progreso > meta) {
            be.progreso = Math.max(meta, be.progreso - paso);
         }
      }
   }

   public boolean estaAlimentada() {
      return this.alimentada;
   }

   public void setAlimentada(boolean valor) {
      this.alimentada = valor;
      this.markDirty();
   }

   public long cierraEn() {
      return this.cierraEn;
   }

   public void setCierraEn(long v) {
      if (this.cierraEn != v) {
         this.cierraEn = v;
         this.markDirty();
      }
   }

   public long abreEn() {
      return this.abreEn;
   }

   public void setAbreEn(long v) {
      if (this.abreEn != v) {
         this.abreEn = v;
         this.markDirty();
      }
   }

   protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
      super.writeNbt(tag, registros);
      tag.putBoolean("Alimentada", this.alimentada);
      tag.putLong("CierraEn", this.cierraEn);
      tag.putLong("AbreEn", this.abreEn);
   }

   protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
      super.readNbt(tag, registros);
      this.alimentada = tag.getBoolean("Alimentada");
      this.cierraEn = tag.contains("CierraEn") ? tag.getLong("CierraEn") : -1L;
      this.abreEn = tag.contains("AbreEn") ? tag.getLong("AbreEn") : -1L;
   }
}

