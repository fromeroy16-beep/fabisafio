package fabisafio.cliente;

import fabisafio.Fabisafio;
import fabisafio.red.SkinS2C;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

/** Skins que manda el servidor. Reemplazan la skin de ese nombre en todo el juego. */
public final class SkinsCliente {
	private static final Map<String, SkinTextures> SKINS = new HashMap<>();

	private SkinsCliente() {
	}

	public static SkinTextures de(String nombre) {
		return nombre == null ? null : SKINS.get(nombre.toLowerCase(Locale.ROOT));
	}

	public static Map<String, SkinTextures> todas() {
		return SKINS;
	}

	public static void recibir(SkinS2C p) {
		String clave = p.nombre().toLowerCase(Locale.ROOT);
		Identifier id = Identifier.of("fabisafio", "skins/" + clave.replaceAll("[^a-z0-9_.-]", "_"));
		try {
			NativeImage img = NativeImage.read(p.png());
			if (img.getWidth() != 64 || (img.getHeight() != 64 && img.getHeight() != 32)) {
				Fabisafio.LOG.warn("Skin de {} con tamaño raro: {}x{}", p.nombre(), img.getWidth(), img.getHeight());
			}
			// brazos finos: en las skins slim esta zona del brazo derecho es transparente
			boolean slim = img.getHeight() == 64 && (img.getColor(54, 20) >>> 24) == 0 && (img.getColor(55, 31) >>> 24) == 0;
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
			SKINS.put(clave, new SkinTextures(id, null, null, null, slim ? SkinTextures.Model.SLIM : SkinTextures.Model.WIDE, true));
		} catch (Exception e) {
			Fabisafio.LOG.warn("No se pudo leer la skin de {}", p.nombre(), e);
		}
	}
}
