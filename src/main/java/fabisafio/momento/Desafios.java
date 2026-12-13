package fabisafio.momento;

import fabisafio.cambios.Danos;
import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Momentos Peñis de desafío (serios, pero que casi no matan solos): sumergidos, agua ácida, sol abrasador, lluvia ácida,
 * pies pesados, impuesto, armadura de papel y luna sangrienta. Duran lo que diga el contador (o hasta Detener).
 */
public final class Desafios {
	public static final String SUMERGIDOS = "sumergidos";
	public static final String AGUA_ACIDA = "agua_acida";
	public static final String SOL = "sol_abrasador";
	public static final String LLUVIA_ACIDA = "lluvia_acida";
	public static final String PIES_PESADOS = "pies_pesados";
	public static final String IMPUESTO = "impuesto";
	public static final String ARMADURA_PAPEL = "armadura_papel";
	public static final String LUNA_SANGRIENTA = "luna_sangrienta";
	public static final String NIEBLA = "niebla";

	private static final Identifier MOD_SALTO = Identifier.of("fabisafio", "pies_pesados");
	private static final Identifier MOD_ARMADURA = Identifier.of("fabisafio", "armadura_papel");

	private Desafios() {
	}

	static List<Momentos.Momento> momentos() {
		return List.of(
			new Momentos.Momento(SUMERGIDOS, "Sumergidos",
				"¡Peñis envenenó el aire! Hasta que termine el contador, solo se puede estar a salvo completamente bajo el agua. Quien esté fuera recibirá daño. Salgan a respirar cuando sea necesario... si se atreven.",
				false, true),
			new Momentos.Momento(AGUA_ACIDA, "Agua ácida",
				"¡Peñis convirtió el agua en ácido! Hasta que termine el contador, tocar el agua quema. Usen botes o puentes.",
				false, true),
			new Momentos.Momento(SOL, "Sol abrasador",
				"¡Peñis acercó el sol! Hasta que termine el contador, quien esté bajo el sol sin casco se prenderá fuego, y los cascos se gastarán.",
				false, true),
			new Momentos.Momento(LLUVIA_ACIDA, "Lluvia ácida",
				"¡Peñis hizo llover ácido! Hasta que termine el contador, quien esté sin techo perderá vida y su armadura se desgastará.",
				false, true),
			new Momentos.Momento(PIES_PESADOS, "Pies pesados",
				"¡Peñis les puso plomo en los pies! Hasta que termine el contador, nadie podrá saltar.",
				false, true),
			new Momentos.Momento(IMPUESTO, "Impuesto de Peñis",
				"¡Peñis cobra impuesto! Hasta que termine el contador, cada minuto se pierde un nivel de experiencia. Quien no tenga niveles pagará con un corazón.",
				false, true),
			new Momentos.Momento(ARMADURA_PAPEL, "Armadura de papel",
				"¡Peñis convirtió las armaduras en papel! Hasta que termine el contador, ninguna armadura protege. Solo los escudos sirven.",
				false, true),
			new Momentos.Momento(LUNA_SANGRIENTA, "Luna sangrienta",
				"¡Sale la Luna sangrienta! Hasta que termine el contador, de noche los monstruos harán el doble de daño. De día vuelven a la normalidad.",
				false, true),
			new Momentos.Momento(NIEBLA, "Niebla de Peñis",
				"¡Peñis cubrió el mundo de niebla! Hasta que termine el contador no se verá más allá de unos pasos, y los monstruos saldrán también de día sin quemarse.",
				false, true));
	}

	/** La niebla: los monstruos salen de día y no se queman (NieblaMixin y MobEntityMixin). */
	public static boolean nieblaActiva() {
		return MomentoPenis.activo(NIEBLA);
	}

	/** Sumergirse y el agua ácida se contradicen. */
	static boolean chocan(String a, String b) {
		return SUMERGIDOS.equals(a) && AGUA_ACIDA.equals(b) || AGUA_ACIDA.equals(a) && SUMERGIDOS.equals(b);
	}

	/** Al empezar: lluvia para la lluvia ácida. */
	static void alEmpezar(MinecraftServer server, List<String> momentos, int segundos) {
		if (momentos.contains(LLUVIA_ACIDA)) {
			int ticks = segundos > 0 ? segundos * 20 + 200 : 20 * 60 * 20;
			server.getOverworld().setWeather(0, ticks, true, false);
		}
	}

