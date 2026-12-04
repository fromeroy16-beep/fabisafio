package fabisafio.economia;

import net.minecraft.util.StringIdentifiable;

public enum ParteTragamonedas implements StringIdentifiable {
	LOWER("lower"),
	MIDDLE("middle"),
	UPPER("upper");

	private final String nombre;

	ParteTragamonedas(String nombre) {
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
