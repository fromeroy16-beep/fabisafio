package fabisafio.aldeano;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fabisafio.economia.CajeroServidor;
import fabisafio.economia.Cuenta;
import fabisafio.economia.Fabitas;
import fabisafio.economia.Pago;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * El Aldeano Fabisafío: sale de su bloque con la Llave de Cobre, comercia con fabitas (compra y venta) y a los operadores
 * les deja volverlo bloque para que salga con otra lista. Se dibuja en el cliente con la entidad de la vista.
 */
public class AldeanoEntity extends PathAwareEntity {
	private static final TrackedData<String> ACTIVADO = DataTracker.registerData(AldeanoEntity.class, TrackedDataHandlerRegistry.STRING);
	private static final TrackedData<String> APAGANDO = DataTracker.registerData(AldeanoEntity.class, TrackedDataHandlerRegistry.STRING);
	public static final int TICKS_APAGADO = 34;
	private static final double ALCANCE2 = 64.0;
	private static final long ESPERA_PANTALLA = 6000L;
	private int xp;
	private int listaId;
	private long inicioGasto;
	private final Map<String, Integer> gastados = new HashMap<>();
	/** Quién tiene la pantalla abierta (se queda quieto mirándolo) y desde cuándo. */
	private final Map<UUID, Long> clientes = new HashMap<>();

	public AldeanoEntity(EntityType<? extends PathAwareEntity> tipo, World nivel) {
		super(tipo, nivel);
		setPersistent();
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder datos) {
		super.initDataTracker(datos);
		datos.add(ACTIVADO, "-1000");
		datos.add(APAGANDO, "-1");
	}

	public long activadoEn() {
		try {
			return Long.parseLong(dataTracker.get(ACTIVADO));
		} catch (NumberFormatException e) {
			return -1000L;
		}
	}

	public long apagandoEn() {
		try {
			return Long.parseLong(dataTracker.get(APAGANDO));
		} catch (NumberFormatException e) {
			return -1L;
		}
	}

