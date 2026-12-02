package fabisafio.angeles;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.util.Formatting;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.server.MinecraftServer;

public final class ModoFantasma {
   public static final String EQUIPO = "fabisafio_fantasmas";
   public static final String ETIQUETA = "fantasma";

   private ModoFantasma() {
   }

   public static boolean hibrido() {
      return !"espectador".equals(Config.modoFantasma);
   }

   public static void init() {
      UseBlockCallback.EVENT
         .register((UseBlockCallback)(jugador, mundo, mano, impacto) -> bloquea(jugador, mundo) ? ActionResult.FAIL : ActionResult.PASS);
      AttackBlockCallback.EVENT
         .register((AttackBlockCallback)(jugador, mundo, mano, pos, cara) -> bloquea(jugador, mundo) ? ActionResult.FAIL : ActionResult.PASS);
      UseEntityCallback.EVENT
         .register((UseEntityCallback)(jugador, mundo, mano, entidad, impacto) -> bloquea(jugador, mundo) ? ActionResult.FAIL : ActionResult.PASS);
      AttackEntityCallback.EVENT
         .register((AttackEntityCallback)(jugador, mundo, mano, entidad, impacto) -> bloquea(jugador, mundo) ? ActionResult.FAIL : ActionResult.PASS);
      UseItemCallback.EVENT
         .register(
            (UseItemCallback)(jugador, mundo, mano) -> !Config.fantasmaUsaObjetos && bloquea(jugador, mundo)
               ? TypedActionResult.fail(jugador.getStackInHand(mano))
               : TypedActionResult.pass(jugador.getStackInHand(mano))
         );
   }

   private static boolean bloquea(PlayerEntity jugador, World mundo) {
      return !mundo.isClient && hibrido() && esFantasma(jugador);
   }

   public static boolean esFantasma(Entity e) {
      return e instanceof ServerPlayerEntity && e.getCommandTags().contains("fantasma");
   }

   public static boolean esFantasmaEquipo(Entity e) {
      if (!(e instanceof PlayerEntity)) {
         return false;
      }

      Team t = e.getScoreboardTeam();
      return t != null && "fabisafio_fantasmas".equals(t.getName());
   }

   public static List<ServerPlayerEntity> sinFantasmas(List<ServerPlayerEntity> todos) {
      boolean alguno = false;

      for (ServerPlayerEntity q : todos) {
         if (esFantasma(q)) {
            alguno = true;
            break;
         }
      }

      if (!alguno) {
         return todos;
      }

      List<ServerPlayerEntity> vivos = new ArrayList<>(todos.size());

      for (ServerPlayerEntity q : todos) {
         if (!esFantasma(q)) {
            vivos.add(q);
         }
      }

      return vivos;
   }

   public static void aplicar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      p.addCommandTag("fantasma");
      if (!hibrido()) {
         quitarExtras(server, p, d);
         p.changeGameMode(GameMode.SPECTATOR);
      } else {
         p.changeGameMode(GameMode.ADVENTURE);
         PlayerAbilities ab = p.getAbilities();
         ab.allowFlying = true;
         ab.flying = true;
         ab.invulnerable = true;
         p.sendAbilitiesUpdate();
         p.setSilent(true);
         unirEquipo(server, p, d);
         invisible(p);
         if (p.getY() < ((ServerWorld)p.getWorld()).getBottomY()) {
            Mover.alSpawn(server, p);
         }
      }
   }

   public static void quitar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      p.removeCommandTag("fantasma");
      quitarExtras(server, p, d);
      p.changeGameMode(GameMode.SURVIVAL);
      PlayerAbilities ab = p.getAbilities();
      if (ab.allowFlying || ab.flying || ab.invulnerable) {
         ab.allowFlying = false;
         ab.flying = false;
         ab.invulnerable = false;
         p.sendAbilitiesUpdate();
      }
   }

   public static void limpiar(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      Team t = p.getScoreboardTeam();
      boolean enEquipo = t != null && "fabisafio_fantasmas".equals(t.getName());
      if (enEquipo || p.getCommandTags().contains("fantasma")) {
         p.removeCommandTag("fantasma");
         quitarExtras(server, p, d);
      }
   }

   public static void mantener(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      if (hibrido()) {
         PlayerAbilities ab = p.getAbilities();
         if (ab.allowFlying && ab.invulnerable) {
            invisible(p);
            p.extinguish();
            if (!p.isSilent()) {
               p.setSilent(true);
            }

            if (!p.getCommandTags().contains("fantasma")) {
               p.addCommandTag("fantasma");
            }

            Team t = p.getScoreboardTeam();
            if (t == null || !"fabisafio_fantasmas".equals(t.getName())) {
               unirEquipo(server, p, d);
            }

            if (p.getY() < ((ServerWorld)p.getWorld()).getBottomY() - 16) {
               Mover.alSpawn(server, p);
            }
         } else {
            aplicar(server, p, d);
         }
      }
   }

   public static void reaplicarTodos(MinecraftServer server) {
      for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
         Datos.Jugador d = Datos.existente(p.getUuidAsString());
         if (d != null && d.fantasma) {
            aplicar(server, p, d);
         }
      }
   }

   private static void invisible(ServerPlayerEntity p) {
      StatusEffectInstance e = p.getStatusEffect(StatusEffects.INVISIBILITY);
      if (e == null || e.getDuration() < 100) {
         p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 300, 0, false, false, false));
      }
   }

   private static void quitarExtras(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      p.setSilent(false);
      p.removeStatusEffect(StatusEffects.INVISIBILITY);
      salirEquipo(server, p, d);
   }

   private static Team equipo(MinecraftServer server) {
      Scoreboard sb = server.getScoreboard();
      Team t = sb.getTeam("fabisafio_fantasmas");
      if (t == null) {
         t = sb.addTeam("fabisafio_fantasmas");
         t.setCollisionRule(AbstractTeam.CollisionRule.NEVER);
         t.setNameTagVisibilityRule(AbstractTeam.VisibilityRule.NEVER);
         t.setShowFriendlyInvisibles(true);
         t.setColor(Formatting.GRAY);
      }

      return t;
   }

   private static void unirEquipo(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      Team actual = p.getScoreboardTeam();
      if (actual == null || !"fabisafio_fantasmas".equals(actual.getName())) {
         String previo = actual == null ? null : actual.getName();
         if (!Objects.equals(previo, d.equipoPrevio)) {
            d.equipoPrevio = previo;
            Datos.marcar();
         }

         server.getScoreboard().addScoreHolderToTeam(p.getNameForScoreboard(), equipo(server));
      }
   }

   private static void salirEquipo(MinecraftServer server, ServerPlayerEntity p, Datos.Jugador d) {
      Scoreboard sb = server.getScoreboard();
      Team actual = p.getScoreboardTeam();
      if (actual != null && "fabisafio_fantasmas".equals(actual.getName())) {
         String nombre = p.getNameForScoreboard();
         sb.removeScoreHolderFromTeam(nombre, actual);
         Team previo = d.equipoPrevio == null ? null : sb.getTeam(d.equipoPrevio);
         if (previo != null) {
            sb.addScoreHolderToTeam(nombre, previo);
         }
      }

      if (d.equipoPrevio != null) {
         d.equipoPrevio = null;
         Datos.marcar();
      }
   }
}

