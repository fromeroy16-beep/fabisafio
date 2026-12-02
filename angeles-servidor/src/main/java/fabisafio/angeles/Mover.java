package fabisafio.angeles;

import java.util.Locale;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.Heightmap;
import net.minecraft.server.MinecraftServer;

public final class Mover {
   private Mover() {
   }

   public static Identifier dimension(ServerPlayerEntity p) {
      return p.getWorld().getRegistryKey().getValue();
   }

   public static void a(MinecraftServer server, ServerPlayerEntity p, Identifier dim, double x, double y, double z, float yaw, float pitch) {
      if (dimension(p).equals(dim)) {
         p.networkHandler.requestTeleport(x, y, z, yaw, pitch);
      } else {
         String cmd = String.format(Locale.ROOT, "execute in %s run tp %s %.3f %.3f %.3f %.2f %.2f", dim, p.getUuidAsString(), x, y, z, yaw, pitch);
         server.getCommandManager().executeWithPrefix(server.getCommandSource(), cmd);
      }
   }

   private static boolean libre(ServerWorld w, BlockPos pos) {
      return w.getBlockState(pos).getCollisionShape(w, pos).isEmpty();
   }

   public static void aSitioSeguro(MinecraftServer server, ServerPlayerEntity p) {
      ServerWorld w = (ServerWorld)p.getWorld();
      if (p.getY() < w.getBottomY() + 1) {
         alSpawn(server, p);
      } else {
         BlockPos b = p.getBlockPos();

         for (int i = 0; i < 64; i++) {
            BlockPos pie = new BlockPos(b.getX(), b.getY() + i, b.getZ());
            if (libre(w, pie) && libre(w, pie.up())) {
               if (i > 0) {
                  a(server, p, dimension(p), p.getX(), b.getY() + i, p.getZ(), p.getYaw(), p.getPitch());
               }

               return;
            }
         }

         alSpawn(server, p);
      }
   }

   public static void alSpawn(MinecraftServer server, ServerPlayerEntity p) {
      ServerWorld ow = server.getOverworld();
      BlockPos s = ow.getSpawnPos();
      int y = ow.getTopY(Heightmap.Type.MOTION_BLOCKING, s.getX(), s.getZ());
      a(server, p, ow.getRegistryKey().getValue(), s.getX() + 0.5, y, s.getZ() + 0.5, p.getYaw(), 0.0F);
   }

   public static boolean aCama(MinecraftServer server, ServerPlayerEntity p) {
      BlockPos cama = p.getSpawnPointPosition();
      if (cama != null) {
         RegistryKey<World> clave = p.getSpawnPointDimension();
         ServerWorld w = server.getWorld(clave);
         if (w != null && w.getBlockState(cama).isIn(BlockTags.BEDS)) {
            a(server, p, clave.getValue(), cama.getX() + 0.5, cama.getY() + 0.6, cama.getZ() + 0.5, p.getYaw(), 0.0F);
            return true;
         }
      }

      alSpawn(server, p);
      return false;
   }
}

