package fabisafio;

import fabisafio.misiones.Misiones;
import fabisafio.red.CatalogoS2C;
import fabisafio.red.PanelS2C;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Responde al panel con los datos que vive en el servidor. */
public final class Panel {
	private Panel() {
	}

	public static void responder(ServerPlayerEntity p) {
		if (!p.hasPermissionLevel(2)) {
			return;
		}
		MinecraftServer s = p.getServer();
		List<String> ids = new ArrayList<>();
		List<String> titulos = new ArrayList<>();
		List<AdvancementEntry> todos = new ArrayList<>(s.getAdvancementLoader().getAdvancements());
		todos.sort(Comparator.comparing(a -> a.id().toString()));
		for (AdvancementEntry a : todos) {
			if (a.value().display().isEmpty() || a.id().getPath().startsWith("recipes/")) {
				continue;
			}
			ids.add(a.id().toString());
			titulos.add(Text.Serialization.toJsonString(Misiones.tituloLogro(a), s.getRegistryManager()));
		}
		// el catálogo (qué hace cada cambio, momento y mob) solo sale del servidor, y solo a quien tiene el panel
		if (ServerPlayNetworking.canSend(p, CatalogoS2C.ID)) {
			ServerPlayNetworking.send(p, new CatalogoS2C(fabisafio.cambios.Catalogo.pestanasLineas(), fabisafio.cambios.Catalogo.lineas(),
				guiaTextos(), fabisafio.momento.Momentos.lineas()));
		}
		ServerPlayNetworking.send(p, new PanelS2C(Misiones.get(s).pilaresTexto(), ids, titulos, fabisafio.cambios.Cambios.activos(), mobsYCrafteos(),
			fabisafio.mobs.MobsVida.texto(), gruposYCrafteos()));
	}

	private static java.util.List<String> guiaTextos() {
		java.util.List<String> l = new java.util.ArrayList<>(fabisafio.mobs.TextosAviso.lineas());
		l.addAll(fabisafio.guia.Guia.lineasPanel());
		return l;
	}

	private static java.util.List<String> mobsYCrafteos() {
		java.util.List<String> l = new java.util.ArrayList<>(fabisafio.mobs.MobsNuevos.encendidos());
		l.addAll(fabisafio.guia.Guia.activos());
		return l;
	}

	private static java.util.List<String> gruposYCrafteos() {
		java.util.List<String> l = new java.util.ArrayList<>(fabisafio.mobs.MobsNuevos.gruposTexto());
		l.addAll(fabisafio.guia.Guia.gruposTexto());
		return l;
	}
}