	public boolean estaApagando() {
		return apagandoEn() >= 0L;
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new QuietoAlComerciar());
		goalSelector.add(2, new WanderAroundGoal(this, 0.6));
		goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
		goalSelector.add(4, new LookAroundGoal(this));
	}

	/** El jugador que tiene la pantalla abierta, si hay alguno cerca. */
	@Nullable
	private ServerPlayerEntity cliente() {
		if (clientes.isEmpty() || !(getWorld() instanceof ServerWorld sw)) {
			return null;
		}
		ServerPlayerEntity ganador = null;
		Iterator<Map.Entry<UUID, Long>> it = clientes.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Long> e = it.next();
			ServerPlayerEntity p = sw.getServer().getPlayerManager().getPlayer(e.getKey());
			if (p == null || p.isRemoved() || p.squaredDistanceTo(this) > ALCANCE2 * 2.0 || sw.getTime() - e.getValue() > ESPERA_PANTALLA) {
				it.remove();
			} else if (ganador == null) {
				ganador = p;
			}
		}
		return ganador;
	}

	/** Lo que hace aparecer al aldeano: el bloque se vuelve entidad en el mismo sitio y mirando hacia el mismo lado. */
	public static boolean activar(ServerPlayerEntity jugador, BlockPos pos, Direction mira) {
		ServerWorld nivel = jugador.getServerWorld();
		AldeanoEntity a = Aldeano.ENTIDAD.create(nivel);
		if (a == null) {
			return false;
		}
		float giro = mira.asRotation();
		a.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, giro, 0.0F);
		a.setBodyYaw(giro);
		a.setHeadYaw(giro);
		int anterior = nivel.getBlockEntity(pos) instanceof AldeanoBE be ? be.listaAnterior : 0;
		a.listaId = ArchivoAldeano.get().sortear(anterior, nivel.getRandom()::nextInt);
		a.dataTracker.set(ACTIVADO, Long.toString(nivel.getTime()));
		BlockState previo = nivel.getBlockState(pos);
		nivel.removeBlock(pos, false);
		if (!nivel.spawnEntity(a)) {
			nivel.setBlockState(pos, previo);
			if (nivel.getBlockEntity(pos) instanceof AldeanoBE be) {
				be.listaAnterior = anterior;
				be.markDirty();
			}
			return false;
		}
		nivel.playSound(null, pos, Aldeano.SONIDO_ACTIVAR, SoundCategory.NEUTRAL, 1.0F, 1.0F);
		return true;
	}

	@Nullable
	private BlockPos buscarHueco() {
		BlockPos base = getBlockPos();
		for (int dy = 0; dy <= 3; dy++) {
			BlockPos arriba = base.up(dy);
			for (BlockPos p : new BlockPos[] {arriba, arriba.north(), arriba.south(), arriba.east(), arriba.west()}) {
				if (hueco(p)) {
					return p;
				}
			}
		}
		return null;
	}

	private boolean hueco(BlockPos p) {
		BlockState s = getWorld().getBlockState(p);
		return s.isReplaceable() && s.getFluidState().isEmpty();
	}

	private boolean empezarApagado() {
		BlockPos p = buscarHueco();
		if (p == null) {
			return false;
		}
		float giro = Direction.fromRotation(bodyYaw).asRotation();
		setAiDisabled(true);
		setNoGravity(true);
		getNavigation().stop();
		setVelocity(0.0, 0.0, 0.0);
		requestTeleport(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		setYaw(giro);
		setPitch(0.0F);
		setBodyYaw(giro);
		setHeadYaw(giro);
		dataTracker.set(APAGANDO, Long.toString(getWorld().getTime()));
		return true;
	}

	private void terminarApagado() {
		ServerWorld nivel = (ServerWorld) getWorld();
		BlockPos p = hueco(getBlockPos()) ? getBlockPos() : buscarHueco();
		if (p == null) {
			dropItem(Aldeano.ITEM);
		} else {
			Direction mira = Direction.fromRotation(bodyYaw);
			nivel.setBlockState(p, Aldeano.BLOQUE.getDefaultState().with(AldeanoBloque.FACING, mira));
			if (nivel.getBlockEntity(p) instanceof AldeanoBE be) {
				be.listaAnterior = listaId;
				be.markDirty();
			}
		}
		discard();
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && isAlive() && estaApagando() && getWorld().getTime() - apagandoEn() >= TICKS_APAGADO) {
			terminarApagado();
		}
	}

	@Override
	public boolean isPushable() {
		return !estaApagando() && super.isPushable();
	}

	@Override
	protected ActionResult interactMob(PlayerEntity jugador, Hand mano) {
		if (!isAlive()) {
			return super.interactMob(jugador, mano);
		}
		if (estaApagando()) {
			return ActionResult.success(getWorld().isClient);
		}
		if (jugador instanceof ServerPlayerEntity sp) {
			clientes.put(sp.getUuid(), getWorld().getTime());
			enviar(sp, true);
		}
		return ActionResult.success(getWorld().isClient);
	}

	public List<ConfigAldeano.Trato> tratos() {
		ConfigAldeano c = ArchivoAldeano.get();
		ConfigAldeano.Lista l = c.lista(listaId);
		if (l == null || l.tratos.isEmpty()) {
			listaId = c.sortear(0, getRandom()::nextInt);
			l = c.lista(listaId);
		}
		return l.tratos;
	}

	public int nivelAldeano() {
		return ConfigAldeano.nivelDe(xp);
	}

	public int gastado(ConfigAldeano.Trato t) {
		return gastados.getOrDefault(t.clave(), 0);
	}

	/** Lo que ve el jugador: nivel, progreso y cada trato con cuánto le queda. */
	public String estado(ServerPlayerEntity p, String aviso) {
		JsonObject o = new JsonObject();
		if (!aviso.isEmpty()) {
			o.addProperty("aviso", aviso);
		}
		o.addProperty("nivel", nivelAldeano());
		o.addProperty("progreso", ConfigAldeano.progreso(xp));
		o.addProperty("op", p.hasPermissionLevel(2));
		o.addProperty("pRecarga", ArchivoAldeano.get().precioRecarga);
		o.addProperty("pBloque", ArchivoAldeano.get().precioBloque);
		JsonArray ts = new JsonArray();
		for (ConfigAldeano.Trato t : tratos()) {
			JsonObject j = new JsonObject();
			j.addProperty("tipo", t.tipo);
			j.addProperty("item", t.item);
			j.addProperty("n", t.cantidad);
			j.addProperty("precio", t.precio);
			j.addProperty("nivel", t.nivel);
			j.addProperty("quedan", Math.max(0, t.usos - gastado(t)));
			j.addProperty("usos", t.usos);
			ts.add(j);
		}
		o.add("tratos", ts);
		return o.toString();
	}

	private void enviar(ServerPlayerEntity p, boolean abrir) {
		enviar(p, abrir, "");
	}

	private void enviar(ServerPlayerEntity p, boolean abrir, String aviso) {
		if (ServerPlayNetworking.canSend(p, AldeanoRed.EstadoS2C.ID)) {
			ServerPlayNetworking.send(p, new AldeanoRed.EstadoS2C(getId(), abrir, estado(p, aviso)));
		}
	}

	private void refrescar() {
		if (cliente() == null || !(getWorld() instanceof ServerWorld sw)) {
			return;
		}
		for (UUID id : List.copyOf(clientes.keySet())) {
			ServerPlayerEntity p = sw.getServer().getPlayerManager().getPlayer(id);
			if (p != null) {
				enviar(p, false);
			}
		}
	}

	/** El aviso va dentro del estado para que se vea sobre la pantalla abierta. */
	private void aviso(ServerPlayerEntity p, String texto) {
		enviar(p, false, texto);
	}

	/** Lo que pide la pantalla: "tratar:N", "regenerar" o "cerrar". Todo se valida acá. */
	public void accion(ServerPlayerEntity p, String accion) {
		if (!isAlive() || estaApagando() || p.squaredDistanceTo(this) > ALCANCE2) {
			return;
		}
		if (accion.equals("cerrar")) {
			clientes.remove(p.getUuid());
		} else if (accion.equals("regenerar")) {
			regenerar(p);
		} else if (accion.equals("recargar")) {
			recargar(p);
		} else if (accion.startsWith("tratar:")) {
			try {
				tratar(p, Integer.parseInt(accion.substring(7)));
			} catch (NumberFormatException e) {
				// ignorar
			}
		}
	}

	/** Cobra al jugador con monedas en la mano o con su cuenta, igual que un trato. Falso (y avisa) si no le alcanza. */
	private boolean cobrar(ServerPlayerEntity p, long precio) {
		if (precio <= 0L) {
			return true;
		}
		if (Pago.monedaEnMano(p)) {
			if (Pago.enInventario(p) < precio) {
				aviso(p, "No te alcanzan las fabitas");
				return false;
			}
			Pago.cobrar(p, precio);
		} else {
			if (Cuenta.saldo(p) < precio) {
				aviso(p, "No te alcanzan las fabitas");
				return false;
			}
			Cuenta.restar(p, precio);
		}
		p.playerScreenHandler.sendContentUpdates();
		return true;
	}

	/** Cualquiera paga para que el aldeano reponga ya todos los usos, sin esperar el tiempo normal. */
	private void recargar(ServerPlayerEntity p) {
		if (gastados.isEmpty()) {
			aviso(p, "No hace falta recargar");
			return;
		}
		if (!cobrar(p, ArchivoAldeano.get().precioRecarga)) {
			return;
		}
		gastados.clear();
		playSound(Aldeano.SONIDO_VOZ, 1.0F, 1.0F);
		refrescar();
	}

	/** Solo operadores: el aldeano vuelve a ser bloque y al activarlo otra vez sale con otra lista. Cuesta fabitas. */
	private void regenerar(ServerPlayerEntity p) {
		if (!p.hasPermissionLevel(2)) {
			return;
		}
		long precio = ArchivoAldeano.get().precioBloque;
		long tengo = Pago.monedaEnMano(p) ? Pago.enInventario(p) : Cuenta.saldo(p);
		if (precio > 0L && tengo < precio) {
			aviso(p, "No te alcanzan las fabitas");
			return;
		}
		if (!empezarApagado()) {
			aviso(p, "No hay espacio para que vuelva a ser bloque");
			return;
		}
		cobrar(p, precio);
		for (UUID id : List.copyOf(clientes.keySet())) {
			ServerPlayerEntity c = p.getServer().getPlayerManager().getPlayer(id);
			if (c != null && ServerPlayNetworking.canSend(c, AldeanoRed.EstadoS2C.ID)) {
				ServerPlayNetworking.send(c, new AldeanoRed.EstadoS2C(getId(), false, "{\"cerrar\":true}"));
			}
		}
		clientes.clear();
	}

	private void tratar(ServerPlayerEntity p, int indice) {
		List<ConfigAldeano.Trato> ts = tratos();
		if (indice < 0 || indice >= ts.size()) {
			return;
		}
		ConfigAldeano.Trato t = ts.get(indice);
		Item item = ConfigAldeano.item(t.item);
		if (item == null) {
			return;
		}
		if (t.nivel > nivelAldeano()) {
			aviso(p, "Todavía no ofrece ese trato: sube de nivel comerciando");
			return;
		}
		if (gastado(t) >= t.usos) {
			aviso(p, "Ese trato está agotado por ahora");
			return;
		}
		boolean monedas = Pago.monedaEnMano(p);
		long precio = t.precio;
		if (t.esCompra()) {
			long tengo = monedas ? Pago.enInventario(p) : Cuenta.saldo(p);
			if (tengo < precio) {
				aviso(p, "No te alcanzan las fabitas");
				return;
			}
			if (monedas) {
				Pago.cobrar(p, precio);
			} else {
				Cuenta.restar(p, precio);
			}
			entregar(p, item, t.cantidad);
		} else {
			if (CajeroServidor.contar(p, item) < t.cantidad) {
				aviso(p, "Te faltan objetos para ese trato");
				return;
			}
			if (!monedas && Cuenta.saldo(p) + precio > Fabitas.MAXIMO) {
				aviso(p, "Tu saldo llegaría al tope");
				return;
			}
			CajeroServidor.quitar(p, item, t.cantidad);
			if (monedas) {
				Pago.dar(p, precio);
			} else {
				Cuenta.sumar(p, precio);
			}
		}
		comerciado(t);
		p.playerScreenHandler.sendContentUpdates();
		refrescar();
	}

	/** Entrega los objetos respetando el tope de cada pila; lo que no cabe en el inventario cae al suelo. */
	private static void entregar(ServerPlayerEntity p, Item item, int cantidad) {
		int resto = cantidad;
		int tope = Math.max(1, item.getMaxCount());
		while (resto > 0) {
			int c = Math.min(resto, tope);
			ItemStack pila = new ItemStack(item, c);
			p.getInventory().insertStack(pila);
			if (!pila.isEmpty()) {
				p.dropItem(pila, false);
			}
			resto -= c;
		}
	}

	private void comerciado(ConfigAldeano.Trato t) {
		if (gastados.isEmpty()) {
			inicioGasto = getWorld().getTime();
		}
		gastados.merge(t.clave(), 1, Integer::sum);
		xp = Math.min(ConfigAldeano.UMBRAL[ConfigAldeano.UMBRAL.length - 1], xp + t.xp());
		playSound(Aldeano.SONIDO_VOZ, 1.0F, 1.0F);
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		if (!gastados.isEmpty() && getWorld().getTime() - inicioGasto >= ArchivoAldeano.get().reposicion) {
			gastados.clear();
			refrescar();
		}
	}

	@Override
	public boolean damage(DamageSource fuente, float cantidad) {
		if (estaApagando() && !fuente.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		return super.damage(fuente, cantidad);
	}

	@Override
	public boolean shouldDropXp() {
		return false;
	}

	@Override
	public boolean canImmediatelyDespawn(double distancia) {
		return false;
	}

	@Nullable
	@Override
	protected SoundEvent getAmbientSound() {
		return estaApagando() ? null : Aldeano.SONIDO_VOZ;
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return 20;
	}

	@Override
	public float getSoundPitch() {
		return 1.0F;
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound t) {
		super.writeCustomDataToNbt(t);
		t.putInt("XpAldeano", xp);
		t.putInt("ListaAldeano", listaId);
		t.putLong("InicioGasto", inicioGasto);
		if (estaApagando()) {
			t.putLong("ApagandoAldeano", apagandoEn());
		}
		NbtList g = new NbtList();
		gastados.forEach((k, v) -> {
			NbtCompound c = new NbtCompound();
			c.putString("t", k);
			c.putInt("n", v);
			g.add(c);
		});
		t.put("Gastados", g);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound t) {
		super.readCustomDataFromNbt(t);
		xp = t.getInt("XpAldeano");
		listaId = t.getInt("ListaAldeano");
		inicioGasto = t.getLong("InicioGasto");
		dataTracker.set(APAGANDO, t.contains("ApagandoAldeano") ? Long.toString(t.getLong("ApagandoAldeano")) : "-1");
		gastados.clear();
		for (NbtElement x : t.getList("Gastados", NbtElement.COMPOUND_TYPE)) {
			NbtCompound c = (NbtCompound) x;
			gastados.put(c.getString("t"), c.getInt("n"));
		}
	}

	/** Mientras alguien comercia se queda quieto y lo mira. */
	private final class QuietoAlComerciar extends Goal {
		QuietoAlComerciar() {
			setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK, Goal.Control.JUMP));
		}

		@Override
		public boolean canStart() {
			return cliente() != null;
		}

		@Override
		public void tick() {
			getNavigation().stop();
			ServerPlayerEntity p = cliente();
			if (p != null) {
				getLookControl().lookAt(p);
			}
		}
	}
}
