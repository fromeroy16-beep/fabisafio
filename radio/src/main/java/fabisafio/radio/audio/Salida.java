package fabisafio.radio.audio;

/** Recibe el audio ya decodificado: trozos de sonido mono de 16 bits. */
public interface Salida {
	/** Entrega un trozo. Espera si el reproductor va lleno; lanza InterruptedException cuando hay que parar. */
	void trozo(short[] mono, int n, int rate) throws InterruptedException;
}
