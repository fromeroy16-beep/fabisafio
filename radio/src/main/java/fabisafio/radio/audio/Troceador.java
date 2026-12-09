package fabisafio.radio.audio;

/** Junta las muestras que salen del decodificador, las pasa a mono y las entrega en trozos del mismo tamaño. */
final class Troceador {
	/** Muestras por trozo: unos 0,37 segundos a 44,1 kHz. */
	static final int TROZO = 16384;

	private final Salida salida;
	private short[] buf = new short[TROZO];
	private int n;
	private int rate;

	Troceador(Salida salida) {
		this.salida = salida;
	}

	/** Agrega muestras intercaladas (izquierda, derecha, ...); si hay varios canales los promedia. */
	void agregar(short[] datos, int largo, int canales, int tasa) throws InterruptedException {
		if (tasa != rate) {
			vaciar();
			rate = tasa;
		}
		if (canales <= 1) {
			for (int i = 0; i < largo; i++) {
				poner(datos[i]);
			}
			return;
		}
		for (int i = 0; i + canales <= largo; i += canales) {
			int suma = 0;
			for (int c = 0; c < canales; c++) {
				suma += datos[i + c];
			}
			poner((short) (suma / canales));
		}
	}

	private void poner(short v) throws InterruptedException {
		buf[n++] = v;
		if (n == TROZO) {
			vaciar();
		}
	}

	/** Entrega lo que haya juntado (se llama al final y cuando cambia la tasa). */
	void vaciar() throws InterruptedException {
		if (n > 0) {
			short[] listo = buf;
			int largo = n;
			buf = new short[TROZO];
			n = 0;
			salida.trozo(listo, largo, rate);
		}
	}
}