	/** Al quitar un momento: se devuelve lo que se tocó. */
	static void alQuitar(MinecraftServer server, String id) {
		if (PIES_PESADOS.equals(id)) {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				quitarMod(p, EntityAttributes.GENERIC_JUMP_STRENGTH, MOD_SALTO);
			}
		} else if (ARMADURA_PAPEL.equals(id)) {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				quitarMod(p, EntityAttributes.GENERIC_ARMOR, MOD_ARMADURA);
				quitarMod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, MOD_ARMADURA);
			}
		} else if (LLUVIA_ACIDA.equals(id)) {
			server.getOverworld().setWeather(12000, 0, false, false);
		}
	}

	/** Cada tick, por jugador vivo (no creativo ni espectador). */
	static void jugador(ServerPlayerEntity p, long tick, java.util.Set<String> activos) {
		if (activos.contains(PIES_PESADOS)) {
			ponerMod(p, EntityAttributes.GENERIC_JUMP_STRENGTH, MOD_SALTO);
		}
		if (activos.contains(ARMADURA_PAPEL)) {
			ponerMod(p, EntityAttributes.GENERIC_ARMOR, MOD_ARMADURA);
			ponerMod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, MOD_ARMADURA);
		}
		if (tick % 40L == 0L && activos.contains(SUMERGIDOS) && !p.isSubmergedInWater()) {
			herir(p, "sumergidos", " no aguantó fuera del agua", 2.0F);
		}
		if (tick % 20L == 0L && activos.contains(AGUA_ACIDA) && p.isTouchingWater()) {
			herir(p, "agua_acida", " se disolvió en el agua ácida", 2.0F);
		}
		if (tick % 20L == 0L && activos.contains(SOL)) {
			sol(p);
		}
		if (tick % 40L == 0L && activos.contains(LLUVIA_ACIDA) && bajoElCielo(p)) {
			herir(p, "lluvia_acida", " se derritió bajo la lluvia ácida", 1.0F);
			gastarArmadura(p, 2);
		}
		if (tick % 1200L == 0L && activos.contains(IMPUESTO)) {
			if (p.experienceLevel > 0) {
				p.addExperienceLevels(-1);
			} else {
				herir(p, "impuesto", " no pudo pagar el impuesto de Peñis", 2.0F);
			}
		}
	}

	private static void sol(ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		if (w.getRegistryKey() != World.OVERWORLD || !w.isDay() || w.isRaining() || p.isTouchingWaterOrRain() || !bajoElCielo(p)) {
			return;
		}
		ItemStack casco = p.getEquippedStack(EquipmentSlot.HEAD);
		if (!casco.isEmpty()) {
			if (casco.isDamageable()) {
				casco.damage(1, p, EquipmentSlot.HEAD);
			}
			return;
		}
		p.setOnFireFor(4.0F);
	}

	private static boolean bajoElCielo(ServerPlayerEntity p) {
		return p.getServerWorld().getRegistryKey() == World.OVERWORLD && p.getServerWorld().isSkyVisible(BlockPos.ofFloored(p.getEyePos()));
	}

	private static void gastarArmadura(ServerPlayerEntity p, int cuanto) {
		for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack a = p.getEquippedStack(s);
			if (!a.isEmpty() && a.isDamageable()) {
				a.damage(cuanto, p, s);
			}
		}
	}

	private static void herir(ServerPlayerEntity p, String nombre, String frase, float dano) {
		p.timeUntilRegen = 0;
		p.damage(Danos.letal(p, nombre, frase), dano);
	}

	private static void ponerMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> atributo, Identifier id) {
		EntityAttributeInstance a = p.getAttributeInstance(atributo);
		if (a != null && !a.hasModifier(id)) {
			a.addTemporaryModifier(new EntityAttributeModifier(id, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void quitarMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> atributo, Identifier id) {
		EntityAttributeInstance a = p.getAttributeInstance(atributo);
		if (a != null) {
			a.removeModifier(id);
		}
	}

	/** Luna sangrienta: de noche (en el mundo normal) los monstruos hacen el doble de daño. Lo llama Efectos.alRecibirDano. */
	public static float alRecibirDano(ServerPlayerEntity j, DamageSource s, float dano) {
		if (!MomentoPenis.activo(LUNA_SANGRIENTA) || !(s.getAttacker() instanceof Monster)) {
			return dano;
		}
		ServerWorld w = j.getServerWorld();
		return w.getRegistryKey() == World.OVERWORLD && !w.isDay() ? dano * 2.0F : dano;
	}
}
