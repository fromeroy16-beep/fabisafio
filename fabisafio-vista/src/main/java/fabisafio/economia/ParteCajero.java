package fabisafio.economia;

import net.minecraft.util.StringIdentifiable;

public enum ParteCajero implements StringIdentifiable {
	LOWER("lower"),
	UPPER("upper");

	private final String nombre;

	ParteCajero(String nombre) {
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
