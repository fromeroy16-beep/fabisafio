package fabisafio.bestias.cliente;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;

/** Dibujo de las bestias y los efectos en pantalla (reflejo y pantalla azul). */
public class BestiasCliente implements ClientModInitializer {
	private static final Map<String, EntityModelLayer> CAPAS = new HashMap<>();

	static EntityModelLayer capa(String n) {
		return CAPAS.computeIfAbsent(n, k -> new EntityModelLayer(BestiasVista.id(k), "main"));
	}

	@Override
	public void onInitializeClient() {
		EntityModelLayerRegistry.registerModelLayer(capa("hongo_venenoso"), Modelos::hongo_venenoso);
		EntityModelLayerRegistry.registerModelLayer(capa("pulpo_rio"), Modelos::pulpo_rio);
		EntityModelLayerRegistry.registerModelLayer(capa("nautilus_volador"), Modelos::nautilus_volador);
		EntityModelLayerRegistry.registerModelLayer(capa("abejorro"), Modelos::abejorro);
		EntityModelLayerRegistry.registerModelLayer(capa("erizo"), Modelos::erizo);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_pirata"), Modelos::acc_pirata);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_arco"), Modelos::acc_arco);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_armado"), Modelos::acc_armado);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_hinchado"), Modelos::acc_hinchado);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_mochilero"), Modelos::acc_mochilero);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_lloron"), Modelos::acc_lloron);
		EntityModelLayerRegistry.registerModelLayer(capa("acc_congelado"), Modelos::acc_congelado);
		EntityModelLayerRegistry.registerModelLayer(capa("ghillie"), Ghillie::datos);
		EntityModelLayerRegistry.registerModelLayer(capa("creeper_rojo"), ModeloRojo::datos);

		EntityRendererRegistry.register(BestiasVista.HONGO, c -> new Renders.Simple<>(c, capa("hongo_venenoso"), "hongo", "hongo_venenoso", 0.4F));
		EntityRendererRegistry.register(BestiasVista.PULPO, c -> new Renders.Simple<>(c, capa("pulpo_rio"), "pulpo", "pulpo_rio", 0.5F));
		EntityRendererRegistry.register(BestiasVista.NAUTILUS, c -> new Renders.Simple<>(c, capa("nautilus_volador"), "nautilus", "nautilus_volador", 0.4F));
		EntityRendererRegistry.register(BestiasVista.ABEJORRO, c -> new Renders.Simple<>(c, capa("abejorro"), "abejorro", "abejorro", 0.4F));
		EntityRendererRegistry.register(BestiasVista.ERIZO, c -> new Renders.Simple<>(c, capa("erizo"), "erizo", "erizo", 0.3F));
		EntityRendererRegistry.register(BestiasVista.ARANA_ACUATICA, c -> new Renders.Arana(c, "arana_acuatica", 1.0F, false));
		EntityRendererRegistry.register(BestiasVista.ARANA_TEJEDORA, c -> new Renders.Arana(c, "arana_tejedora", 1.0F, false));
		EntityRendererRegistry.register(BestiasVista.ARANA_MADRE, c -> new Renders.Arana(c, "arana_madre", 1.35F, true));
		EntityRendererRegistry.register(BestiasVista.ARANA_CRIA, c -> new Renders.Arana(c, "arana_madre", 0.36F, false));
		EntityRendererRegistry.register(BestiasVista.PIRATA, c -> new Renders.Esqueleto(c, "pirata"));
		EntityRendererRegistry.register(BestiasVista.FRANCOTIRADOR, c -> new Renders.Esqueleto(c, "francotirador"));
		EntityRendererRegistry.register(BestiasVista.ARMADO, c -> new Renders.Esqueleto(c, "armado"));
		EntityRendererRegistry.register(BestiasVista.BAILARIN, c -> new Renders.Esqueleto(c, "bailarin"));
		EntityRendererRegistry.register(BestiasVista.HINCHADO, c -> new Renders.Zombie(c, "hinchado"));
		EntityRendererRegistry.register(BestiasVista.MOCHILERO, c -> new Renders.Zombie(c, "mochilero"));
		EntityRendererRegistry.register(BestiasVista.LLORON, c -> new Renders.Zombie(c, "lloron"));
		EntityRendererRegistry.register(BestiasVista.CONGELADO, c -> new Renders.Zombie(c, "congelado"));
		EntityRendererRegistry.register(BestiasVista.ESPEJO, Renders.Espejo::new);
		EntityRendererRegistry.register(BestiasVista.ROJO, Renders.Rojo::new);
		EntityRendererRegistry.register(BestiasVista.BALA, FlyingItemEntityRenderer::new);

		ClientTickEvents.END_CLIENT_TICK.register(Efectos::tick);
		HudRenderCallback.EVENT.register(Efectos::hud);
	}
}
