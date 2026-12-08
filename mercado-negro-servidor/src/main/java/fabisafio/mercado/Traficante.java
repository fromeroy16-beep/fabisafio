package fabisafio.mercado;

import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;

/**
 * El traficante: un aldeano quieto y sin sonido con el tag {@code fabisafio_traficante}. Al tocarlo se abre su tienda,
 * que se paga con fabitas físicas (las del mod Fabisafío, buscadas por su nombre). Lo que vende y a cuánto lo decide /mercado.
 */
public final class Traficante {
	public static final String TAG = "fabisafio_traficante";

	private Traficante() {
	}

	public static void registrar() {
		UseEntityCallback.EVENT.register((jugador, mundo, mano, entidad, golpe) -> {
			if (mundo.isClient() || !(entidad instanceof VillagerEntity v) || !v.getCommandTags().contains(TAG)) {
				return ActionResult.PASS;
			}
			if (mano != Hand.MAIN_HAND || jugador.isSpectator() || !(jugador instanceof ServerPlayerEntity p)) {
				return ActionResult.SUCCESS;
			}
			if (!Config.bebidas && !Config.hierba) {
				return ActionResult.SUCCESS;
			}
			TradeOfferList ofertas = v.getOffers();
			ofertas.clear();
			ofertas.addAll(construir());
			if (ofertas.isEmpty()) {
				return ActionResult.SUCCESS;
			}
			v.setCustomer(p);
			v.sendOffers(p, v.getDisplayName(), 0);
			return ActionResult.SUCCESS;
		});
	}

	private static Item fabita(String n) {
		return Registries.ITEM.get(Identifier.of("fabisafio", n));
	}

	/** Precio válido: de 1 a 9 con monedas de 1, o múltiplo de 10 hasta 6400 con monedas de 10 y 100. */
	public static boolean precioValido(int p) {
		return p >= 1 && p <= 6400 && (p < 10 || p % 10 == 0);
	}

	public static TradeOfferList construir() {
		TradeOfferList l = new TradeOfferList();
		Item f1 = fabita("fabita_1");
		Item f10 = fabita("fabita_10");
		Item f100 = fabita("fabita_100");
		if (f1 == Items.AIR || f10 == Items.AIR || f100 == Items.AIR) {
			return l;
		}
		for (Catalogo.Def d : Catalogo.LISTA) {
			boolean activo = switch (d.tipo()) {
				case HIERBA, ARMADO -> Config.hierba;
				default -> Config.bebidas;
			};
			int precio = Config.precio(d.id(), d.precio());
			Item item = Mercado.ITEMS.get(d.id());
			if (!activo || item == null || !precioValido(precio)) {
				continue;
			}
			TradedItem primero;
			Optional<TradedItem> segundo = Optional.empty();
			if (precio < 10) {
				primero = new TradedItem(f1, precio);
			} else {
				int centenas = precio / 100;
				int decenas = precio % 100 / 10;
				if (centenas > 0) {
					primero = new TradedItem(f100, centenas);
					if (decenas > 0) {
						segundo = Optional.of(new TradedItem(f10, decenas));
					}
				} else {
					primero = new TradedItem(f10, decenas);
				}
			}
			l.add(new TradeOffer(primero, segundo, new ItemStack(item), 0, 1_000_000, false, 0, 0, 0.0F, 0));
		}
		return l;
	}
}
