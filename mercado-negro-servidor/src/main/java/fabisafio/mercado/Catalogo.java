package fabisafio.mercado;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;

/** Todo lo que vende el mercado negro, con su efecto, su bajón, su alcohol y su precio de partida. */
public final class Catalogo {
	public enum Tipo {LATA, SODA, LICOR, TRAGO, REMEDIO, HIERBA, ARMADO}

	public record Efecto(RegistryEntry<StatusEffect> efecto, int segundos, int amp) {
	}

	public record Def(String id, Tipo tipo, int alcohol, int precio, int apila, List<Efecto> efectos, List<Efecto> bajon) {
		public int segundosEfecto() {
			int m = 0;
			for (Efecto e : efectos) {
				m = Math.max(m, e.segundos());
			}
			return m;
		}

		public int segundosBajon() {
			int m = 0;
			for (Efecto e : bajon) {
				m = Math.max(m, e.segundos());
			}
			return m;
		}
	}

	/** Precio según el nivel de 1 a 3 (en fabitas; siempre múltiplo de 10 para poder pagarlo con dos tipos de moneda). */
	private static final int[] NIVEL = {0, 40, 80, 160};

	public static final List<Def> LISTA = new ArrayList<>();

	private Catalogo() {
	}

	private static Efecto e(RegistryEntry<StatusEffect> ef, int seg, int amp) {
		return new Efecto(ef, seg, amp);
	}

	private static List<Efecto> l(Efecto... x) {
		return List.of(x);
	}

	private static void a(String id, Tipo t, int alcohol, int precio, int apila, List<Efecto> ef, List<Efecto> baj) {
		LISTA.add(new Def(id, t, alcohol, precio, apila, ef, baj));
	}

	static {
		// latas: un efecto fuerte y un bajón; solo una a la vez
		a("lata_gol", Tipo.LATA, 0, NIVEL[2], 1, l(e(StatusEffects.STRENGTH, 180, 0)), l(e(StatusEffects.HUNGER, 20, 0)));
		a("lata_bufalo", Tipo.LATA, 0, NIVEL[2], 1, l(e(StatusEffects.SPEED, 150, 1), e(StatusEffects.HASTE, 150, 0)), l(e(StatusEffects.SLOWNESS, 20, 0)));
		a("lata_bestia", Tipo.LATA, 0, NIVEL[1], 1, l(e(StatusEffects.JUMP_BOOST, 90, 2)), l(e(StatusEffects.WEAKNESS, 20, 0)));
		a("lata_trueno", Tipo.LATA, 0, NIVEL[3], 1, l(e(StatusEffects.RESISTANCE, 90, 1)), l(e(StatusEffects.NAUSEA, 10, 0)));
		a("lata_colmillo", Tipo.LATA, 0, NIVEL[3], 1, l(e(StatusEffects.NIGHT_VISION, 180, 0), e(StatusEffects.REGENERATION, 180, 0)), l(e(StatusEffects.BLINDNESS, 5, 0)));
		// bebidas sin alcohol
		a("soda_negra", Tipo.SODA, 0, 10, 16, l(e(StatusEffects.SPEED, 20, 0)), l());
		a("soda_blanca", Tipo.SODA, 0, 10, 16, l(e(StatusEffects.JUMP_BOOST, 20, 0)), l());
		// licores solos: mucho alcohol y casi nada de provecho
		for (String id : new String[] {"botella_ron", "botella_vodka", "botella_whisky", "botella_pisco"}) {
			a(id, Tipo.LICOR, 2, NIVEL[1], 16, l(e(StatusEffects.RESISTANCE, 30, 0)), l());
		}
		// tragos
		a("trago_piscola", Tipo.TRAGO, 1, NIVEL[1], 8, l(e(StatusEffects.SPEED, 180, 0)), l());
		a("trago_pisco_sour", Tipo.TRAGO, 1, NIVEL[1], 8, l(e(StatusEffects.NIGHT_VISION, 300, 0)), l());
		a("trago_chilcano", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.WATER_BREATHING, 240, 0), e(StatusEffects.DOLPHINS_GRACE, 240, 0)), l());
		a("trago_terremoto", Tipo.TRAGO, 2, NIVEL[2], 8, l(e(StatusEffects.STRENGTH, 120, 0), e(StatusEffects.SLOWNESS, 120, 0)), l());
		a("trago_cubata", Tipo.TRAGO, 1, NIVEL[1], 8, l(e(StatusEffects.HASTE, 180, 1)), l());
		a("trago_mojito", Tipo.TRAGO, 1, NIVEL[1], 8, l(e(StatusEffects.JUMP_BOOST, 120, 1), e(StatusEffects.SLOW_FALLING, 120, 0)), l());
		a("trago_pina_colada", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.SATURATION, 1, 0), e(StatusEffects.REGENERATION, 10, 0)), l());
		a("trago_daiquiri", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.HERO_OF_THE_VILLAGE, 300, 0)), l());
		a("trago_whisky_sour", Tipo.TRAGO, 2, NIVEL[2], 8, l(e(StatusEffects.RESISTANCE, 180, 0)), l());
		a("trago_old_fashioned", Tipo.TRAGO, 2, NIVEL[3], 8, l(e(StatusEffects.ABSORPTION, 120, 1)), l());
		a("trago_whisky_negro", Tipo.TRAGO, 2, NIVEL[3], 8, l(e(StatusEffects.HEALTH_BOOST, 180, 0)), l());
		a("trago_mula", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.REGENERATION, 20, 1)), l());
		a("trago_bloody_mary", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.FIRE_RESISTANCE, 300, 0)), l());
		a("trago_fantasma", Tipo.TRAGO, 2, NIVEL[3], 8, l(e(StatusEffects.INVISIBILITY, 90, 0)), l());
		a("trago_amanecer", Tipo.TRAGO, 1, NIVEL[2], 8, l(e(StatusEffects.LUCK, 600, 0)), l());
		a("trago_tormenta", Tipo.TRAGO, 4, NIVEL[3], 8, l(e(StatusEffects.STRENGTH, 60, 1), e(StatusEffects.SPEED, 60, 1)), l(e(StatusEffects.NAUSEA, 15, 0)));
		a("trago_remedio", Tipo.REMEDIO, 0, NIVEL[1], 8, l(), l());
		// hierba
		a("hierba", Tipo.HIERBA, 0, NIVEL[1], 16, l(e(StatusEffects.RESISTANCE, 45, 0)), l(e(StatusEffects.HUNGER, 15, 0)));
		a("armado", Tipo.ARMADO, 0, NIVEL[2], 16, l(e(StatusEffects.RESISTANCE, 120, 0), e(StatusEffects.ABSORPTION, 120, 0)), l(e(StatusEffects.SLOWNESS, 30, 0), e(StatusEffects.HUNGER, 30, 0)));
	}

	public static Def de(String id) {
		for (Def d : LISTA) {
			if (d.id().equals(id)) {
				return d;
			}
		}
		return null;
	}
}
