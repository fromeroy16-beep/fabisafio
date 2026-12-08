package fabisafio.mercado;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** /mercado: solo para quien administra (permiso 2). Todo viene apagado. */
public final class Comandos {
	private Comandos() {
	}

	private static List<String> ids() {
		List<String> l = new ArrayList<>();
		for (Catalogo.Def d : Catalogo.LISTA) {
			l.add(d.id());
		}
		return l;
	}

	private static int decir(ServerCommandSource s, String t) {
		s.sendFeedback(() -> Text.literal(t), false);
		return 1;
	}

	private static String onOff(boolean b) {
		return b ? "encendido" : "apagado";
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((CommandDispatcher<ServerCommandSource> d, net.minecraft.command.CommandRegistryAccess ra, CommandManager.RegistrationEnvironment env) -> {
			d.register(CommandManager.literal("mercado").requires(s -> s.hasPermissionLevel(2))
				.executes(c -> decir(c.getSource(), "Bebidas " + onOff(Config.bebidas) + ", hierba " + onOff(Config.hierba) + ", límite de alcohol " + Config.limiteAlcohol + ", mal viaje " + Config.malViaje + "%"))
				.then(CommandManager.literal("bebidas")
					.then(CommandManager.literal("on").executes(c -> {
						Config.bebidas = true;
						Config.guardar();
						return decir(c.getSource(), "Bebidas encendidas");
					}))
					.then(CommandManager.literal("off").executes(c -> {
						Config.bebidas = false;
						Config.guardar();
						return decir(c.getSource(), "Bebidas apagadas");
					})))
				.then(CommandManager.literal("hierba")
					.then(CommandManager.literal("on").executes(c -> {
						Config.hierba = true;
						Config.guardar();
						return decir(c.getSource(), "Hierba encendida");
					}))
					.then(CommandManager.literal("off").executes(c -> {
						Config.hierba = false;
						Config.guardar();
						return decir(c.getSource(), "Hierba apagada");
					})))
				.then(CommandManager.literal("alcohol")
					.then(CommandManager.argument("limite", IntegerArgumentType.integer(1, 20)).executes(c -> {
						Config.limiteAlcohol = IntegerArgumentType.getInteger(c, "limite");
						Config.guardar();
						return decir(c.getSource(), "Límite de alcohol " + Config.limiteAlcohol);
					})))
				.then(CommandManager.literal("malviaje")
					.then(CommandManager.argument("porcentaje", IntegerArgumentType.integer(0, 100)).executes(c -> {
						Config.malViaje = IntegerArgumentType.getInteger(c, "porcentaje");
						Config.guardar();
						return decir(c.getSource(), "Mal viaje: " + Config.malViaje + "%");
					})))
				.then(CommandManager.literal("precio")
					.then(CommandManager.argument("objeto", StringArgumentType.word())
						.suggests((c, b) -> CommandSource.suggestMatching(ids(), b))
						.then(CommandManager.argument("fabitas", IntegerArgumentType.integer(0, 6400)).executes(c -> {
							String id = StringArgumentType.getString(c, "objeto");
							int p = IntegerArgumentType.getInteger(c, "fabitas");
							if (Catalogo.de(id) == null) {
								c.getSource().sendError(Text.literal("No existe " + id));
								return 0;
							}
							if (p != 0 && !Traficante.precioValido(p)) {
								c.getSource().sendError(Text.literal("De 1 a 9, o múltiplo de 10"));
								return 0;
							}
							Config.PRECIOS.put(id, p);
							Config.guardar();
							return decir(c.getSource(), id + ": " + (p == 0 ? "fuera de venta" : p + " fabitas"));
						}))))
				.then(CommandManager.literal("lista").executes(c -> {
					StringBuilder sb = new StringBuilder();
					for (Catalogo.Def x : Catalogo.LISTA) {
						sb.append('\n').append(x.id()).append(": ").append(Config.precio(x.id(), x.precio()));
					}
					return decir(c.getSource(), "Precios en fabitas" + sb);
				}))
				.then(CommandManager.literal("dar")
					.then(CommandManager.argument("objeto", StringArgumentType.word())
						.suggests((c, b) -> CommandSource.suggestMatching(ids(), b))
						.executes(c -> dar(c.getSource(), StringArgumentType.getString(c, "objeto"), 1))
						.then(CommandManager.argument("cantidad", IntegerArgumentType.integer(1, 64))
							.executes(c -> dar(c.getSource(), StringArgumentType.getString(c, "objeto"), IntegerArgumentType.getInteger(c, "cantidad"))))))
				.then(CommandManager.literal("traficante")
					.executes(c -> traficante(c.getSource()))
					.then(CommandManager.literal("quitar").executes(c -> quitar(c.getSource())))));
		});
	}

	private static int dar(ServerCommandSource s, String id, int n) {
		Item it = Mercado.ITEMS.get(id);
		if (it == null) {
			s.sendError(Text.literal("No existe " + id));
			return 0;
		}
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		ItemStack pila = new ItemStack(it, Math.min(n, it.getMaxCount()));
		p.getInventory().offerOrDrop(pila);
		return decir(s, "Listo");
	}

	private static int traficante(ServerCommandSource s) {
		ServerWorld w = s.getWorld();
		Vec3d pos = s.getPosition();
		Entity e = EntityType.VILLAGER.spawn(w, BlockPos.ofFloored(pos), SpawnReason.COMMAND);
		if (!(e instanceof VillagerEntity v)) {
			s.sendError(Text.literal("No se pudo crear"));
			return 0;
		}
		v.refreshPositionAndAngles(pos.x, pos.y, pos.z, s.getRotation().y, 0.0F);
		v.setAiDisabled(true);
		v.setInvulnerable(true);
		v.setSilent(true);
		v.setPersistent();
		v.setCustomName(Text.literal("Traficante"));
		v.setCustomNameVisible(true);
		v.addCommandTag(Traficante.TAG);
		return decir(s, "Traficante puesto");
	}

	private static int quitar(ServerCommandSource s) {
		ServerWorld w = s.getWorld();
		Box caja = new Box(BlockPos.ofFloored(s.getPosition())).expand(4.0);
		List<VillagerEntity> l = w.getEntitiesByClass(VillagerEntity.class, caja, v -> v.getCommandTags().contains(Traficante.TAG));
		for (VillagerEntity v : l) {
			v.discard();
		}
		return decir(s, l.isEmpty() ? "No hay traficante cerca" : "Traficante quitado");
	}
}
