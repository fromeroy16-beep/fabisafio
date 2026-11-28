package fabisafio.pilar;

import fabisafio.misiones.Misiones;
import java.util.List;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Texto flotante sobre el pilar (text_display del servidor, sin nada en el cliente). */
public final class Cartel {
	private static final String TAG = "fabisafio_cartel";

	private Cartel() {
	}

	public static Text texto(ServerWorld w, Misiones m) {
		MutableText t = Text.empty();
		boolean algo = false;
		Misiones.Mini mini = m.mini();
		if (mini != null) {
			t.append(Text.literal("MINI MISIÓN · MOMENTO CHAMIS").withColor(Misiones.COLOR_ROSA).formatted(Formatting.BOLD));
			if (mini.activa) {
				t.append(Text.literal("\nEntrega " + mini.cantidad + " ").append(Text.translatable(Misiones.item(mini.item).getTranslationKey())).formatted(Formatting.WHITE));
				t.append(Text.literal("\nPremio: ").append(Misiones.lista(mini.premios)).formatted(Formatting.GOLD));
			} else {
				t.append(Text.literal("\nCompletada por " + mini.ganador).formatted(Formatting.WHITE));
			}
			algo = true;
		}
		Misiones.Dia dia = m.dia();
		if (dia != null && dia.activa) {
			if (algo) {
				t.append("\n\n");
			}
			t.append(Text.literal("MISIÓN DEL DÍA").withColor(Misiones.COLOR_CIAN).formatted(Formatting.BOLD));
			MutableText que = Text.literal("\n").formatted(Formatting.WHITE);
			switch (dia.tipo == null ? "" : dia.tipo) {
				case "objeto" -> que.append("Presenta " + dia.cantidad + " ").append(Text.translatable(Misiones.item(dia.item).getTranslationKey()));
				case "armadura" -> que.append("Armadura completa de " + Misiones.nombreMaterial(dia.material));
				case "logro" -> {
					Identifier id = Identifier.tryParse(String.valueOf(dia.logro));
					AdvancementEntry a = id == null ? null : w.getServer().getAdvancementLoader().get(id);
					que.append("Logro: ").append(a == null ? Text.literal("?") : Misiones.tituloLogro(a));
				}
				default -> {
				}
			}
			t.append(que);
			t.append(Text.literal("\nPremio: ").append(Misiones.lista(dia.premios)).formatted(Formatting.GOLD));
			if (!dia.nombres.isEmpty()) {
				t.append(Text.literal("\nCompletada por " + dia.nombres.size()).formatted(Formatting.GRAY));
			}
			algo = true;
		}
		if (!algo) {
			t.append(Text.literal("Pilar de misiones").formatted(Formatting.GRAY));
		}
		return t;
	}

	private static NbtList floats(float... v) {
		NbtList l = new NbtList();
		for (float f : v) {
			l.add(NbtFloat.of(f));
		}
		return l;
	}

	private static Box caja(BlockPos base) {
		return new Box(base).expand(1.5, 5.0, 1.5);
	}

	public static void actualizar(ServerWorld w, BlockPos base, Misiones m) {
		String json = Text.Serialization.toJsonString(texto(w, m), w.getRegistryManager());
		String marca = TAG + "_h" + Integer.toHexString(json.hashCode());
		List<DisplayEntity.TextDisplayEntity> hay = w.getEntitiesByClass(DisplayEntity.TextDisplayEntity.class, caja(base), e -> e.getCommandTags().contains(TAG));
		if (hay.size() == 1 && hay.get(0).getCommandTags().contains(marca)) {
			return;
		}
		for (DisplayEntity.TextDisplayEntity e : hay) {
			e.discard();
		}
		NbtCompound t = new NbtCompound();
		t.putString("id", "minecraft:text_display");
		NbtList pos = new NbtList();
		pos.add(NbtDouble.of(base.getX() + 0.5));
		pos.add(NbtDouble.of(base.getY() + 2.35));
		pos.add(NbtDouble.of(base.getZ() + 0.5));
		t.put("Pos", pos);
		t.putString("text", json);
		t.putString("billboard", "center");
		t.putInt("background", 0);
		t.putByte("shadow", (byte) 1);
		t.putInt("line_width", 400);
		NbtList tags = new NbtList();
		tags.add(NbtString.of(TAG));
		tags.add(NbtString.of(marca));
		t.put("Tags", tags);
		NbtCompound tr = new NbtCompound();
		tr.put("translation", floats(0.0F, 0.0F, 0.0F));
		tr.put("scale", floats(1.1F, 1.1F, 1.1F));
		tr.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
		tr.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
		t.put("transformation", tr);
		Entity e = EntityType.loadEntityWithPassengers(t, w, x -> x);
		if (e != null) {
			w.spawnEntity(e);
		}
	}

	public static void quitar(ServerWorld w, BlockPos base) {
		for (DisplayEntity.TextDisplayEntity e : w.getEntitiesByClass(DisplayEntity.TextDisplayEntity.class, caja(base), x -> x.getCommandTags().contains(TAG))) {
			e.discard();
		}
	}
}
