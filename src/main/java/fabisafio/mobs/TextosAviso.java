package fabisafio.mobs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mensajes ya escritos para las ruletas amarilla (mobs nuevos) y naranja (cambios de dificultad). El panel los pone solos
 * en el anuncio al elegir mobs o cambios; se pueden editar. Sin dependencias del juego.
 */
public final class TextosAviso {
	/** Cuántas frases distintas hay para anunciar mobs. */
	public static final int FRASES_MOBS = 4;

	private record Mob(String nombre, boolean fem, String que) {
	}

	private static final Map<String, Mob> MOBS = new HashMap<>();
	private static final Map<String, String> CAMBIOS = new HashMap<>();

	private static void mob(String id, String nombre, boolean fem, String que) {
		MOBS.put(id, new Mob(nombre, fem, que));
	}

	static {
		// creepers
		mob("fabisafio_creepers:nuclear_creeper", "Creeper Nuclear", false,
			"Una bomba con cara de creeper que suena como un contador Geiger al acercarse. Su explosión deja la zona irradiada y puede gastar tu tótem o matarte.");
		mob("fabisafio_creepers:root_creeper", "Creeper Raíz de Azalea", false,
			"Pequeño y rápido, sale al romper césped u hojas. Al explotar te enreda con raíces: acierta 5 teclas WASD seguidas para zafarte.");
		mob("fabisafio_creepers:pastel_creeper", "Creeper Pastel", false,
			"Explota al contacto, sin mecha, y te estampa un pastel en la cara: la pantalla se llena de crema.");
		mob("fabisafio_creepers:matrioska_creeper", "Creeper Matrioska", false,
			"Una muñeca rusa con cara de creeper: al explotar se abre y suelta creepers más pequeños.");
		mob("fabisafio_creepers:resorte_creeper", "Creeper Resorte", false, "Al explotar te manda volando por los aires con un buen BOING.");
		mob("fabisafio_creepers:dron_creeper", "Creeper Dron", false,
			"Un dron kamikaze que vuela hacia ti: te fija como objetivo y se lanza a explotar.");
		mob("fabisafio_creepers:telarana_creeper", "Creeper Telaraña", false,
			"Al explotar te atrapa en telarañas: no podrás moverte hasta pulsar ESPACIO 10 veces.");
		mob("fabisafio_creepers:racimo_creeper", "Creeper Racimo", false,
			"Explota en una lluvia de mini explosiones por la zona, avisando en el suelo antes de cada una. Solo rompe bloques ligeros.");
		mob("fabisafio_creepers:metal_creeper", "Creeper Metálico", false,
			"Un creeper de metal. Al explotar apaga tu armadura unos segundos, así que el siguiente golpe te llega sin protección, y te frena un momento.");
		// criaturas
		mob("fabisafio_criaturas:saltarina", "Araña Saltarina", true, "Prepara el salto medio segundo y se lanza rasante hacia ti.");
		mob("fabisafio_criaturas:escorpion", "Escorpión", false, "Te ataca con rápidos picotazos.");
		mob("fabisafio_criaturas:escarabajo", "Escarabajo", false, "Un escarabajo blindado que te embiste con fuerza.");
		mob("fabisafio_criaturas:ciempies", "Ciempiés", false, "Largo y muy rápido. Su mordisco envenena.");
		mob("fabisafio_criaturas:medusa", "Medusa", true,
			"Vuela bajo, se agarra a tu cabeza y te lleva volando unos 15 s. Solo otro jugador puede matarla.");
		mob("fabisafio_criaturas:fantasma", "Fantasma", false, "Un fantasma rojo que flota y te persigue, golpeando con los puños.");
		mob("fabisafio_criaturas:lanzahuesos", "Lanzahuesos", false, "Un esqueleto que te dispara huesos desde lejos.");
		mob("fabisafio_criaturas:flashbang", "Flashbang", false,
			"Más rápido que tú. Explota al contacto: pantalla en blanco, pitido en los oídos y un daño letal.");
		mob("fabisafio_criaturas:encadenado", "Encadenado", false,
			"Un zombi caballero con casco y armadura rota que te azota con una bola con cadena.");
		// bestias
		mob("fabisafio_bestias:hongo_venenoso", "Hongo Venenoso", false,
			"Avanza a saltitos y, si te acercas, suelta una nube de esporas que te envenena.");
		mob("fabisafio_bestias:pulpo_rio", "Pulpo de Río", false,
			"Vive en ríos y pantanos. Si te ve de cerca te lanza tinta y te deja ciego unos segundos.");
		mob("fabisafio_bestias:nautilus_volador", "Nautilus Volador", false,
			"Sale del mar y te persigue volando. Te embiste y te manda lejos.");
		mob("fabisafio_bestias:abejorro", "Abejorro", false,
			"Un abejorro gigante que vuela entre las flores. Su picadura te deja lento.");
		mob("fabisafio_bestias:erizo", "Erizo", false,
			"Si lo golpeas o lo tocas, te pincha. Cuando se asusta se hace bolita y recibe la mitad del daño.");
		mob("fabisafio_bestias:arana_acuatica", "Araña Acuática", true,
			"Camina sobre el agua y respira bajo ella. Sale cerca de ríos, pantanos y la costa.");
		mob("fabisafio_bestias:arana_madre", "Araña Madre", true,
			"Más grande que una araña normal y carga a sus crías en la espalda. Al morir, las crías saltan a atacarte.");
		mob("fabisafio_bestias:arana_tejedora", "Araña Tejedora", true,
			"Va dejando telarañas a su paso y te lanza hilo desde lejos que te deja muy lento.");
		mob("fabisafio_bestias:esqueleto_pirata", "Esqueleto Pirata", false,
			"En vez de flechas dispara balas de cañón que te empujan lejos.");
		mob("fabisafio_bestias:esqueleto_francotirador", "Esqueleto Francotirador", false,
			"Camuflado entre las hojas, te dispara desde muy lejos. Antes de cada tiro te marca con un punto rojo: tienes 1 segundo para cubrirte.");
		mob("fabisafio_bestias:esqueleto_armado", "Esqueleto Armado", false,
			"Al morir queda como un montón de huesos y a los 3 segundos se vuelve a armar. Golpea el montón para acabar con él.");
		mob("fabisafio_bestias:esqueleto_bailarin", "Esqueleto Bailarín", false,
			"Esquiva la mitad de las flechas y tridentes saltando hacia un lado. Mejor pelear cuerpo a cuerpo.");
		mob("fabisafio_bestias:zombie_hinchado", "Zombie Hinchado", false,
			"Al morir se infla y revienta: te da náusea y suelta 2 minizombies.");
		mob("fabisafio_bestias:zombie_mochilero", "Zombie Mochilero", false,
			"Lleva una mochila con cosas al azar. Mátalo y ábrela con clic derecho.");
		mob("fabisafio_bestias:zombie_lloron", "Zombie Llorón", false,
			"No ataca: te sigue llorando y te pone lento. Si le pegas se enoja y te persigue. Si lo dejas tranquilo, se va.");
		mob("fabisafio_bestias:zombie_congelado", "Zombie Congelado", false,
			"Sale en lugares nevados. Su golpe te congela y te deja lento, y va dejando nieve al caminar.");
		mob("fabisafio_bestias:creeper_espejo", "Creeper Espejo", false,
			"Su explosión no rompe bloques, pero te invierte los controles 10 segundos: adelante es atrás y la izquierda es la derecha.");
		mob("fabisafio_bestias:creeper_rojo", "Creeper Rojo", false,
			"No hace daño ni rompe bloques... pero a todos los que estén cerca les da 20 segundos de pantalla azul.");

		cambio("perla-endermite", "Al aterrizar una Ender Pearl es muy probable que aparezca un Endermite a tu lado.");
		cambio("endermites-fuertes", "Peñis fortaleció a los Endermites: ahora son mucho más resistentes y peligrosos.");
		cambio("bloques-creepers", "Peñis corrompió el suelo: al romper bloques hay un 2% de probabilidad de que salga un Creeper.");
		cambio("creepers-electricos", "¡Peñis electrificó a los Creepers! Los Creepers normales ahora son Creepers Eléctricos. Con nuestro equipamiento, solo se sobrevive a su explosión con un escudo.");
		cambio("zombies-trepadores", "Los Zombies ahora pueden escalar paredes como las Arañas y no se queman con el sol.");
		cambio("zombies-mejorados", "Peñis experimenta con los Zombies: ahora todos pueden escalar, no se queman con el sol y aparecen con una Espada de Hierro con Filo V.");
		cambio("zombies-pico-diamante", "Ahora los Zombies aparecen con un Pico de Diamante... ¿Se estarán preparando para algo?");
		cambio("zombies-inteligentes", "Zombies inteligentes, que pueden romper y poner bloques, aparecen de la capa 40 hacia abajo... ¿Se estarán preparando para algo?");
		cambio("aranas-fuerza", "Ahora las Arañas y Arañas de Cueva tienen Fuerza III.");
		cambio("aranas-fuerza-iv", "Fuerza arácnida: todas las Arañas tienen Fuerza IV y las Arañas de Cueva aparecen en cualquier lugar sin importar la luz.");
		cambio("aranas-telarana", "Las Arañas y Arañas de Cueva dejan una Telaraña al golpearte y al morir.");
		cambio("enderman-100-dano", "Ahora los Enderman hacen 100 de daño al golpearte.");
		cambio("criaturas-detectan-invisibles", "Peñis le dio olfato a las criaturas: ahora detectan a los invisibles. La invisibilidad ya no sirve para esconderse de los mobs.");
		cambio("warden-sculk-shrieker", "Peñis corrompió el alma de los Wardens: al morir dejan un Sculk Shrieker.");
		cambio("warden-deep-dark", "Peñis alteró la genética de los Wardens: ahora pueden aparecer naturalmente en el Deep Dark.");
		cambio("blazes-nether", "El Inframundo no descansa: ahora los Blaze aparecen naturalmente en el Nether.");
		cambio("zombies-nether", "Ahora los Zombies aparecen en el Nether, sin importar la luz.");
		cambio("wither-skeleton-nether", "Los Wither Skeleton ahora aparecen naturalmente en el Nether.");
		cambio("wither-skeleton-noche", "Noches de Withers: ahora los Wither Skeleton aparecen de noche en el Overworld.");
		cambio("bogged-noche", "Los Esqueletos Bogged (veneno) ahora aparecen durante la noche.");
		cambio("stray-overworld", "Los Esqueletos Stray ahora pueden salir de noche en el Overworld.");
		cambio("aranas-cueva-overworld", "Las Arañas de Cueva ahora aparecen en el Overworld durante la noche. Además, todas las arañas tienen Velocidad I infinita.");
		cambio("aranas-telaranas", "Al romper una Telaraña existe la probabilidad de que salga una Araña de Cueva.");
		cambio("perla", "Peñis corrompió las Ender Pearls: ahora su daño aumentó a 10.");
		cambio("perla-ignora-armadura", "Peñis corrompió las Ender Pearls: a partir de ahora su daño ignora la armadura.");
		cambio("magma", "El calor de las capas bajas es insoportable: los Bloques de Magma ahora son letales al tocarlos, también por los lados.");
		cambio("dano-lava-fuego", "La Lava y el Fuego han triplicado su daño.");
		cambio("dano-fuego-lava-x10", "El daño del Fuego y de la Lava se multiplicó por 10.");
		cambio("dano-caida", "El daño de caída se multiplicó por 2.");
		cambio("fuego-infinito-nether", "Si te quemas en el Nether, el fuego es infinito.");
		cambio("fuego-sin-armadura-nether", "Estar en el Nether sin alguna pieza de armadura te prende en fuego infinito.");
		cambio("dano-boton", "Pulsar un Botón ahora te mata.");
		cambio("dano-placa", "Pisar una Placa de Presión ahora te mata.");
		cambio("sin-brotes", "Los árboles dejan de soltar brotes, por lo que replantar ya no es una opción.");
		cambio("sin-leche", "Peñis ordeñó a todas las vacas: ya no se puede sacar leche de ellas.");
		cambio("sin-golems", "Peñis lanzó una maldición que impide que las calabazas cobren vida: los Gólems de Hierro y de Nieve ya no se pueden invocar.");
		cambio("extincion-animales", "Peñis lanzó un gas tóxico sobre los animales: fueron extintos y ninguno volverá a aparecer.");
		cambio("sin-regeneracion", "La Regeneración Natural ha sido desactivada permanentemente.");
		cambio("sin-absorcion", "La manzana de oro y la manzana encantada ya no dan Absorción.");
		cambio("respirar-bajo-agua", "Peñis alteró las corrientes de agua: las puertas y trampillas ya no sirven para respirar bajo el agua.");
		cambio("ahogamiento-aumentado", "Ahora pierdes el aire 5 veces más rápido bajo el agua y el daño por ahogamiento se multiplicó por 10.");
		cambio("dano-puertas", "Interactuar con puertas ahora te mata. Las Puertas de Hierro no cuentan.");
		cambio("mis-ojos", "¡Mis ojos! Si miras al Sol tendrás miopía y daltonismo durante 3 minutos, y no podrás ver tu vida.");
		cambio("corazones-mobs", "Ahora los mobs tienen probabilidad de soltar corazones al morir.");
		cambio("candados-hermandad", "Desde ahora, tus mesas de crafteo, hornos y cofres nuevos solo los puede usar tu hermandad. Cámbialo agachado con la mano vacía.");
		cambio("candados-cerrados", "Desde ahora, tus mesas de crafteo, hornos y cofres nuevos solo los puedes usar tú. Cámbialo agachado con la mano vacía.");
		cambio("sin-saqueo", "Peñis maldijo el Saqueo: ya no aumenta lo que sueltan los mobs.");
		cambio("sin-fortuna", "Peñis maldijo la Fortuna: ya no aumenta lo que sueltan los bloques.");
		cambio("sin-rematar", "Los mobs solo sueltan botín si les quitas gran parte de su vida tú mismo. Rematarlos ya no sirve.");
		cambio("sin-botin-spawners", "Los mobs que salen de un Spawner ya no sueltan botín ni experiencia.");
		cambio("granjas-saturadas", "Peñis vigila los lugares donde se mata demasiado: mientras más mobs mueran en la misma zona, menos botín dan. Y los Momentos Peñis irán a buscarte ahí.");
		cambio("sin-comercio", "Los aldeanos dejaron de comerciar con los jugadores.");
		cambio("fabitas-verdes", "Ya circulan las Fabitas verdes: cada una vale 10 fabitas. Retíralas en el cajero.");
		cambio("fabitas-rojas", "Ya circulan las Fabitas rojas: cada una vale 100 fabitas. Retíralas en el cajero.");
		cambio("sin-encantamientos", "Peñis maldijo la magia: ya no se puede encantar en la mesa, el yunque no pasa encantamientos y los aldeanos dejaron de vender cosas encantadas.");
	}

