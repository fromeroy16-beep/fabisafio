package fabisafio.mercado;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/**
 * Lo que recuerda el mercado de cada jugador: su nivel de alcohol (sube con cada trago, baja solo con el tiempo),
 * si tiene una lata haciendo efecto y los bajones que vienen después. Todo vive en memoria: al reiniciar el servidor empieza de cero.
 */
public final class Alcohol {
	private static final Map<UUID, Double> NIVEL = new HashMap<>();
	private static final Map<UUID, Long> ENERGIA = new HashMap<>();
	private static final List<Tarea> TAREAS = new ArrayList<>();

	private record Tarea(UUID quien, long cuando, List<Catalogo.Efecto> efectos) {
	}

	private Alcohol() {
	}

	private static long ahora(ServerPlayerEntity p) {
		MinecraftServer s = p.getServer();
		return s == null ? 0L : s.getTicks();
	}

	public static boolean energiaActiva(ServerPlayerEntity p) {
		Long hasta = ENERGIA.get(p.getUuid());
		return hasta != null && hasta > ahora(p);
	}

	private static void dar(ServerPlayerEntity p, List<Catalogo.Efecto> lista) {
		for (Catalogo.Efecto e : lista) {
			p.addStatusEffect(new StatusEffectInstance(e.efecto(), e.segundos() * 20, e.amp(), false, false, true));
		}
	}

	public static void aplicar(ServerPlayerEntity p, Catalogo.Def d) {
		UUID id = p.getUuid();
		long t = ahora(p);
		if (d.tipo() == Catalogo.Tipo.REMEDIO) {
			for (StatusEffectInstance i : new ArrayList<>(p.getStatusEffects())) {
				if (i.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL) {
					p.removeStatusEffect(i.getEffectType());
				}
			}
			NIVEL.computeIfPresent(id, (k, v) -> Math.max(0.0, v - 3.0));
			TAREAS.removeIf(x -> x.quien().equals(id));
			return;
		}
		if ((d.tipo() == Catalogo.Tipo.HIERBA || d.tipo() == Catalogo.Tipo.ARMADO) && Config.malViaje > 0 && p.getRandom().nextInt(100) < Config.malViaje) {
			malViaje(p);
			return;
		}
		dar(p, d.efectos());
		if (!d.bajon().isEmpty()) {
			TAREAS.add(new Tarea(id, t + d.segundosEfecto() * 20L, d.bajon()));
		}
		if (d.tipo() == Catalogo.Tipo.LATA) {
			ENERGIA.put(id, t + (d.segundosEfecto() + d.segundosBajon()) * 20L);
		}
		if (d.alcohol() > 0) {
			double n = NIVEL.merge(id, (double) d.alcohol(), Double::sum);
			if (n > Config.limiteAlcohol) {
				pasarse(p);
			}
		}
	}

	/** Un mal viaje reemplaza el efecto bueno: oscuridad, mareo y lentitud, o ceguera y debilidad, con latidos de fondo. */
	private static void malViaje(ServerPlayerEntity p) {
		List<Catalogo.Efecto> lista;
		switch (p.getRandom().nextInt(3)) {
			case 0 -> lista = List.of(new Catalogo.Efecto(StatusEffects.DARKNESS, 30, 0), new Catalogo.Efecto(StatusEffects.NAUSEA, 25, 0), new Catalogo.Efecto(StatusEffects.SLOWNESS, 25, 0));
			case 1 -> lista = List.of(new Catalogo.Efecto(StatusEffects.BLINDNESS, 8, 0), new Catalogo.Efecto(StatusEffects.WEAKNESS, 40, 1), new Catalogo.Efecto(StatusEffects.MINING_FATIGUE, 40, 0), new Catalogo.Efecto(StatusEffects.NAUSEA, 15, 0));
			default -> lista = List.of(new Catalogo.Efecto(StatusEffects.NAUSEA, 35, 0), new Catalogo.Efecto(StatusEffects.HUNGER, 30, 1), new Catalogo.Efecto(StatusEffects.SLOWNESS, 20, 1), new Catalogo.Efecto(StatusEffects.DARKNESS, 15, 0));
		}
		dar(p, lista);
		p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 1.2F, 0.7F);
		p.sendMessage(Text.literal("Mal viaje"), true);
	}

	private static void pasarse(ServerPlayerEntity p) {
		if (!p.hasStatusEffect(StatusEffects.NAUSEA)) {
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0, false, false, true));
		}
		if (!p.hasStatusEffect(StatusEffects.SLOWNESS)) {
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 300, 0, false, false, true));
		}
	}

	public static void olvidar(ServerPlayerEntity p) {
		UUID id = p.getUuid();
		NIVEL.remove(id);
		ENERGIA.remove(id);
		TAREAS.removeIf(x -> x.quien().equals(id));
	}

	public static void alSalir(ServerPlayerEntity p) {
		UUID id = p.getUuid();
		ENERGIA.remove(id);
		TAREAS.removeIf(x -> x.quien().equals(id));
	}

	public static void tick(MinecraftServer server) {
		long t = server.getTicks();
		if (!TAREAS.isEmpty()) {
			Iterator<Tarea> it = TAREAS.iterator();
			while (it.hasNext()) {
				Tarea x = it.next();
				if (t >= x.cuando()) {
					it.remove();
					ServerPlayerEntity p = server.getPlayerManager().getPlayer(x.quien());
					if (p != null && p.isAlive()) {
						dar(p, x.efectos());
					}
				}
			}
		}
		if (t % 20 != 0) {
			return;
		}
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			Double n = NIVEL.get(p.getUuid());
			if (n != null) {
				double nuevo = n - 1.0 / 60.0;
				if (nuevo <= 0.0) {
					NIVEL.remove(p.getUuid());
				} else {
					NIVEL.put(p.getUuid(), nuevo);
					if (nuevo > Config.limiteAlcohol) {
						pasarse(p);
					}
				}
			}
			if (Config.bebidas) {
				limitarLatas(p);
			}
		}
	}

	/** De cada tipo de lata solo se puede llevar una (una de cada sabor sí); lo que sobre cae al suelo y no se puede recoger enseguida. */
	private static void limitarLatas(ServerPlayerEntity p) {
		PlayerInventory inv = p.getInventory();
		java.util.Set<String> vistas = new java.util.HashSet<>();
		boolean soltado = false;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s.isEmpty() || !(s.getItem() instanceof BebidaItem b) || b.def().tipo() != Catalogo.Tipo.LATA) {
				continue;
			}
			boolean primera = vistas.add(b.def().id());
			int n = s.getCount();
			if (primera && n == 1) {
				continue;
			}
			if (primera) {
				soltar(p, s.split(n - 1));
			} else {
				inv.setStack(i, ItemStack.EMPTY);
				soltar(p, s);
			}
			soltado = true;
		}
		if (soltado) {
			p.sendMessage(Text.literal("Solo una de cada lata"), true);
		}
	}

	private static void soltar(ServerPlayerEntity p, ItemStack s) {
		ItemEntity e = p.dropItem(s, false, false);
		if (e != null) {
			e.setPickupDelay(100);
		}
	}
}
