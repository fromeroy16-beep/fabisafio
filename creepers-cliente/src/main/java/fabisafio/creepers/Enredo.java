package fabisafio.creepers;

/** Solo lo que la pantalla necesita saber: cuánto dura cada tipo de enredo. */
public class Enredo {
	public static int tiempo(int tipo) {
		return tipo == 1 ? 300 : 240;
	}
}