	private static void cambio(String id, String texto) {
		CAMBIOS.put(id, texto);
	}

	private TextosAviso() {
	}

	/** Separador de campos en las líneas que van al panel. */
	public static final String SEP = "\u001f";

	/** Los textos para el panel de operador: "M␟id␟nombre␟fem␟descripción" y "C␟id␟texto". El panel no los trae: los recibe del servidor. */
	public static List<String> lineas() {
		List<String> l = new ArrayList<>();
		for (Map.Entry<String, Mob> e : MOBS.entrySet()) {
			Mob m = e.getValue();
			l.add("M" + SEP + e.getKey() + SEP + m.nombre + SEP + m.fem + SEP + m.que);
		}
		for (Map.Entry<String, String> e : CAMBIOS.entrySet()) {
			l.add("C" + SEP + e.getKey() + SEP + e.getValue());
		}
		return l;
	}

	/** Solo lo usa el panel de operador (su copia de esta clase viene vacía y se llena con esto); aquí no hace nada. */
	public static void cargar(List<String> lineas) {
	}

	/** Nombre propio del mob nuevo, o null si no está en la lista. */
	public static String nombre(String id) {
		Mob m = MOBS.get(id);
		return m == null ? null : m.nombre;
	}

	/** Lo que hace el mob nuevo, o null si no está en la lista. */
	public static String descripcion(String id) {
		Mob m = MOBS.get(id);
		return m == null || m.que.isEmpty() ? null : m.que;
	}

