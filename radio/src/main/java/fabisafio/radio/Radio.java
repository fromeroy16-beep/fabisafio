package fabisafio.radio;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import com.mojang.serialization.Codec;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import java.net.URI;
import java.util.function.Consumer;

/** Radio de Fabisafío: un parlante 3D que se lleva al hombro, se deja en el suelo y toca una dirección de internet. */
public class Radio implements ModInitializer {
	public static final String ID_MOD = "fabisafio_radio";
	public static final Identifier ID = Identifier.of(ID_MOD, "radio");
	/** Largo máximo de la dirección. */
	public static final int MAX_URL = 512;

	public static final RadioBloque BLOQUE = new RadioBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY).strength(0.8f).sounds(BlockSoundGroup.METAL).nonOpaque());
	public static final Item ITEM = new RadioItem(BLOQUE, new Item.Settings().maxCount(1));
	/** La dirección que lleva el objeto en la mano (y que pasa al bloque al ponerlo, y de vuelta al recogerlo). */
	public static ComponentType<String> URL_ITEM;
	/** El volumen de la radio en la mano, en porcentaje (si falta, 100). */
	public static ComponentType<Integer> VOLUMEN_ITEM;
	public static final int VOL_MAX = 200;
	public static BlockEntityType<RadioBE> BE;

	/** Lo pone el cliente: abre la pantalla de la dirección. En el servidor queda vacío. */
	public static Consumer<BlockPos> abrirPantalla;
	/** Lo pone el cliente: abre la pantalla de la dirección de la radio que llevas en esa mano. */
	public static Consumer<Hand> abrirPantallaMano;
	/** Lo pone el cliente: cada tick le avisa que esta radio existe y qué dirección tiene. */
	public static Consumer<RadioBE> latido = be -> {
	};

	@Override
	public void onInitialize() {
		URL_ITEM = Registry.register(Registries.DATA_COMPONENT_TYPE, ID, ComponentType.<String>builder()
			.codec(Codec.STRING).packetCodec(PacketCodecs.string(MAX_URL)).build());
		VOLUMEN_ITEM = Registry.register(Registries.DATA_COMPONENT_TYPE, Identifier.of(ID_MOD, "volumen"),
			ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build());
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(RadioBE::new, BLOQUE).build(null));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(ITEM));

		PayloadTypeRegistry.playC2S().register(UrlC2S.ID, UrlC2S.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(UrlC2S.ID, (m, ctx) -> poner(ctx.player(), m));
		PayloadTypeRegistry.playC2S().register(UrlManoC2S.ID, UrlManoC2S.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(UrlManoC2S.ID, (m, ctx) -> ponerEnMano(ctx.player(), m));

		// Agachado + clic derecho sobre la radio: abre la pantalla (aunque lleves algo en la mano)
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (mano != Hand.MAIN_HAND || !jugador.isSneaking() || jugador.isSpectator()) {
				return ActionResult.PASS;
			}
			BlockPos pos = golpe.getBlockPos();
			if (!mundo.getBlockState(pos).isOf(BLOQUE)) {
				return ActionResult.PASS;
			}
			if (mundo.isClient && abrirPantalla != null) {
				abrirPantalla.accept(pos);
			}
			return ActionResult.SUCCESS;
		});
	}

	/** El servidor revisa todo: alcance, que sea una radio y que la dirección sea http(s) razonable. */
	private static void poner(ServerPlayerEntity jugador, UrlC2S m) {
		BlockPos pos = m.pos();
		if (jugador.squaredDistanceTo(Vec3d.ofCenter(pos)) > 64 || !jugador.getServerWorld().isChunkLoaded(pos)) {
			return;
		}
		if (!(jugador.getServerWorld().getBlockEntity(pos) instanceof RadioBE be)) {
			return;
		}
		String url = limpiar(m.url());
		if (url != null) {
			be.ponerAjustes(url, limpiarVolumen(m.volumen()));
		}
	}

	/** La radio que lleva en la mano: guarda la dirección en el objeto, y suena mientras la lleve. */
	private static void ponerEnMano(ServerPlayerEntity jugador, UrlManoC2S m) {
		ItemStack s = jugador.getStackInHand(m.principal() ? Hand.MAIN_HAND : Hand.OFF_HAND);
		if (!s.isOf(ITEM)) {
			return;
		}
		String url = limpiar(m.url());
		if (url == null) {
			return;
		}
		if (url.isEmpty()) {
			s.remove(URL_ITEM);
		} else {
			s.set(URL_ITEM, url);
		}
		int vol = limpiarVolumen(m.volumen());
		if (vol == 100) {
			s.remove(VOLUMEN_ITEM);
		} else {
			s.set(VOLUMEN_ITEM, vol);
		}
	}

	/** El volumen pedido, dentro de 0 a 200. */
	static int limpiarVolumen(int v) {
		return Math.max(0, Math.min(VOL_MAX, v));
	}

	/** Devuelve la dirección ya limpia, "" si es para apagar, o null si no sirve. */
	public static String limpiar(String cruda) {
		String u = cruda == null ? "" : cruda.strip();
		if (u.isEmpty()) {
			return "";
		}
		if (u.length() > MAX_URL || u.chars().anyMatch(c -> c < 33 || c == 127)) {
			return null;
		}
		String bajo = u.toLowerCase(java.util.Locale.ROOT);
		if (!bajo.startsWith("http://") && !bajo.startsWith("https://")) {
			return null;
		}
		try {
			URI uri = URI.create(u);
			if (uri.getHost() == null) {
				return null;
			}
		} catch (IllegalArgumentException e) {
			return null;
		}
		return u;
	}
}
