package fabisafio.misiones;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.Fabisafio;
import fabisafio.pilar.PilarBE;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/**
 * Mini misión (ruleta rosa): el primero en entregar X gana Y. Lo entregado se consume y el avance se acumula.
 * Misión del día (ruleta cian): entregar objeto o armadura completa (el pilar se los queda) o tener un logro. Ganan todos los que la
 * cumplan (una vez cada uno).
 */
public final class Misiones extends PersistentState {
	public static final int COLOR_ROSA = 0xFF55FF;
	public static final int COLOR_CIAN = 0x55FFFF;
	private static final Gson GSON = new Gson();
	private static final Type<Misiones> TIPO = new Type<>(Misiones::new, Misiones::leer, null);
	public static final String[] MATERIALES = {"cuero", "cota", "hierro", "oro", "diamante", "netherita"};
	private static final Item[][] ARMADURAS = {
		{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
		{Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
		{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
		{Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS},
		{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
		{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS},
	};
	private static final EquipmentSlot[] RANURAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	public static final class Premio {
		public String item;
		public int n;

		public Premio(String item, int n) {
			this.item = item;
			this.n = n;
		}
	}

	public static final class Mini {
		public boolean activa;
		public String item;
		public int cantidad;
		public List<Premio> premios = new ArrayList<>();
		public Map<String, Integer> progreso = new HashMap<>();
		public String ganador;
	}

	public static final class Dia {
		public boolean activa;
		public String tipo; // objeto, armadura, logro
		public String item;
		public int cantidad;
		public String material;
		public String logro;
		public List<Premio> premios = new ArrayList<>();
		public Set<String> completados = new HashSet<>();
		public List<String> nombres = new ArrayList<>();
	}

	private static final class Datos {
		Mini mini;
		Dia dia;
		Set<String> pilares = new LinkedHashSet<>();
	}

	private Datos d = new Datos();

	public Misiones() {
	}

	public static Misiones get(MinecraftServer s) {
		return s.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_misiones");
	}

	private static Misiones leer(NbtCompound t, RegistryWrapper.WrapperLookup r) {
		Misiones m = new Misiones();
		try {
			Datos x = GSON.fromJson(t.getString("json"), Datos.class);
			if (x != null) {
				if (x.pilares == null) {
					x.pilares = new LinkedHashSet<>();
				}
				m.d = x;
			}
		} catch (Exception e) {
			Fabisafio.LOG.warn("No se pudieron leer las misiones", e);
		}
		return m;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound t, RegistryWrapper.WrapperLookup r) {
		t.putString("json", GSON.toJson(d));
		return t;
	}

	public Mini mini() {
		return d.mini;
	}

	public Dia dia() {
		return d.dia;
	}

	// ---------- pilares ----------

	private static String clave(ServerWorld w, BlockPos p) {
		return w.getRegistryKey().getValue() + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ();
	}

	public void agregarPilar(ServerWorld w, BlockPos p) {
		if (d.pilares.add(clave(w, p))) {
			markDirty();
		}
	}

	public void quitarPilar(ServerWorld w, BlockPos p) {
		if (d.pilares.remove(clave(w, p))) {
			markDirty();
		}
	}

	/** "120 64 -35" de cada pilar (con la dimensión si no es el mundo normal). */
	public List<String> pilaresTexto() {
		List<String> l = new ArrayList<>();
		for (String k : d.pilares) {
			String[] p = k.split("\\|");
			if (p.length == 4) {
				String dim = p[0].equals("minecraft:overworld") ? "" : " (" + p[0].replace("minecraft:", "") + ")";
				l.add(p[1] + " " + p[2] + " " + p[3] + dim);
			}
		}
		return l;
	}

	// ---------- lanzar desde el panel ----------

	private static List<Premio> premios(JsonObject j, String clave) {
		List<Premio> l = new ArrayList<>();
		if (j.has(clave) && j.get(clave).isJsonArray()) {
			for (JsonElement e : j.getAsJsonArray(clave)) {
				JsonArray a = e.getAsJsonArray();
				Item it = item(a.get(0).getAsString());
				int n = Math.max(1, Math.min(64 * 36, a.get(1).getAsInt()));
				if (it != Items.AIR) {
					l.add(new Premio(Registries.ITEM.getId(it).toString(), n));
				}
			}
		}
		return l;
	}

	public static Item item(String id) {
		Identifier i = id == null ? null : Identifier.tryParse(id);
		return i == null ? Items.AIR : Registries.ITEM.get(i);
	}

	/** Valida los datos de la mini misión. Devuelve null si está bien o el error. */
	public static String revisarMini(JsonObject j) {
		if (item(texto(j, "entregar")) == Items.AIR) {
			return "Elige qué hay que entregar.";
		}
		return premios(j, "premios").isEmpty() ? "Elige la recompensa." : null;
	}

	public static String revisarDia(MinecraftServer s, JsonObject j) {
		String tipo = texto(j, "tipo");
		switch (tipo == null ? "" : tipo) {
			case "objeto" -> {
				if (item(texto(j, "item")) == Items.AIR) {
					return "Elige el objeto.";
				}
			}
			case "armadura" -> {
				if (material(texto(j, "material")) < 0) {
					return "Elige el material.";
				}
			}
			case "logro" -> {
				Identifier id = Identifier.tryParse(String.valueOf(texto(j, "logro")));
				if (id == null || s.getAdvancementLoader().get(id) == null) {
					return "Elige el logro.";
				}
			}
			default -> {
				return "Elige el tipo de misión.";
			}
		}
		return premios(j, "premios").isEmpty() ? "Elige la recompensa." : null;
	}

	private static String texto(JsonObject j, String k) {
		return j.has(k) && !j.get(k).isJsonNull() ? j.get(k).getAsString() : null;
	}

	private static int entero(JsonObject j, String k, int def) {
		try {
			return j.has(k) ? j.get(k).getAsInt() : def;
		} catch (Exception e) {
			return def;
		}
	}

	public static int material(String m) {
		for (int i = 0; i < MATERIALES.length; i++) {
			if (MATERIALES[i].equals(m)) {
				return i;
			}
		}
		return -1;
	}

	public void empezarMini(JsonObject j) {
		Mini m = new Mini();
		m.activa = true;
		m.item = Registries.ITEM.getId(item(texto(j, "entregar"))).toString();
		m.cantidad = Math.max(1, Math.min(99999, entero(j, "cantidad", 1)));
		m.premios = premios(j, "premios");
		d.mini = m;
		markDirty();
	}

	public void empezarDia(JsonObject j) {
		Dia m = new Dia();
		m.activa = true;
		m.tipo = texto(j, "tipo");
		m.item = "objeto".equals(m.tipo) ? Registries.ITEM.getId(item(texto(j, "item"))).toString() : null;
		m.cantidad = Math.max(1, Math.min(99999, entero(j, "cantidad", 1)));
		m.material = texto(j, "material");
		m.logro = texto(j, "logro");
		m.premios = premios(j, "premios");
		d.dia = m;
		markDirty();
	}

	public boolean quitar(String cual) {
		boolean algo = false;
		if (!"dia".equals(cual) && d.mini != null) {
			d.mini = null;
			algo = true;
		}
		if (!"mini".equals(cual) && d.dia != null) {
			d.dia = null;
			algo = true;
		}
		markDirty();
		return algo;
	}

	public static JsonObject json(String s) {
		try {
			JsonElement e = JsonParser.parseString(s == null || s.isBlank() ? "{}" : s);
			return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
		} catch (Exception e) {
			return new JsonObject();
		}
	}

	// ---------- uso del pilar ----------

	public static void usar(ServerPlayerEntity p, PilarBE be, ItemStack mano) {
		ServerWorld w = (ServerWorld) be.getWorld();
		if (w == null) {
			return;
		}
		Misiones m = get(w.getServer());
		if (be.ocupado()) {
			return;
		}
		Mini mini = m.d.mini;
		if (mini != null && mini.activa && !mano.isEmpty() && mano.isOf(item(mini.item))) {
			m.entregar(p, be, mano, mini);
			return;
		}
		Dia dia = m.d.dia;
		if (dia != null && dia.activa) {
			m.presentar(p, be, dia);
		}
	}

	private void entregar(ServerPlayerEntity p, PilarBE be, ItemStack mano, Mini mini) {
		String id = p.getUuidAsString();
		int lleva = mini.progreso.getOrDefault(id, 0);
		int n = Math.min(mini.cantidad - lleva, mano.getCount());
		if (n <= 0) {
			return;
		}
		// se consume siempre (también en creativo): si no, el que prueba ve que el objeto "se duplica"
		mano.decrement(n);
		lleva += n;
		mini.progreso.put(id, lleva);
		markDirty();
		Item it = item(mini.item);
		p.sendMessage(Text.translatable(it.getTranslationKey()).append(": " + lleva + "/" + mini.cantidad).withColor(COLOR_ROSA), true);
		ServerWorld w = (ServerWorld) be.getWorld();
		w.playSound(null, be.getPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.6F, 1.2F);
		if (lleva >= mini.cantidad) {
			mini.activa = false;
			mini.ganador = p.getGameProfile().getName();
			dar(p, mini.premios);
			be.animar(w);
			Text msg = Text.literal("¡" + mini.ganador + " completó la mini misión y ganó ").append(lista(mini.premios)).append("!").withColor(COLOR_ROSA);
			programar(w.getServer(), msg);
		}
	}

	private void presentar(ServerPlayerEntity p, PilarBE be, Dia dia) {
		String id = p.getUuidAsString();
		if (dia.completados.contains(id)) {
			p.sendMessage(Text.literal("✔").withColor(COLOR_CIAN), true);
			return;
		}
		MinecraftServer s = p.getServer();
		boolean ok;
		Text falta;
		switch (dia.tipo == null ? "" : dia.tipo) {
			case "objeto" -> {
				Item it = item(dia.item);
				int tiene = p.getInventory().count(it);
				ok = tiene >= dia.cantidad;
				falta = Text.translatable(it.getTranslationKey()).append(": " + Math.min(tiene, dia.cantidad) + "/" + dia.cantidad);
			}
			case "armadura" -> {
				int k = material(dia.material);
				int puestas = 0;
				for (int i = 0; i < 4 && k >= 0; i++) {
					if (p.getEquippedStack(RANURAS[i]).isOf(ARMADURAS[k][i])) {
						puestas++;
					}
				}
				ok = puestas == 4;
				falta = Text.literal("Armadura de " + nombreMaterial(dia.material) + ": " + puestas + "/4");
			}
			case "logro" -> {
				Identifier lid = Identifier.tryParse(String.valueOf(dia.logro));
				AdvancementEntry a = lid == null ? null : s.getAdvancementLoader().get(lid);
				ok = a != null && p.getAdvancementTracker().getProgress(a).isDone();
				falta = a == null ? Text.literal("?") : tituloLogro(a);
			}
			default -> {
				return;
			}
		}
		if (!ok) {
			p.sendMessage(Text.empty().append(falta).formatted(Formatting.RED), true);
			return;
		}
		// el pilar se queda lo entregado (antes no se consumía y parecía que el objeto o la armadura se duplicaban)
		if ("objeto".equals(dia.tipo)) {
			Item it = item(dia.item);
			p.getInventory().remove(x -> x.isOf(it), dia.cantidad, p.playerScreenHandler.getCraftingInput());
		} else if ("armadura".equals(dia.tipo)) {
			for (int i = 0; i < 4; i++) {
				p.equipStack(RANURAS[i], ItemStack.EMPTY);
			}
		}
		p.playerScreenHandler.sendContentUpdates();
		dia.completados.add(id);
		dia.nombres.add(p.getGameProfile().getName());
		markDirty();
		dar(p, dia.premios);
		ServerWorld w = (ServerWorld) be.getWorld();
		be.animar(w);
		Text msg = Text.literal("¡" + p.getGameProfile().getName() + " completó la misión del día y ganó ").append(lista(dia.premios)).append("!").withColor(COLOR_CIAN);
		programar(s, msg);
	}

	public static Text tituloLogro(AdvancementEntry a) {
		return a.value().display().map(x -> x.getTitle().copy()).orElse(Text.literal(a.id().toString()));
	}

	public static String nombreMaterial(String m) {
		return switch (m == null ? "" : m) {
			case "cuero" -> "cuero";
			case "cota" -> "cota de malla";
			case "hierro" -> "hierro";
			case "oro" -> "oro";
			case "diamante" -> "diamante";
			case "netherita" -> "netherita";
			default -> "?";
		};
	}

	private static void dar(ServerPlayerEntity p, List<Premio> premios) {
		for (Premio pr : premios) {
			Item it = item(pr.item);
			int resto = pr.n;
			int max = Math.max(1, it.getMaxCount());
			while (resto > 0) {
				int n = Math.min(max, resto);
				p.getInventory().offerOrDrop(new ItemStack(it, n));
				resto -= n;
			}
		}
	}

	/** "3 Manzana dorada y 16 Diamante" */
	public static MutableText lista(List<Premio> premios) {
		MutableText t = Text.empty();
		for (int i = 0; i < premios.size(); i++) {
			if (i > 0) {
				t.append(i == premios.size() - 1 ? " y " : ", ");
			}
			Premio pr = premios.get(i);
			t.append(pr.n + " ").append(Text.translatable(item(pr.item).getTranslationKey()));
		}
		return t;
	}

	// ---------- mensaje al terminar la animación ----------

	private static final int TICK_AVISO = 180;
	private static final List<Object[]> PENDIENTES = new ArrayList<>();
	private static long tick;

	private static void programar(MinecraftServer s, Text msg) {
		PENDIENTES.add(new Object[]{tick + TICK_AVISO, msg});
	}

	public static void tick(MinecraftServer s) {
		tick++;
		Iterator<Object[]> it = PENDIENTES.iterator();
		while (it.hasNext()) {
			Object[] o = it.next();
			if (tick >= (long) o[0]) {
				it.remove();
				s.getPlayerManager().broadcast((Text) o[1], false);
			}
		}
	}

	public static void limpiar() {
		PENDIENTES.clear();
	}

	public static String minusculas(String s) {
		return s.toLowerCase(Locale.ROOT);
	}
}