	private static String un(Mob m) {
		return (m.fem ? "una " : "un ") + m.nombre;
	}

	private static String el(Mob m) {
		return (m.fem ? "la " : "el ") + m.nombre;
	}

	private static String lista(List<String> l) {
		if (l.size() <= 1) {
			return l.isEmpty() ? "" : l.get(0);
		}
		return String.join(", ", l.subList(0, l.size() - 1)) + " y " + l.get(l.size() - 1);
	}

	/**
	 * Anuncio de mobs nuevos con su descripción. frase = cuál de las {@link #FRASES_MOBS} variantes. alterno = nombre a usar
	 * si el mob no está en la lista (otro mod).
	 */
	public static String mobs(List<String> ids, int frase, java.util.function.Function<String, String> alterno) {
		List<Mob> ms = new ArrayList<>();
		for (String id : ids) {
			Mob m = MOBS.get(id);
			ms.add(m != null ? m : new Mob(alterno.apply(id), false, ""));
		}
		if (ms.isEmpty()) {
			return "";
		}
		int v = Math.floorMod(frase, FRASES_MOBS);
		StringBuilder fin = new StringBuilder();
		for (Mob m : ms) {
			if (m.que.isEmpty()) {
				continue;
			}
			if (fin.length() > 0) {
				fin.append(' ');
			}
			fin.append(ms.size() == 1 ? m.que : m.nombre + ": " + m.que);
		}
		String cola = fin.length() == 0 ? "" : " " + fin;
		if (ms.size() == 1) {
			Mob m = ms.get(0);
			return switch (v) {
				case 0 -> "¡Se ha avistado " + un(m) + "! " + (cola.isEmpty() ? "" : cola.trim());
				case 1 -> "¡" + capital(el(m)) + " ha emergido!" + cola;
				case 2 -> "Se ha visto una nueva criatura enviada por Peñis: " + el(m) + "." + cola;
				default -> "Ahora spawneará " + el(m) + "." + cola;
			};
		}
		List<String> nombres = new ArrayList<>(), conArticulo = new ArrayList<>();
		for (Mob m : ms) {
			nombres.add(m.nombre);
			conArticulo.add(el(m));
		}
		return switch (v) {
			case 0 -> "¡Se han avistado nuevas criaturas: " + lista(nombres) + "!" + cola;
			case 1 -> "¡Han emergido " + lista(conArticulo) + "!" + cola;
			case 2 -> "Se han visto nuevas criaturas enviadas por Peñis: " + lista(nombres) + "." + cola;
			default -> "Ahora spawnearán " + lista(conArticulo) + "." + cola;
		};
	}

	private static String capital(String s) {
		return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
	}

	/** Anuncio de los cambios de dificultad elegidos (el texto de cada uno, seguidos). */
	public static String cambios(List<String> ids) {
		StringBuilder s = new StringBuilder();
		for (String id : ids) {
			String t = CAMBIOS.get(id);
			if (t == null) {
				continue;
			}
			if (s.length() > 0) {
				s.append(' ');
			}
			s.append(t);
		}
		return s.toString();
	}
}
