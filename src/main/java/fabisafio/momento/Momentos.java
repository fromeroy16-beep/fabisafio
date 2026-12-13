package fabisafio.momento;

import java.util.Collection;
import java.util.List;

/** Los Momentos Peñis que se eligen en la ruleta roja (los mismos del prototipo, sin los que se quitaron). */
public final class Momentos {
	public static final String GAS_ARRIBA = "gas_arriba";
	public static final String GAS_ABAJO = "gas_abajo";
	public static final String VIDA_OCULTA = Visuales.VIDA_OCULTA;
	public static final String SIN_REGENERACION = "sin_regeneracion";
	public static final String CREEPERS = "creepers";
	public static final String VIDA_OCULTA_CREEPERS = Visuales.VIDA_OCULTA_CREEPERS;
	public static final String CEGUERA_CREEPERS = "ceguera_creepers";
	public static final String LUNA = "luna";
	public static final String TODOS_CREEPERS = "todos_creepers";
	public static final String CREEPERS_NORMALES = "creepers_normales";
	public static final String CAMA = "maldicion_cama";
	public static final String CHAT = "maldicion_chat";
	public static final String PALABRA = "maldicion_palabra";
	public static final String DIAMANTE = "maldicion_diamante";
	public static final String BLOQUE = "maldicion_bloque";
	public static final String VACA = "maldicion_vaca";
	public static final String AGACHADO = "maldicion_agachado";
	public static final String ARMADURA = "maldicion_armadura";
	public static final String PUERTA = "maldicion_puerta";
	private static final String SIGUE = " La maldición sigue hasta que alguien caiga.";
	public static final String BUNKER_RAYO = "bunker_rayo";
	public static final String BUNKER_AGUJEROS = "bunker_agujeros";
	public static final String BUNKER_METEORITOS = "bunker_meteoritos";
	public static final String BUNKER_SUPERNOVA = "bunker_supernova";
	public static final String BUNKER_BOMBA = "bunker_bomba";

	/** reloj = el contador es el tiempo para ponerse a salvo. listo = ya se puede lanzar. */
	public record Momento(String id, String nombre, String texto, boolean reloj, boolean listo) {
	}

