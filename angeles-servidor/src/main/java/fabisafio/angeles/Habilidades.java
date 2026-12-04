package fabisafio.angeles;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Formatting;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.util.math.Box;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.server.MinecraftServer;

public final class Habilidades {
   private static final Map<UUID, Long> BENDECIDO = new HashMap<>();
   /** Cuánto hay que mantener el clic derecho para soltar el ancla (así no se suelta por pulsar sin querer). */
   public static final int SOLTAR_SEG = 2;
   private static final Map<UUID, long[]> SOLTANDO = new HashMap<>();
   /** Lo que hace la bendición (clic izquierdo); es el mismo texto que se muestra al jugador. */
   public static final String BENDICION_TXT = "Resistencia I y Regeneración II durante 5 s al jugador al que apuntas";

   private Habilidades() {
   }

   public static ServerPlayerEntity apuntado(ServerPlayerEntity yo) {
      Vec3d o = yo.getEyePos();
      Vec3d dir = yo.getRotationVec(1.0F);
      ServerPlayerEntity mejor = null;
      double mejorCos = Math.cos(Math.toRadians(8.0));

      for (ServerPlayerEntity q : ((ServerWorld)yo.getWorld()).getPlayers()) {
         if (q != yo && !q.isSpectator() && q.isAlive()) {
            Datos.Jugador dq = Datos.existente(q.getUuidAsString());
            if (dq == null || !dq.fantasma) {
               Vec3d v = q.getPos().add(0.0, q.getHeight() * 0.5, 0.0).subtract(o);
               double dist = v.length();
               if (!(dist < 0.5) && !(dist > 96.0)) {
                  double cos = v.dotProduct(dir) / dist;
                  if (cos > mejorCos) {
                     mejorCos = cos;
                     mejor = q;
                  }
               }
            }
         }
      }

      return mejor;
   }

   private static long seg(long ms) {
      return Math.max(1L, (ms + 999L) / 1000L);
   }

   private static void brillo(ServerPlayerEntity t, String sonido, float tono) {
      ServerWorld w = (ServerWorld)t.getWorld();
      w.spawnParticles(ParticleTypes.END_ROD, t.getX(), t.getY() + 1.0, t.getZ(), 18, 0.4, 0.8, 0.4, 0.03);
      SoundEvent s = ModSonidos.vanilla(sonido);
      if (s != null) {
         w.playSound(null, t.getX(), t.getY(), t.getZ(), s, SoundCategory.PLAYERS, 0.7F, tono);
      }
   }

