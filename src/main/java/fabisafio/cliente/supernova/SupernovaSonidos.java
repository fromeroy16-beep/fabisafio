package fabisafio.cliente.supernova;

import com.mojang.logging.LogUtils;
import fabisafio.supernova.SupernovaState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.random.Random;
import net.minecraft.client.sound.SoundInstance;
import org.slf4j.Logger;

public class SupernovaSonidos {
   private static final SoundEvent IDLE_SND = SoundEvent.of(Identifier.of("fabisafio", "supernova.idle_hum"));
   private static final SoundEvent COLAPSO_SND = SoundEvent.of(Identifier.of("fabisafio", "supernova.colapso"));
   private static final SoundEvent WAVE_SND = SoundEvent.of(Identifier.of("fabisafio", "supernova.wave"));
   private static final SoundEvent MUSIC_SND = SoundEvent.of(Identifier.of("fabisafio", "supernova.music"));
   private static final Set<Integer> COLAPSO = new HashSet<>();
   private static final float COLAPSO_TICKS = 200.0F;
   private static final Set<Integer> BLAST = new HashSet<>();
   private static final Set<Integer> WAVE = new HashSet<>();
   private static final Map<Integer, SupernovaSonidos.Hum> HUMS = new HashMap<>();
   private static final Logger LOG = LogUtils.getLogger();
   private static final Map<Integer, SupernovaSonidos.Musica> MUSICAS = new HashMap<>();

   private static float near(SupernovaState s, double d) {
      return 1.0F - SupernovaState.smooth((float)((d - s.maxRadius * 6.0) / (s.maxRadius * 6.0)));
   }

   private static void play(SoundEvent ev, float vol, float pitch) {
      if (!(vol <= 0.01F)) {
         MinecraftClient.getInstance()
            .getSoundManager()
            .play(
               new PositionedSoundInstance(
                  ev.getId(),
                  SoundCategory.MASTER,
                  Math.min(1.0F, vol),
                  pitch,
                  Random.create(),
                  false,
                  0,
                  SoundInstance.AttenuationType.NONE,
                  0.0,
                  0.0,
                  0.0,
                  true
               )
            );
      }
   }