	private static final List<Momento> PROTOTIPO = List.of(
		new Momento(GAS_ARRIBA, "Gas tóxico (subir)",
			"Peñis libera un gas tóxico invisible en todas las dimensiones. Antes que termine el contador todos deben subir por encima de la capa 250 o recibirán daño hasta morir.",
			true, true),
		new Momento(GAS_ABAJO, "Gas tóxico (bajar)",
			"¡Peñis ha liberado un gas tóxico invisible! Antes que termine el contador TODOS deben DESCENDER a una capa negativa (desde la -1 hacia abajo), o recibirán daño hasta morir.",
			true, true),
		new Momento(VIDA_OCULTA, "Vida oculta",
			"Peñis lanzó un conjuro con la ruleta. Hasta que termine el contador no podrán ver su vida.", false, true),
		new Momento(SIN_REGENERACION, "Sin regeneración",
			"Peñis lanzó un conjuro con la ruleta. Hasta que termine el contador no se puede regenerar vida de manera natural.", false, true),
		new Momento(CREEPERS, "Lluvia de creepers",
			"¡Peñis está haciendo llover Creepers Eléctricos! En un momento aleatorio y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de vida en tu posición.",
			false, true),
		new Momento(CREEPERS_NORMALES, "Lluvia de creepers normales",
			"¡Peñis está haciendo llover Creepers! En un momento aleatorio y en más de una ocasión, puede aparecer un Creeper con 1 de vida en tu posición.",
			false, true),
		new Momento(TODOS_CREEPERS, "Todos los creepers",
			"¡Peñis está haciendo llover todos los creepers de Fabisafío! En un momento aleatorio y en más de una ocasión, puede aparecer cualquiera de ellos con 1 de vida en tu posición.",
			false, true),
		new Momento(VIDA_OCULTA_CREEPERS, "Vida oculta + creepers",
			"Peñis lanzó un conjuro con la ruleta. Hasta que termine el contador no podrán ver su vida. Además, en un momento aleatorio y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de vida en tu posición.",
			false, true),
		new Momento(CEGUERA_CREEPERS, "Ceguera + creepers",
			"¡Peñis lanzó un conjuro con la ruleta y dio ceguera por unos momentos! Además, en un momento aleatorio y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de vida en tu posición.",
			false, true),
		new Momento(LUNA, "Maldición de la Luna",
			"¡Vaya horrible noche para tener una maldición! El primer jugador en mirar a la Luna recibirá daño instantáneo y morirá. Este cambio permanecerá hasta que alguien muera por esa razón.",
			false, true),
		new Momento(CAMA, "Maldición de la Cama",
			"¡Peñis maldijo las camas! El primer jugador que se acueste en una cama morirá." + SIGUE, false, true),
		new Momento(CHAT, "Maldición del Chat",
			"¡Peñis maldijo el chat! El primer jugador que escriba en el chat morirá." + SIGUE, false, true),
		new Momento(PALABRA, "Palabra prohibida",
			"¡Peñis prohibió una palabra! El primer jugador que escriba «{palabra}» en el chat morirá." + SIGUE, false, true),
		new Momento(DIAMANTE, "Maldición del Diamante",
			"¡Peñis maldijo los diamantes! El primer jugador que pique un diamante morirá." + SIGUE, false, true),
		new Momento(BLOQUE, "Bloque maldito",
			"¡Peñis maldijo un bloque! El primer jugador que rompa un bloque de «{bloque}» morirá." + SIGUE, false, true),
		new Momento(VACA, "Maldición de la Vaca",
			"¡Peñis maldijo a las vacas! El primer jugador que mate una vaca morirá." + SIGUE, false, true),
		new Momento(AGACHADO, "Maldición del Agachado",
			"¡Peñis maldijo el agacharse! El primer jugador que se agache morirá." + SIGUE, false, true),
		new Momento(ARMADURA, "Maldición de la Armadura",
			"¡Peñis maldijo las armaduras! El primer jugador que se quite una pieza de armadura morirá." + SIGUE, false, true),
		new Momento(PUERTA, "Maldición de la Puerta",
			"¡Peñis maldijo las puertas! El primer jugador que abra una puerta morirá." + SIGUE, false, true),
		new Momento(BUNKER_RAYO, "Rayo mortal y búnker",
			"¡Peñis nos está observando y quiere lanzar un rayo mortal! Chamo construyó un Búnker para salvarnos. Todos deben estar DENTRO antes que termine el contador o recibirán daño hasta morir. Diríjanse a {búnker}.",
			true, true),
		new Momento(BUNKER_AGUJEROS, "Agujeros negros",
			"¡No puede ser! ¡Peñis comprimió más de 700 millones de toneladas de Materia Roja y creó Agujeros Negros! Debemos llegar al Búnker de Chamo antes que termine el contador para evitar ser absorbidos. Quien no esté dentro al finalizar el tiempo recibirá daño hasta morir. Diríjanse a {búnker}.",
			true, true),
		new Momento(BUNKER_METEORITOS, "Lluvia de meteoritos",
			"¡Peñis ha iniciado una Lluvia de Meteoritos! Chamo creó un Búnker para refugiarnos hasta que termine. Deben llegar allí antes que termine el contador o morirán. Diríjanse a {búnker}.",
			true, true),
		new Momento(BUNKER_SUPERNOVA, "Supernova",
			"¡Una estrella gigante está a punto de colapsar! Peñis desató una Supernova y su explosión arrasará todo a su paso. Chamo construyó un Búnker que resistirá la onda. Deben estar DENTRO antes que termine el contador o morirán. Diríjanse a {búnker}.",
			true, true),
		new Momento(BUNKER_BOMBA, "Bomba nuclear",
			"¡Peñis consiguió una bomba nuclear y la va a lanzar! Chamo preparó su Búnker. Todos deben estar DENTRO antes que termine el contador: quien quede fuera no sobrevivirá a la explosión ni a la radiación. Diríjanse a {búnker}.",
			true, true));

	/** Los del prototipo y, después, los desafíos de Fabisafío. */
	public static final List<Momento> TODOS = juntar(PROTOTIPO, Desafios.momentos());

	private static List<Momento> juntar(List<Momento> a, List<Momento> b) {
		List<Momento> l = new java.util.ArrayList<>(a);
		l.addAll(b);
		return List.copyOf(l);
	}

	private Momentos() {
	}

	public static Momento de(String id) {
		for (Momento m : TODOS) {
			if (m.id().equals(id)) {
				return m;
			}
		}
		return null;
	}

