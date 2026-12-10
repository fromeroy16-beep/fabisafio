package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class RadioCliente implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Radio.abrirPantalla = PantallaRadio::abrir;
		Radio.abrirPantallaMano = PantallaRadio::abrirMano;
		Radio.latido = Sonido::visto;
		ClientTickEvents.END_CLIENT_TICK.register(Sonido::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Sonido.cerrarTodo());
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Sonido.cerrarTodo());

		// Una tecla para la radio que llevas en la mano (la dirección y el volumen), sin tener que apuntar al aire
		KeyBinding tecla = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.fabisafio_radio.abrir", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, KeyBinding.MISC_CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (tecla.wasPressed()) {
				if (mc.player == null || mc.currentScreen != null) {
					continue;
				}
				if (mc.player.getMainHandStack().isOf(Radio.ITEM)) {
					PantallaRadio.abrirMano(Hand.MAIN_HAND);
				} else if (mc.player.getOffHandStack().isOf(Radio.ITEM)) {
					PantallaRadio.abrirMano(Hand.OFF_HAND);
				}
			}
		});
	}
}
