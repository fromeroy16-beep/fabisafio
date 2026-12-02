package fabisafio.angeles;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.util.Formatting;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.entity.SpawnReason;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;

public final class Salvado {
   private static final Map<UUID, ArrayDeque<Salvado.Muestra>> MUESTRAS = new HashMap<>();
   private static final List<Salvado.GolemTemp> GOLEMS = new ArrayList<>();

   private Salvado() {
   }

   public static Salvado.Ancla buscarAncla(MinecraftServer server, ServerPlayerEntity p, DamageSource fuente) {
      String uid = p.getUuidAsString();
      boolean absoluto = fuente.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
      Salvado.Ancla mejor = null;

      for (Entry<String, Datos.Jugador> en : Datos.todos().entrySet()) {
         Datos.Jugador g = en.getValue();
         if (g.fantasma && !g.anclaUsada && g.angel != null && uid.equals(g.anclaA)) {
            Tipos.Angel a = Tipos.porId(g.angel);
            if (a != null
               && a.guardian
               && (!absoluto || a.id.equals("cronos") && hayMuestra(p))
               && (mejor == null || a.rareza.ordinal() > mejor.a.rareza.ordinal() || a.rareza == mejor.a.rareza && g.inicioMs < mejor.g.inicioMs)) {
               mejor = new Salvado.Ancla(en.getKey(), g, a);
            }
         }
      }

      return mejor;
   }

   private static boolean hayMuestra(ServerPlayerEntity p) {
      ArrayDeque<Salvado.Muestra> dq = MUESTRAS.get(p.getUuid());
      return dq != null && dq.size() >= 2;
   }

   public static void probar(MinecraftServer server, ServerPlayerEntity p, Tipos.Angel a) {
      salvar(server, p, new Salvado.Ancla("prueba", new Datos.Jugador(), a), null);
   }

