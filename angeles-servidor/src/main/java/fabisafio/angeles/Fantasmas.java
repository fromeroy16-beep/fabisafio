package fabisafio.angeles;

import java.util.ArrayList;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.world.GameRules;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;

public final class Fantasmas {
   private Fantasmas() {
   }

   public static void init() {
      ServerLivingEntityEvents.ALLOW_DEATH.register(Fantasmas::alMorir);
      ServerTickEvents.END_SERVER_TICK.register(Fantasmas::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> alUnirse(handler.getPlayer()));
      ServerLifecycleEvents.SERVER_STARTED.register(Datos::cargar);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         Salvado.limpiar();
         Datos.guardar();
      });
      ServerPlayNetworking.registerGlobalReceiver(AccionPayload.ID, (carga, ctx) -> {
         ServerPlayerEntity p = ctx.player();
         MinecraftServer server = p.getServer();
         if (server != null) {
            int accion = carga.accion();
            server.execute(() -> accion(server, p, accion));
         }
      });
   }

   private static void accion(MinecraftServer server, ServerPlayerEntity p, int accion) {
      Datos.Jugador d = Datos.de(p);
      if (Config.activo && accion != 4) {
         switch (accion) {
            case 0:
               Maquina.girar(p);
               break;
            case 1:
               if (d.fantasma) {
                  Habilidades.bendecir(server, p, Habilidades.apuntado(p));
               }
               break;
            case 2:
               if (d.fantasma) {
                  Tipos.Angel a = Tipos.porId(d.angel);
                  if (a == null) {
                     Red.aviso(p, d.puedeGirar ? "Primero gira la máquina (V)." : "No tienes ángel.", Formatting.RED);
                  } else if (a.guardian) {
                     Habilidades.ancla(server, p, Habilidades.apuntado(p));
                  } else {
                     Habilidades.habilidad(server, p, Habilidades.apuntado(p));
                  }
               }
               break;
            case 3:
               Habilidades.mantenerSoltar(p);
               break;
            default:
               Red.estado(p);
         }
      } else {
         Red.estado(p);
      }
   }

   private static boolean alMorir(LivingEntity e, DamageSource fuente, float cantidad) {
      if (e instanceof ServerPlayerEntity p) {
         MinecraftServer server = p.getServer();
         if (server == null) {
            return true;
         }

         Datos.Jugador previo = Datos.existente(p.getUuidAsString());
         if (previo != null && previo.fantasma) {
            p.setHealth(p.getMaxHealth());
            return false;
         }

         if (!Config.activo) {
            return true;
         }

         if (fuente.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || !p.getStackInHand(Hand.MAIN_HAND).isOf(Items.TOTEM_OF_UNDYING)
               && !p.getStackInHand(Hand.OFF_HAND).isOf(Items.TOTEM_OF_UNDYING)) {
            Datos.Jugador d = Datos.de(p);

            try {
               Salvado.Ancla ancla = Salvado.buscarAncla(server, p, fuente);
               if (ancla != null) {
                  Salvado.salvar(server, p, ancla, fuente);
                  return false;
               } else {
                  convertir(server, p, d, fuente.getDeathMessage(p));
                  return false;
               }
            } catch (Throwable t) {
               FabisafioAngeles.LOG.error("Falló el sistema de ángeles al morir {}: la muerte sigue su curso normal", p.getName().getString(), t);
               return true;
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static void forzarMorir(MinecraftServer server, ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      if (!d.fantasma) {
         convertir(server, p, d, Text.literal(p.getName().getString() + " ha muerto (prueba)"));
      }
   }

   static void convertir(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d, Text mensajeMuerte) {
      long ahora = System.currentTimeMillis();
      ServerWorld mundo = (ServerWorld)p.getWorld();
      if (Config.avisoMuerte && mensajeMuerte != null) {
         server.getPlayerManager().broadcast(mensajeMuerte.copy().formatted(Formatting.RED), false);
      }

      if (Config.soltarInventario && !mundo.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) {
         p.getInventory().dropAll();
      }

      int n = Math.floorMod(d.muertesCiclo, Config.ciclo());
      int seg = Config.esperaSeg(n);
      d.muertesCiclo = (n + 1) % Config.ciclo();
      long espera = seg * 1000L;
      d.fantasma = true;
      d.puedeGirar = true;
      d.angel = null;
      d.anclaA = null;
      d.anclaNombre = "";
      d.anclaUsada = false;
      d.cdBendMs = 0L;
      d.cdHabMs = 0L;
      d.inicioMs = ahora;
      d.esperaMs = espera;
      d.vueltaMs = ahora + espera;
      Datos.registro(p.getName().getString() + " muere y queda de fantasma " + Tiempo.duracion(seg) + " (muerte " + (n + 1) + " de " + Config.ciclo() + ")");
      soltarAnclasSobre(server, p);
      p.stopRiding();
      p.clearStatusEffects();
      p.extinguish();
      p.fallDistance = 0.0F;
      p.setAir(p.getMaxAir());
      p.setHealth(p.getMaxHealth());
      ModoFantasma.aplicar(server, p, d);
      Correa.empezar(server, p);
      Datos.marcar();
      Red.comando(server, p, Config.alMorir);
      Red.decir(p, "☠ Eres un fantasma. Vuelves a vivir en " + Tiempo.duracion(seg) + ".", Formatting.GRAY);
      Red.decir(p, "Pulsa V para girar la máquina de ángel. Clic izquierdo: Bendición · clic derecho: tu ángel.", Formatting.GRAY);
      if (Config.correa) {
         String con = Correa.nombreSeguido(server, p);
         Red.decir(p, (con.isEmpty() ? "No hay nadie cerca: esperas aquí, en un espacio de " + Config.zonaFantasma + " bloques." : "Acompañas a " + con + ".")
            + " Rueda del ratón (o 1-9): cambiar de jugador.", Formatting.GRAY);
      }
      Red.estado(p);
      if (Config.muerteGlobal) {
         Red.muerteGlobal(server, p, seg);
      }

      if (!Red.puede(p, MaquinaPayload.ID)) {
         Maquina.girar(p);
      }
   }

   private static void soltarAnclasSobre(MinecraftServer server, ServerPlayerEntity muerto) {
      String uid = muerto.getUuidAsString();

      for (Entry<String, Datos.Jugador> en : Datos.todos().entrySet()) {
         Datos.Jugador g = en.getValue();
         if (g.fantasma && uid.equals(g.anclaA)) {
            g.anclaA = null;
            g.anclaNombre = "";
            ServerPlayerEntity gp = Red.jugador(server, en.getKey());
            if (gp != null) {
               Red.decir(gp, "Tu ancla se soltó: " + muerto.getName().getString() + " murió. Puedes anclarte a otro.", Formatting.YELLOW);
               Red.estado(gp);
            }
         }
      }
   }

   public static void volver(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d, String motivo) {
      if (d.fantasma) {
         d.fantasma = false;
         d.puedeGirar = false;
         d.angel = null;
         d.anclaA = null;
         d.anclaNombre = "";
         d.anclaUsada = false;
         d.vueltaMs = 0L;
         Datos.registro(p.getName().getString() + " vuelve a vivir: " + motivo);
         Datos.marcar();
         ModoFantasma.quitar(server, p, d);
         Correa.olvidar(p);
         // se vuelve a la vida en el spawn (o en su cama con volverEnCama), nunca donde quedó el fantasma
         if (Config.volverEnCama) {
            Mover.aCama(server, p);
         } else {
            Mover.alSpawn(server, p);
         }

         p.clearStatusEffects();
         p.fallDistance = 0.0F;
         p.setHealth(p.getMaxHealth());
         p.getHungerManager().setFoodLevel(20);
         p.getHungerManager().setSaturationLevel(5.0F);
         if (Config.proteccionVolverSeg > 0) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, Config.proteccionVolverSeg * 20, 4, false, false, true));
         }

         p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300, 0, false, false, true));
         ServerWorld mundo = (ServerWorld)p.getWorld();
         mundo.spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.9, 0.5, 0.08);
         SoundEvent s = ModSonidos.vanilla("entity.player.levelup");
         if (s != null) {
            mundo.playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundCategory.PLAYERS, 1.0F, 0.8F);
         }

         server.getPlayerManager()
            .broadcast(
               Text.literal("✦ " + p.getName().getString() + " ha vuelto a la vida (" + motivo + ").").formatted(Formatting.GREEN), false
            );
         Red.comando(server, p, Config.alVolver);
         Red.estado(p);
      }
   }

   public static void revivirMasAntiguo(MinecraftServer server, String excluirId) {
      String mejor = null;
      long inicio = Long.MAX_VALUE;

      for (Entry<String, Datos.Jugador> en : Datos.todos().entrySet()) {
         Datos.Jugador d = en.getValue();
         if (d.fantasma && !en.getKey().equals(excluirId) && d.inicioMs < inicio) {
            inicio = d.inicioMs;
            mejor = en.getKey();
         }
      }

      if (mejor != null) {
         Datos.Jugador d = Datos.de(mejor);
         ServerPlayerEntity q = Red.jugador(server, mejor);
         if (q != null) {
            volver(server, q, d, "la Valquiria lo trajo de vuelta");
         } else {
            d.vueltaMs = System.currentTimeMillis();
            Datos.marcar();
         }
      }
   }

   private static void tick(MinecraftServer server) {
      Salvado.tick();
      int n = server.getTicks();
      Correa.tick(server);
      if (n % 5 == 0) {
         Salvado.muestrear(server);
         Objetivo.tick(server);
      }

      if (n % 20 == 0) {
         long ahora = System.currentTimeMillis();

         for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            Datos.Jugador d = Datos.existente(p.getUuidAsString());
            if (d != null && d.fantasma) {
               if (ahora >= d.vueltaMs) {
                  volver(server, p, d, "se acabó la espera");
               } else {
                  ModoFantasma.mantener(server, p, d);
                  if (Config.girarAutoSeg > 0 && d.puedeGirar && ahora - d.inicioMs >= Config.girarAutoSeg * 1000L) {
                     Maquina.girar(p);
                  }

                  if (n % 100 == 0) {
                     Red.estado(p);
                  }
               }
            }
         }

         if (n % 100 == 0) {
            Datos.guardarSiHaceFalta();
         }
      }
   }

   private static void alUnirse(ServerPlayerEntity p) {
      Datos.Jugador d = Datos.de(p);
      MinecraftServer server = p.getServer();
      if (server != null) {
         if (d.fantasma) {
            ModoFantasma.aplicar(server, p, d);
         } else {
            ModoFantasma.limpiar(server, p, d);
         }
      }

      Red.estado(p);
   }
}