   public static boolean bendecir(MinecraftServer server, ServerPlayerEntity g, ServerPlayerEntity obj) {
      Datos.Jugador d = Datos.de(g);
      long ahora = System.currentTimeMillis();
      if (!d.fantasma) {
         Red.aviso(g, "Solo los fantasmas pueden bendecir.", Formatting.RED);
         return false;
      } else if (ahora < d.cdBendMs) {
         Red.aviso(g, "Bendición lista en " + seg(d.cdBendMs - ahora) + " s", Formatting.RED);
         return false;
      } else if (obj == null) {
         Red.aviso(g, "Apunta a un jugador vivo", Formatting.RED);
         return false;
      } else {
         BENDECIDO.values().removeIf(t -> t < ahora);
         Long hasta = BENDECIDO.get(obj.getUuid());
         if (hasta != null && ahora < hasta) {
            Red.aviso(g, obj.getName().getString() + " ya fue bendecido hace poco", Formatting.RED);
            return false;
         } else {
            obj.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0));
            obj.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
            long cd = Config.bendicionSeg * 1000L;
            BENDECIDO.put(obj.getUuid(), ahora + cd);
            d.cdBendMs = ahora + cd;
            Datos.marcar();
            brillo(obj, "entity.player.levelup", 1.5F);
            Red.aviso(obj, "✦ Bendición: Resistencia I, Regeneración II (5 s)", Formatting.GOLD);
            Red.aviso(g, "Bendijiste a " + obj.getName().getString(), Formatting.GREEN);
            Red.estado(g);
            return true;
         }
      }
   }

   public static boolean ancla(MinecraftServer server, ServerPlayerEntity g, ServerPlayerEntity obj) {
      Datos.Jugador d = Datos.de(g);
      Tipos.Angel a = Tipos.porId(d.angel);
      if (!d.fantasma || a == null || !a.guardian) {
         Red.aviso(g, "Solo un Guardián fantasma tiene Ancla.", Formatting.RED);
         return false;
      }

      if (d.anclaUsada) {
         Red.aviso(g, "Ancla gastada", Formatting.RED);
         return false;
      }

      if (d.anclaA != null) {
         Red.aviso(g, "Ya estás anclado a " + d.anclaNombre + ". Mantén clic derecho " + SOLTAR_SEG + " s para soltarlo", Formatting.RED);
         return false;
      }

      if (obj == null) {
         Red.aviso(g, "Apunta a un jugador", Formatting.RED);
         return false;
      }

      d.anclaA = obj.getUuidAsString();
      d.anclaNombre = obj.getName().getString();
      Datos.marcar();
      Datos.registro(d.nombre + " (" + a.nombreCompleto() + ") ancla a " + d.anclaNombre);
      ServerWorld w = (ServerWorld)obj.getWorld();
      w.spawnParticles(ParticleTypes.END_ROD, obj.getX(), obj.getY() + 2.1, obj.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
      Red.aviso(g, "⚓ Anclado a " + d.anclaNombre, Formatting.GOLD);
      Red.estado(g);
      return true;
   }

   /**
    * El cliente avisa en cada tick mientras mantiene el clic derecho. Solo se suelta el ancla si el aviso llega seguido
    * durante {@link #SOLTAR_SEG} segundos; un clic suelto o pulsar muchas veces no hace nada.
    */
   public static void mantenerSoltar(ServerPlayerEntity g) {
      Datos.Jugador d = Datos.de(g);
      UUID u = g.getUuid();
      if (!d.fantasma || d.anclaA == null) {
         SOLTANDO.remove(u);
         return;
      }

      long ahora = System.currentTimeMillis();
      long[] t = SOLTANDO.get(u);
      if (t == null || ahora - t[1] > 400L) {
         t = new long[]{ahora, ahora};
         SOLTANDO.put(u, t);
      } else {
         t[1] = ahora;
      }

      if (ahora - t[0] >= SOLTAR_SEG * 1000L - 100L) {
         SOLTANDO.remove(u);
         soltar(g);
      }
   }

   public static boolean soltar(ServerPlayerEntity g) {
      SOLTANDO.remove(g.getUuid());
      Datos.Jugador d = Datos.de(g);
      if (d.anclaA == null) {
         Red.aviso(g, "No tienes el ancla puesta.", Formatting.RED);
         return false;
      } else {
         Red.aviso(g, "Ancla soltada (" + d.anclaNombre + ")", Formatting.YELLOW);
         d.anclaA = null;
         d.anclaNombre = "";
         Datos.marcar();
         Red.estado(g);
         return true;
      }
   }

   public static boolean habilidad(MinecraftServer server, ServerPlayerEntity g, ServerPlayerEntity obj) {
      Datos.Jugador d = Datos.de(g);
      Tipos.Angel a = Tipos.porId(d.angel);
      long ahora = System.currentTimeMillis();
      if (!d.fantasma || a == null || a.guardian) {
         Red.aviso(g, "Solo un Ayudante fantasma tiene habilidad.", Formatting.RED);
         return false;
      } else if (ahora < d.cdHabMs) {
         Red.aviso(g, a.habilidad + " lista en " + seg(d.cdHabMs - ahora) + " s", Formatting.RED);
         return false;
      } else if (obj == null) {
         Red.aviso(g, "Apunta a un jugador vivo", Formatting.RED);
         return false;
      } else {
         aplicar(a, obj);
         d.cdHabMs = ahora + a.cd * 1000L;
         Datos.marcar();
         Datos.registro(d.nombre + " usa " + a.habilidad + " (" + a.nombreCompleto() + ") sobre " + obj.getName().getString());
         Red.aviso(obj, "✦ " + a.nombreCompleto() + ": " + a.habilidad, Formatting.GOLD);
         Red.aviso(g, a.habilidad + " sobre " + obj.getName().getString(), Formatting.GREEN);
         Red.estado(g);
         return true;
      }
   }

   private static List<MobEntity> monstruos(ServerWorld w, Vec3d c, double r) {
      Box caja = new Box(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
      return w.getEntitiesByClass(
         MobEntity.class, caja, m -> m instanceof Monster && m.isAlive() && m.squaredDistanceTo(c.x, c.y, c.z) <= r * r
      );
   }

   private static void aplicar(Tipos.Angel a, ServerPlayerEntity t) {
      ServerWorld w = (ServerWorld)t.getWorld();
      Vec3d c = t.getPos();
      switch (a.id) {
         case "guarda":
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 0));
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1));
            break;
         case "escudo":
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 1));
            break;
         case "sanador":
            t.heal(8.0F);
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
            w.spawnParticles(ParticleTypes.HEART, t.getX(), t.getY() + 1.6, t.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
            break;
         case "viento":
            for (MobEntity m : monstruos(w, c, 6.0)) {
               Vec3d v = m.getPos().subtract(c);
               double l = Math.max(0.1, Math.sqrt(v.x * v.x + v.z * v.z));
               m.addVelocity(v.x / l * 1.4, 0.5, v.z / l * 1.4);
            }

            w.spawnParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.5, t.getZ(), 40, 1.5, 0.3, 1.5, 0.15);
            break;
         case "escarcha":
            for (MobEntity m : monstruos(w, c, 8.0)) {
               m.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 3));
            }

            w.spawnParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1.0, t.getZ(), 50, 3.0, 1.0, 3.0, 0.05);
            break;
         case "tormenta":
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 2));
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 120, 1));
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, t.getX(), t.getY() + 1.0, t.getZ(), 25, 0.5, 0.8, 0.5, 0.2);
            break;
         case "faro":
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0));

            for (MobEntity m : monstruos(w, c, 24.0)) {
               m.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 200, 0));
            }
            break;
         case "fenix":
            for (MobEntity m : monstruos(w, c, 5.0)) {
               m.setOnFireFor(5.0F);
            }

            t.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 600, 0));
            w.spawnParticles(ParticleTypes.FLAME, t.getX(), t.getY() + 0.5, t.getZ(), 50, 2.0, 0.5, 2.0, 0.05);
            break;
         case "sombra":
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 200, 0));

            for (MobEntity m : monstruos(w, c, 20.0)) {
               if (m.getTarget() == t) {
                  m.setTarget(null);
               }
            }
            break;
         case "juicio":
            List<MobEntity> l = monstruos(w, c, 10.0);
            l.sort(Comparator.comparingDouble(mx -> mx.squaredDistanceTo(t)));

            for (int i = 0; i < Math.min(3, l.size()); i++) {
               MobEntity m = l.get(i);
               m.damage(w.getDamageSources().magic(), 8.0F);

               for (int k = 0; k < 6; k++) {
                  w.spawnParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 0.5 + k * 0.6, m.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
               }
            }
      }

      brillo(t, "block.beacon.power_select", 1.3F);
   }
}