   public static void salvar(MinecraftServer server, ServerPlayerEntity p, Salvado.Ancla an, DamageSource fuente) {
      Tipos.Angel a = an.a;
      Datos.Jugador g = an.g;
      ServerWorld mundo = (ServerWorld)p.getWorld();
      String quien = g.nombre != null && !g.nombre.isEmpty() ? g.nombre : "un fantasma";
      int prot = (int)Math.round((2.0 + a.inm) * 20.0);
      if (a.id.equals("cronos")) {
         rebobinar(server, p);
      }

      p.setHealth(Math.min(a.vidaHp, p.getMaxHealth()));
      p.extinguish();
      p.fallDistance = 0.0F;
      p.setAir(p.getMaxAir());
      HungerManager h = p.getHungerManager();
      if (h.getFoodLevel() < 8) {
         h.setFoodLevel(8);
      }

      p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, prot, 4, false, false, true));
      extra(server, p, an);
      g.anclaUsada = true;
      g.anclaA = null;
      g.anclaNombre = "";
      Datos.marcar();
      efectos(mundo, p, a, prot);
      Red.decir(p, "✦ " + a.nombreCompleto() + " (" + quien + ") te ha salvado.", Formatting.GOLD);
      String detalle = "";
      if (fuente != null) {
         Entity at = fuente.getAttacker();
         detalle = " de " + (at != null ? at.getName().getString() : "daño sin atacante");
      }

      Datos.registro(quien + " (" + a.nombreCompleto() + ") salva a " + p.getName().getString() + detalle);
      ServerPlayerEntity gp = Red.jugador(server, an.idGuardian);
      if (gp != null) {
         Red.decir(gp, "⚓ Tu ancla salvó a " + p.getName().getString() + ". Ya la has gastado en esta vida de fantasma.", Formatting.GOLD);
         ascenso(server, gp, p, an, fuente);
         Red.estado(gp);
      } else {
         ascenso(server, null, p, an, fuente);
      }
   }

   private static void extra(MinecraftServer server, ServerPlayerEntity p, Salvado.Ancla an) {
      Tipos.Angel a = an.a;
      ServerWorld mundo = (ServerWorld)p.getWorld();
      switch (a.id) {
         case "caido":
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 300, 1));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
            break;
         case "hogar":
            Mover.aCama(server, p);
            break;
         case "estelar":
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 0));
            break;
         case "totem":
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));
            break;
         case "centinela":
            invocarGolem(p);
            break;
         case "arcangel":
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 2));
            server.getPlayerManager()
               .broadcast(
                  Text.literal("✦ ¡Un Arcángel ha descendido a salvar a " + p.getName().getString() + "!").formatted(Formatting.GOLD),
                  false
               );
            break;
         case "serafin":
            for (ServerPlayerEntity q : mundo.getPlayers()) {
               if (!q.isSpectator() && !ModoFantasma.esFantasma(q) && !(q.squaredDistanceTo(p) > 1024.0)) {
                  q.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1));
                  q.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 0));
               }
            }
            break;
         case "valquiria":
            Fantasmas.revivirMasAntiguo(server, an.idGuardian);
      }
   }

   private static void efectos(ServerWorld mundo, ServerPlayerEntity p, Tipos.Angel a, int prot) {
      double x = p.getX();
      double y = p.getY() + 1.0;
      double z = p.getZ();
      boolean leg = a.legendario();
      mundo.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, leg ? 90 : 50, 0.5, 0.9, 0.5, 0.5);
      mundo.spawnParticles(ParticleTypes.END_ROD, x, y, z, leg ? 60 : 30, 0.6, 1.0, 0.6, 0.1);
      if (leg) {
         mundo.spawnParticles(ParticleTypes.GLOW, x, y + 0.5, z, 40, 1.0, 1.0, 1.0, 0.05);
      }

      SoundEvent s = leg ? ModSonidos.SALVADO_LEYENDA : ModSonidos.SALVADO_EPICO;
      Red.sonido(p, s, 1.0F, 1.0F);
      mundo.playSound(p, x, y, z, s, SoundCategory.PLAYERS, leg ? 2.0F : 1.5F, 1.0F);
      if (Red.puede(p, SalvadoPayload.ID)) {
         Red.info(p, a);
         Red.enviar(p, new SalvadoPayload(a.idx, prot));
      } else {
         mundo.sendEntityStatus(p, (byte)35);
      }
   }

   private static void ascenso(MinecraftServer server, ServerPlayerEntity gp, ServerPlayerEntity salvado, Salvado.Ancla an, DamageSource fuente) {
      if (Config.ascenso && fuente != null && !an.idGuardian.equals("prueba")) {
         Entity at = fuente.getAttacker();
         if (at instanceof Monster && !(at instanceof PlayerEntity)) {
            Datos.Jugador g = an.g;
            long ahora = System.currentTimeMillis();
            String uid = salvado.getUuidAsString();
            Long ultimo = g.ascensos.get(uid);
            if (ultimo == null || ahora - ultimo >= 86400000L) {
               long nueva = Math.max(ahora, g.inicioMs + g.esperaMs / 2L);
               if (nueva < g.vueltaMs) {
                  g.vueltaMs = nueva;
                  g.ascensos.put(uid, ahora);
                  Datos.marcar();
                  Datos.registro("Ascenso para " + g.nombre + " por salvar a " + salvado.getName().getString());
                  if (gp != null) {
                     Red.decir(
                        gp,
                        "⬆ ¡Ascenso! Vuelves en " + Red.reloj(nueva - ahora) + " por haber salvado a " + salvado.getName().getString() + ".",
                        Formatting.GREEN
                     );
                  }
               }
            }
         }
      }
   }

   public static void muestrear(MinecraftServer server) {
      Set<UUID> necesarios = new HashSet<>();

      for (Datos.Jugador g : Datos.todos().values()) {
         if (g.fantasma && !g.anclaUsada && g.anclaA != null && "cronos".equals(g.angel)) {
            try {
               necesarios.add(UUID.fromString(g.anclaA));
            } catch (IllegalArgumentException var6) {
            }
         }
      }

      MUESTRAS.keySet().retainAll(necesarios);

      for (UUID u : necesarios) {
         ServerPlayerEntity q = server.getPlayerManager().getPlayer(u);
         if (q != null && q.isAlive()) {
            ArrayDeque<Salvado.Muestra> dq = MUESTRAS.computeIfAbsent(u, k -> new ArrayDeque<>());
            dq.addLast(new Salvado.Muestra(Mover.dimension(q), q.getX(), q.getY(), q.getZ(), q.getYaw(), q.getPitch()));

            while (dq.size() > 25) {
               dq.removeFirst();
            }
         }
      }
   }

   private static void rebobinar(MinecraftServer server, ServerPlayerEntity p) {
      ArrayDeque<Salvado.Muestra> dq = MUESTRAS.get(p.getUuid());
      if (dq != null && dq.size() >= 2) {
         Salvado.Muestra m = dq.peekFirst();
         dq.clear();
         Mover.a(server, p, m.dim, m.x, m.y, m.z, m.yaw, m.pitch);
      }
   }

   private static void invocarGolem(ServerPlayerEntity p) {
      ServerWorld w = (ServerWorld)p.getWorld();
      IronGolemEntity gol = (IronGolemEntity)EntityType.IRON_GOLEM.spawn(w, p.getBlockPos().add(2, 0, 0), SpawnReason.TRIGGERED);
      if (gol != null) {
         gol.setPlayerCreated(true);
         gol.setPersistent();
         GOLEMS.add(new Salvado.GolemTemp(gol, 600));
      }
   }

   public static void tick() {
      if (!GOLEMS.isEmpty()) {
         GOLEMS.removeIf(gt -> {
            if (!gt.e.isAlive()) {
               return true;
            }

            if (--gt.ticks > 0) {
               return false;
            }

            gt.e.discard();
            return true;
         });
      }
   }

   public static void limpiar() {
      for (Salvado.GolemTemp gt : GOLEMS) {
         if (gt.e.isAlive()) {
            gt.e.discard();
         }
      }

      GOLEMS.clear();
      MUESTRAS.clear();
   }

   public static final class Ancla {
      public final String idGuardian;
      public final Datos.Jugador g;
      public final Tipos.Angel a;

      Ancla(String idGuardian, Datos.Jugador g, Tipos.Angel a) {
         this.idGuardian = idGuardian;
         this.g = g;
         this.a = a;
      }
   }

   private static final class GolemTemp {
      final IronGolemEntity e;
      int ticks;

      GolemTemp(IronGolemEntity e, int ticks) {
         this.e = e;
         this.ticks = ticks;
      }
   }

   private static final class Muestra {
      final Identifier dim;
      final double x;
      final double y;
      final double z;
      final float yaw;
      final float pitch;

      Muestra(Identifier dim, double x, double y, double z, float yaw, float pitch) {
         this.dim = dim;
         this.x = x;
         this.y = y;
         this.z = z;
         this.yaw = yaw;
         this.pitch = pitch;
      }
   }
}

