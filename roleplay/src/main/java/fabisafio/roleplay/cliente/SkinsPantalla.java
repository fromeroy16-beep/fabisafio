package fabisafio.roleplay.cliente;

import fabisafio.roleplay.red.Entrada;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** El panel de skins del roleplayer: la lista a la izquierda, tu personaje a la derecha con la skin que apuntas, y "Usar". */
public final class SkinsPantalla extends Screen {
	private static final int POR_PAGINA = 7;

	private int pagina;
	/** Skin en la vista previa: "" = la de siempre. */
	private String previa;

	public SkinsPantalla() {
		super(Text.literal("Mis skins"));
		this.previa = SkinsCliente.miElegida;
	}

	@Override
	protected void init() {
		SkinsCliente.vistaPrevia(this.previa);
		List<Entrada> l = SkinsCliente.lista;
		int x = this.width / 2 - 170;
		int y = this.height / 2 - 80;
		int paginas = Math.max(1, (l.size() + POR_PAGINA - 1) / POR_PAGINA);
		this.pagina = Math.max(0, Math.min(this.pagina, paginas - 1));
		// la skin de siempre
		this.addDrawableChild(ButtonWidget.builder(etiqueta("La mía de siempre", "".equals(SkinsCliente.miElegida), "".equals(this.previa)), b -> {
			this.previa = "";
			SkinsCliente.vistaPrevia("");
			this.clearAndInit();
		}).dimensions(x, y, 160, 20).build());
		for (int i = 0; i < POR_PAGINA; i++) {
			int k = this.pagina * POR_PAGINA + i;
			if (k >= l.size()) {
				break;
			}
			Entrada e = l.get(k);
			this.addDrawableChild(ButtonWidget.builder(etiqueta(e.nombre(), e.id().equals(SkinsCliente.miElegida), e.id().equals(this.previa)), b -> {
				this.previa = e.id();
				SkinsCliente.vistaPrevia(e.id());
				this.clearAndInit();
			}).dimensions(x, y + 24 * (i + 1), 160, 20).build());
		}
		if (paginas > 1) {
			this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
				this.pagina--;
				this.clearAndInit();
			}).dimensions(x, y + 24 * (POR_PAGINA + 1), 40, 20).build()).active = this.pagina > 0;
			this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
				this.pagina++;
				this.clearAndInit();
			}).dimensions(x + 120, y + 24 * (POR_PAGINA + 1), 40, 20).build()).active = this.pagina < paginas - 1;
		}
		// usar / cerrar
		int bx = this.width / 2 + 20;
		boolean ya = this.previa.equals(SkinsCliente.miElegida);
		this.addDrawableChild(ButtonWidget.builder(Text.literal(ya ? "Ya la llevas" : "Usar esta skin"), b -> {
			SkinsCliente.elegir(this.previa);
			SkinsCliente.miElegida = this.previa;
			this.clearAndInit();
		}).dimensions(bx, y + 24 * (POR_PAGINA + 1), 150, 20).build()).active = !ya;
		this.addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), b -> this.close())
			.dimensions(this.width / 2 - 50, this.height - 28, 100, 20).build());
	}

	private static Text etiqueta(String nombre, boolean puesta, boolean apuntada) {
		String s = (puesta ? "* " : "") + nombre;
		return Text.literal(apuntada ? "> " + s + " <" : s);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 108, 0xFFFFFF);
		if (SkinsCliente.lista.isEmpty()) {
			ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Todavía no tienes skins para elegir. Pídele a un operador que te dé alguna."),
				this.width / 2, this.height / 2 - 90, 0xFFAAAA);
		}
		MinecraftClient mc = this.client;
		if (mc != null && mc.player != null) {
			int cx = this.width / 2 + 95;
			int cy = this.height / 2 - 80;
			InventoryScreen.drawEntity(ctx, cx - 70, cy, cx + 70, cy + 170, 70, 0.0625F, mouseX, mouseY, mc.player);
		}
		ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("* la que llevas puesta"), this.width / 2 - 90, this.height / 2 + 106, 0xAAAAAA);
	}

	@Override
	public void removed() {
		SkinsCliente.vistaPrevia(null);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
