package fabisafio.cliente;

import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.ResourceTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

/** Mientras dura el Momento Peñis, la lluvia cae roja (misma receta de color que el prototipo). */
final class LluviaRoja {
	private static final Identifier LLUVIA = Identifier.of("minecraft", "textures/environment/rain.png");
	private static boolean puesta;

	private LluviaRoja() {
	}

	static void poner(boolean roja) {
		if (roja == puesta) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		TextureManager tm = mc.getTextureManager();
		if (roja) {
			NativeImage img = leer(mc);
			if (img == null) {
				return;
			}
			for (int y = 0; y < img.getHeight(); y++) {
				for (int x = 0; x < img.getWidth(); x++) {
					int abgr = img.getColor(x, y);
					int a = abgr >>> 24;
					int lum = ((abgr & 0xFF) + (abgr >> 8 & 0xFF) + (abgr >> 16 & 0xFF)) / 3;
					int r = Math.min(255, 110 + lum / 2);
					int g = lum / 12;
					int b = lum / 14;
					img.setColor(x, y, a << 24 | b << 16 | g << 8 | r);
				}
			}
			tm.registerTexture(LLUVIA, new NativeImageBackedTexture(img));
		} else {
			tm.registerTexture(LLUVIA, new ResourceTexture(LLUVIA));
		}
		puesta = roja;
	}

	private static NativeImage leer(MinecraftClient mc) {
		try {
			Resource r = mc.getResourceManager().getResourceOrThrow(LLUVIA);
			try (InputStream in = r.getInputStream()) {
				return NativeImage.read(in);
			}
		} catch (Exception ex) {
			return null;
		}
	}
}