	public static boolean delBunker(String id) {
		return BUNKER_RAYO.equals(id) || BUNKER_AGUJEROS.equals(id) || BUNKER_METEORITOS.equals(id) || BUNKER_SUPERNOVA.equals(id) || BUNKER_BOMBA.equals(id);
	}

	private static boolean gas(String id) {
		return GAS_ARRIBA.equals(id) || GAS_ABAJO.equals(id);
	}

	/** Igual que el prototipo: subir y bajar se contradicen, y un búnker no va con otro búnker ni con el gas. */
	public static boolean chocan(String a, String b) {
		if (a.equals(b)) {
			return false;
		}
		if (Desafios.chocan(a, b)) {
			return true;
		}
		if (gas(a) && gas(b)) {
			return true;
		}
		boolean ba = delBunker(a), bb = delBunker(b);
		return ba && bb || ba && gas(b) || bb && gas(a);
	}

	public static boolean chocaCon(String id, Collection<String> elegidos) {
		for (String o : elegidos) {
			if (chocan(o, id)) {
				return true;
			}
		}
		return false;
	}

	/** Duran hasta que alguien cae (la Luna y las demás maldiciones): sin contador. */
	public static boolean esMaldicion(String id) {
		return LUNA.equals(id) || id.startsWith("maldicion_");
	}

	/** Para el panel: "Cama" en vez de "Maldición de la Cama". */
	public static String corto(Momento m) {
		return m.nombre().replace("Maldición de la ", "").replace("Maldición del ", "");
	}

	/** Los que hacen caer Creepers Eléctricos. */
	public static boolean conCreepers(String id) {
		return CREEPERS.equals(id) || VIDA_OCULTA_CREEPERS.equals(id) || CEGUERA_CREEPERS.equals(id);
	}

	public static boolean ocultaVida(String id) {
		return Visuales.ocultaVida(id);
	}

	/** La Luna necesita el cielo de noche a la vista: con ella no hay cielo rojo. */
	public static boolean sinCielo(Collection<String> elegidos) {
		return elegidos.contains(LUNA);
	}

	public static boolean conReloj(Collection<String> elegidos) {
		for (String id : elegidos) {
			Momento m = de(id);
			if (m != null && m.reloj()) {
				return true;
			}
		}
		return false;
	}

	/** Separador de campos en las líneas que van al panel. */
	public static final String SEP = "\u001f";

	/**
	 * Los momentos para el panel de operador: "id␟nombre␟texto␟reloj␟listo␟maldición␟sinCielo␟choca,choca". Las reglas
	 * (cuáles chocan, cuáles son maldiciones) van aquí para que el panel no las lleve escritas.
	 */
	public static List<String> lineas() {
		List<String> l = new java.util.ArrayList<>();
		for (Momento m : TODOS) {
			List<String> choca = new java.util.ArrayList<>();
			for (Momento o : TODOS) {
				if (chocan(m.id(), o.id())) {
					choca.add(o.id());
				}
			}
			l.add(m.id() + SEP + m.nombre() + SEP + m.texto() + SEP + m.reloj() + SEP + m.listo() + SEP + esMaldicion(m.id()) + SEP
				+ sinCielo(List.of(m.id())) + SEP + String.join(",", choca));
		}
		return l;
	}

	/** Solo lo usa el panel de operador (su copia de esta clase viene vacía y se llena con esto); aquí no hace nada. */
	public static void cargar(List<String> lineas) {
	}

	/** Lo que sale en el anuncio si no se escribe otro texto. */
	public static String textoDe(Collection<String> elegidos) {
		StringBuilder s = new StringBuilder();
		for (String id : elegidos) {
			Momento m = de(id);
			if (m != null) {
				if (s.length() > 0) {
					s.append(' ');
				}
				s.append(m.texto());
			}
		}
		return s.toString();
	}

	/** "05:00", "1:30:00" o minutos sueltos ("5"). 0 = sin contador; -1 = no válido. */
	public static int leerContador(String s) {
		if (s == null || s.isBlank()) {
			return 0;
		}
		try {
			String[] p = s.trim().split(":");
			int total = 0;
			if (p.length == 1) {
				total = Integer.parseInt(p[0]) * 60;
			} else if (p.length <= 3) {
				for (String x : p) {
					total = total * 60 + Integer.parseInt(x.isEmpty() ? "0" : x);
				}
			} else {
				return -1;
			}
			return total > 86400 ? -1 : total;
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
