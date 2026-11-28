package fabisafio.pilar;

import net.minecraft.util.StringIdentifiable;

public enum ParteMisiones implements StringIdentifiable {
	LOWER("lower"),
	UPPER("upper");

	private final String nombre;

	ParteMisiones(String nombre) {
		this.nombre = nombre;
	}

	public int altura() {
		return ordinal();
	}

	@Override
	public String asString() {
		return nombre;
	}
}
