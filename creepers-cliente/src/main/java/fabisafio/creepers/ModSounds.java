package fabisafio.creepers;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Los sonidos deben registrarse igual que en el servidor (mismos nombres). */
public class ModSounds {
	public static final Identifier FISION_ID = Identifier.of("fabisafio_creepers", "nuclear.fision");
	public static final SoundEvent GEIGER = reg("nuclear.geiger");
	public static final SoundEvent FISION = reg("nuclear.fision");
	public static final SoundEvent BOOM = reg("nuclear.boom");
	public static final Identifier RAIZ_MECHA_ID = Identifier.of("fabisafio_creepers", "root.mecha");
	public static final SoundEvent RAIZ_MECHA = reg("root.mecha");
	public static final SoundEvent RAIZ_BOOM = reg("root.boom");
	public static final SoundEvent RAIZ_ENREDO = reg("root.enredo");
	public static final SoundEvent RAIZ_OK = reg("root.ok");
	public static final SoundEvent RAIZ_MAL = reg("root.mal");
	public static final SoundEvent RAIZ_LIBRE = reg("root.libre");
	public static final SoundEvent PASTEL_BOOM = reg("pastel.boom");
	public static final Identifier MATRIOSKA_MECHA_ID = Identifier.of("fabisafio_creepers", "matrioska.mecha");
	public static final SoundEvent MATRIOSKA_MECHA = reg("matrioska.mecha");
	public static final SoundEvent MATRIOSKA_ABRE = reg("matrioska.abre");
	public static final Identifier MATRIOSKA_MINI_MECHA_ID = Identifier.of("fabisafio_creepers", "matrioska.mini_mecha");
	public static final SoundEvent MATRIOSKA_MINI_MECHA = reg("matrioska.mini_mecha");
	public static final SoundEvent MATRIOSKA_MINI_POP = reg("matrioska.mini_pop");
	public static final SoundEvent RESORTE_SUELTA = reg("resorte.suelta");
	public static final SoundEvent DRON_ZUMBIDO = reg("dron.zumbido");
	public static final Identifier[] DRON_FIJA_ID = new Identifier[]{
		Identifier.of("fabisafio_creepers", "dron.fija_05"),
		Identifier.of("fabisafio_creepers", "dron.fija_10"),
		Identifier.of("fabisafio_creepers", "dron.fija_15"),
		Identifier.of("fabisafio_creepers", "dron.fija_20")
	};
	public static final SoundEvent[] DRON_FIJA = new SoundEvent[]{reg("dron.fija_05"), reg("dron.fija_10"), reg("dron.fija_15"), reg("dron.fija_20")};
	public static final SoundEvent DRON_PICADA = reg("dron.picada");
	public static final SoundEvent DRON_DERRIBADO = reg("dron.derribado");
	public static final SoundEvent TELARANA_BOOM = reg("telarana.boom");
	public static final SoundEvent TELARANA_ENREDO = reg("telarana.enredo");
	public static final SoundEvent TELARANA_HILO = reg("telarana.hilo");
	public static final SoundEvent TELARANA_LIBRE = reg("telarana.libre");

	private static SoundEvent reg(String path) {
		Identifier id = Identifier.of("fabisafio_creepers", path);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void init() {
	}
}