   public static void alTick() {
      {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            float now = (float)mc.world.getTime();
            Vec3d eye = mc.player.getEyePos();
            Set<Integer> seen = new HashSet<>();

            for (SupernovaState s : SupernovaGhosts.active(now)) {
               int id = s.id;
               seen.add(id);
               double d = eye.distanceTo(s.center());
               float near = near(s, d);
               if (!s.isBlasting(now) && d < 400.0) {
                  particulas(mc, s, now);
               }

               if (s.charge(now) <= 0.0F && near > 0.01F) {
                  SupernovaSonidos.Hum h = HUMS.get(id);
                  if (h == null || h.isDone() || now - h.startedAt > 40.0F && !mc.getSoundManager().isPlaying(h)) {
                     h = new SupernovaSonidos.Hum(id, now);
                     HUMS.put(id, h);
                     mc.getSoundManager().play(h);
                  }
               }

               if (s.isDetonating() && !s.isBlasting(now)) {
                  float cc = s.countTicks(now) - (SupernovaState.countdown() - 200.0F);
                  if (cc >= 0.0F && COLAPSO.add(id) && cc < 30.0F) {
                     play(COLAPSO_SND, 0.45F + 0.55F * near, 1.0F);
                  }
               }

               if (s.isBlasting(now)) {
                  float bt = s.blastTicks(now);
                  if (BLAST.add(id) && bt < 40.0F) {
                     boolean yaSuena = false;

                     for (SupernovaSonidos.Musica otra : MUSICAS.values()) {
                        if (!otra.isDone() && otra.apagando < 0.0F && mc.getSoundManager().isPlaying(otra)) {
                           yaSuena = true;
                           break;
                        }
                     }

                     if (!yaSuena) {
                                                SupernovaSonidos.Musica m = new SupernovaSonidos.Musica(id, Math.max(near, 0.7F));
                        MUSICAS.put(id, m);
                        mc.getSoundManager().play(m);
                     }
                  }

                  if (!WAVE.contains(id)) {
                     float r = s.shockRadius(now);
                     float soon = s.shockRadius(now + 60.0F);
                     if (d <= r) {
                        WAVE.add(id);
                     } else if (d <= soon) {
                        WAVE.add(id);
                        play(WAVE_SND, 1.0F, 1.0F);
                     }
                  }
               }
            }

            COLAPSO.retainAll(seen);
            BLAST.retainAll(seen);
            WAVE.retainAll(seen);
            HUMS.keySet().retainAll(seen);
            MUSICAS.values().removeIf(MovingSoundInstance::isDone);
         } else {
            limpiar();
         }
      }
   }

   private static void particulas(MinecraftClient mc, SupernovaState s, float now) {
      Random r = mc.world.random;
      Vec3d c = s.center();
      float R = s.starRadius(now) * s.breath(now);
      float act = s.activation(now);
      int cuantas = act > 0.0F ? 3 + Math.round(6.0F * act) : 3;

      for (int i = 0; i < cuantas; i++) {
         double u = r.nextDouble() * 2.0 - 1.0;
         double a = r.nextDouble() * Math.PI * 2.0;
         double h = Math.sqrt(1.0 - u * u);
         Vec3d dir = new Vec3d(h * Math.cos(a), u, h * Math.sin(a));
         double dist = R * (1.3 + r.nextDouble() * 0.9);
         Vec3d p = c.add(dir.multiply(dist));
         Vec3d giro = new Vec3d(-dir.z, 0.0, dir.x);
         if (giro.lengthSquared() < 1.0E-4) {
            giro = new Vec3d(1.0, 0.0, 0.0);
         }

         giro = giro.normalize();
         boolean blanca = act > 0.0F && r.nextFloat() < 0.35F + 0.65F * act;
         double vel = blanca ? 0.25 + 0.35 * act : 0.12;
         Vec3d v = giro.multiply(vel).add(dir.multiply(blanca ? -0.18 - 0.3 * act : 0.05));
         mc.world
            .addImportantParticle(
               blanca ? ParticleTypes.END_ROD : ParticleTypes.FLAME,
               true,
               p.x,
               p.y,
               p.z,
               v.x,
               v.y,
               v.z
            );
      }
   }

   public static void limpiar() {
      for (SupernovaSonidos.Musica m : MUSICAS.values()) {
         MinecraftClient.getInstance().getSoundManager().stop(m);
      }

      MUSICAS.clear();
      COLAPSO.clear();
      BLAST.clear();
      WAVE.clear();
      HUMS.clear();
   }

   private static class Hum extends MovingSoundInstance {
      private final int id;
      final float startedAt;

      Hum(int id, float startedAt) {
         super(IDLE_SND, SoundCategory.MASTER, Random.create());
         this.id = id;
         this.startedAt = startedAt;
         this.repeat = true;
         this.repeatDelay = 0;
         this.attenuationType = SoundInstance.AttenuationType.NONE;
         this.relative = true;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
         this.volume = 0.01F;
         this.pitch = 1.0F;
      }

      public boolean shouldAlwaysPlay() {
         return true;
      }

      public void tick() {
         MinecraftClient mc = MinecraftClient.getInstance();
         SupernovaState s = SupernovaGhosts.get(this.id);
         if (s != null
            && mc.world != null
            && mc.player != null
            && !(s.charge((float)mc.world.getTime()) > 0.0F)
            && s.dim.equals(mc.world.getRegistryKey().getValue().toString())) {
            double d = mc.player.getEyePos().distanceTo(s.center());
            float close = (float)Math.max(0.0, 1.0 - d / (s.maxRadius * 3.0));
            float target = 0.12F * SupernovaSonidos.near(s, d) + 0.6F * close * close;
            float fadeIn = SupernovaState.smooth(s.age((float)mc.world.getTime()) / 60.0F);
            this.volume = Math.max(0.001F, target * fadeIn);
         } else {
            this.setDone();
         }
      }
   }

   private static class Musica extends MovingSoundInstance {
      private static final float DESVANECE = 60.0F;
      private final int id;
      private float base;
      private float apagando = -1.0F;

      public boolean shouldAlwaysPlay() {
         return false;
      }

      Musica(int id, float volumen) {
         super(MUSIC_SND, SoundCategory.MASTER, Random.create());
         this.id = id;
         this.base = Math.min(1.0F, volumen);
         this.repeat = false;
         this.repeatDelay = 0;
         this.attenuationType = SoundInstance.AttenuationType.NONE;
         this.relative = true;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
         this.volume = this.base;
         this.pitch = 1.0F;
      }

      public void tick() {
         MinecraftClient mc = MinecraftClient.getInstance();
         SupernovaState s = SupernovaGhosts.get(this.id);
         boolean sigue = s != null
            && mc.world != null
            && s.dim.equals(mc.world.getRegistryKey().getValue().toString())
            && !s.expired((float)mc.world.getTime());
         if (sigue) {
            float f = s.fade((float)mc.world.getTime());
            if (f <= 0.01F) {
               sigue = false;
            } else if (this.apagando < 0.0F) {
               this.volume = Math.max(0.001F, this.base * f);
            }
         }

         if (!sigue && this.apagando < 0.0F) {
            this.apagando = 0.0F;
            this.base = Math.max(0.001F, this.volume);
         }

         if (this.apagando >= 0.0F) {
            this.apagando++;
            float k = 1.0F - this.apagando / 60.0F;
            if (k <= 0.0F) {
               this.volume = 0.0F;
               this.setDone();
               return;
            }

            this.volume = Math.max(0.001F, this.base * k * k);
         }
      }
   }
}

