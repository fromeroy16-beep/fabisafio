package fabisafio.casa;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Memo Móvil, la casa rodante para 8 personas (9 bloques por segundo). La conduce el primero que se sube: W avanza hacia donde apunta la cámara,
 * Espacio sube, Ctrl baja, S frena y da marcha atrás, Shift sale. El movimiento lo calcula el cliente del
 * conductor (como en un bote). Por fuera está vacía: la puerta (lado derecho) lleva al interior.
 */
public class CasaRodanteEntity extends Entity {
	public static final int PLAZAS = 8;
	public static final double VEL_MAX = 0.45;
	public static final double VEL_ATRAS = 0.15;
	public static final double ACELERA = 0.02;
	public static final double FRENA = 0.03;
	public static final double VEL_VERTICAL = 0.25;
	public static final float GIRO = 3.5f;
	public static final double RADIO_RUEDA = 0.5;
	/** Altura del techo donde se camina (sobre el suelo de la entidad). */
	public static final double TECHO = 3.44;
	private static final float GRAD = (float) (Math.PI / 180.0);
	/** Altura de los ojos de un jugador de tamaño normal. */
	private static final double OJOS = 1.62;

	public static final int ADELANTE = 1, ATRAS = 2, SUBIR = 4, BAJAR = 8;

	/** Lo pone el cliente: teclas pulsadas y aviso de manejo. Vacío en el servidor dedicado. */
	public interface Cliente {
		int entrada();
		void aviso();
	}

	public static volatile Cliente CLIENTE;
	private static boolean avisado;

	/** Asientos (x a la izquierda, y, z al frente): chofer, copiloto y seis atrás junto a las ventanas. */
	private static final Vec3d[] ASIENTOS = {
		new Vec3d(0.55, 0.42, 3.05), new Vec3d(-0.55, 0.42, 3.05),
		new Vec3d(0.7, 0.42, 1.0), new Vec3d(0.7, 0.42, -0.5), new Vec3d(0.7, 0.42, -3.2),
		new Vec3d(-0.7, 0.42, 1.1), new Vec3d(-0.7, 0.42, -2.6), new Vec3d(-0.7, 0.42, -3.7),
	};

	private UUID casa;
	private double rapidez;
	private double velY;
	private int pasosLerp;
	private double lx, ly, lz;
	private float lyaw;

	/** Solo para dibujar (en el cliente): 0 = ruedas fuera, 1 = ruedas recogidas. */
	public float alas, alasAnt;
	public float rodado, rodadoAnt;

	public CasaRodanteEntity(EntityType<?> tipo, World mundo) {
		super(tipo, mundo);
		this.setNoGravity(true);
	}

	public UUID casa() {
		if (casa == null) {
			casa = UUID.randomUUID();
		}
		return casa;
	}

	void ponerCasa(UUID id) {
		casa = id;
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
		if (nbt.containsUuid("casa")) {
			casa = nbt.getUuid("casa");
		}
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
		nbt.putUuid("casa", casa());
	}

	// ------------------------------------------------------------------ movimiento

	@Override
	public void tick() {
		super.tick();
		Choques.anotar(this);
		tickLerp();
		if (isLogicalSideForUpdatingMovement()) {
			LivingEntity c = getControllingPassenger();
			if (c instanceof PlayerEntity p && getWorld().isClient) {
				controlado(p);
			} else {
				libre();
			}
			move(MovementType.SELF, getVelocity());
			if (horizontalCollision) {
				rapidez *= 0.6;
			}
			if (verticalCollision) {
				velY = 0;
			}
		} else {
			setVelocity(Vec3d.ZERO);
		}
		if (getWorld().isClient) {
			animar();
		} else if (age % 20 == 0) {
			anotarSalida();
		}
	}

	private void controlado(PlayerEntity p) {
		Cliente cl = CLIENTE;
		int in = cl != null ? cl.entrada() : 0;
		if (cl != null && !avisado) {
			avisado = true;
			cl.aviso();
		}
		float d = MathHelper.wrapDegrees(p.getYaw() - getYaw());
		setYaw(getYaw() + MathHelper.clamp(d, -GIRO, GIRO));
		boolean ad = (in & ADELANTE) != 0, at = (in & ATRAS) != 0;
		if (ad && !at) {
			rapidez = Math.min(VEL_MAX, rapidez + ACELERA);
		} else if (at && !ad) {
			rapidez = Math.max(-VEL_ATRAS, rapidez - FRENA);
		} else {
			rapidez = acercar(rapidez, 0, FRENA);
		}
		double objetivoY = ((in & SUBIR) != 0 ? VEL_VERTICAL : 0) - ((in & BAJAR) != 0 ? VEL_VERTICAL : 0);
		velY = acercar(velY, objetivoY, 0.04);
		if (getY() > getWorld().getTopY() - 6 && velY > 0) {
			velY = 0;
		}
		aplicarVelocidad();
	}

	/** Sin conductor: se detiene y baja despacio hasta el suelo. */
	private void libre() {
		rapidez = acercar(rapidez, 0, FRENA);
		velY = Math.max(velY - 0.02, -0.15);
		aplicarVelocidad();
	}

	private void aplicarVelocidad() {
		double rad = Math.toRadians(getYaw());
		setVelocity(-Math.sin(rad) * rapidez, velY, Math.cos(rad) * rapidez);
	}

	private static double acercar(double v, double objetivo, double paso) {
		if (v < objetivo) {
			return Math.min(objetivo, v + paso);
		}
		return Math.max(objetivo, v - paso);
	}

	@Override
	public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int pasos) {
		lx = x;
		ly = y;
		lz = z;
		lyaw = yaw;
		pasosLerp = 4;
	}

	private void tickLerp() {
		if (isLogicalSideForUpdatingMovement()) {
			pasosLerp = 0;
			updateTrackedPosition(getX(), getY(), getZ());
		}
		if (pasosLerp > 0) {
			double nx = getX() + (lx - getX()) / pasosLerp;
			double ny = getY() + (ly - getY()) / pasosLerp;
			double nz = getZ() + (lz - getZ()) / pasosLerp;
			float yaw = getYaw() + (float) MathHelper.wrapDegrees(lyaw - getYaw()) / pasosLerp;
			pasosLerp--;
			setPosition(nx, ny, nz);
			setRotation(yaw, getPitch());
		}
	}

	boolean sobreSuelo(double distancia) {
		return getWorld().getBlockCollisions(this, getBoundingBox().offset(0, -distancia, 0)).iterator().hasNext();
	}

	/** Solo cliente: ruedas recogidas en el aire y giro de ruedas según lo recorrido. */
	private void animar() {
		alasAnt = alas;
		alas = MathHelper.clamp(alas + (sobreSuelo(0.2) ? -0.12f : 0.12f), 0f, 1f);
		rodadoAnt = rodado;
		double rad = Math.toRadians(getYaw());
		double avance = (getX() - prevX) * -Math.sin(rad) + (getZ() - prevZ) * Math.cos(rad);
		rodado += (float) Math.toDegrees(avance / RADIO_RUEDA);
	}

	// ------------------------------------------------------------------ coordenadas propias

	/** De coordenadas de la casa (x izquierda, z frente) al mundo. */
	public Vec3d aMundo(double x, double y, double z) {
		return new Vec3d(x, y, z).rotateY(-getYaw() * GRAD).add(getX(), getY(), getZ());
	}

	/** Del mundo a coordenadas de la casa. */
	public Vec3d aLocal(double x, double y, double z) {
		return new Vec3d(x - getX(), y - getY(), z - getZ()).rotateY(getYaw() * GRAD);
	}

	/** Dónde aparece quien sale del interior: junto a la puerta, al otro lado o en el techo. */
	public Vec3d sitioSalida(Entity quien) {
		for (Vec3d l : new Vec3d[] {new Vec3d(-2.4, 0, -1.0), new Vec3d(2.4, 0, -1.0), new Vec3d(0, TECHO + 0.05, -1.5)}) {
			Vec3d pos = aMundo(l.x, l.y, l.z);
			Box caja = quien.getBoundingBox().offset(pos.subtract(quien.getPos()));
			if (getWorld().isSpaceEmpty(quien, caja)) {
				return pos;
			}
		}
		return aMundo(0, TECHO + 0.05, -1.5);
	}

	private void anotarSalida() {
		if (!(getWorld() instanceof ServerWorld sw)) {
			return;
		}
		CasasDatos d = CasasDatos.get(sw.getServer());
		Integer h = d.huecoSiExiste(casa());
		if (h != null) {
			Vec3d s = aMundo(-2.4, 0, -1.0);
			d.ponerSalida(h, new CasasDatos.Salida(getWorld().getRegistryKey().getValue().toString(), s.x, s.y, s.z, getYaw()));
		}
	}

	@Override
	public void remove(RemovalReason razon) {
		if (!getWorld().isClient) {
			anotarSalida();
		}
		super.remove(razon);
	}

	// ------------------------------------------------------------------ pasajeros

	@Override
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof PlayerEntity p ? p : null;
	}

	@Override
	protected boolean canAddPassenger(Entity pasajero) {
		return getPassengerList().size() < PLAZAS;
	}

	@Override
	protected void updatePassengerPosition(Entity pasajero, Entity.PositionUpdater poner) {
		int i = getPassengerList().indexOf(pasajero);
		if (i < 0) {
			return;
		}
		Vec3d o = ASIENTOS[Math.min(i, PLAZAS - 1)];
		// los roleplayers chicos se sientan más alto, con los ojos donde los tendría un jugador normal (para ver por los vidrios)
		double alza = pasajero instanceof PlayerEntity ? Math.max(0.0, OJOS - pasajero.getEyeHeight(pasajero.getPose())) : 0.0;
		Vec3d m = aMundo(o.x, o.y + alza, o.z);
		poner.accept(pasajero, m.x, m.y, m.z);
	}

	@Override
	public Vec3d updatePassengerForDismount(LivingEntity pasajero) {
		int i = Math.max(0, getPassengerList().indexOf(pasajero));
		Vec3d a = ASIENTOS[Math.min(i, PLAZAS - 1)];
		double lado = a.x >= 0 ? 1 : -1;
		for (double l : new double[] {lado, -lado}) {
			Vec3d pos = aMundo(l * 2.4, 0, a.z);
			Box caja = pasajero.getBoundingBox(pasajero.getPose()).offset(pos.subtract(pasajero.getPos()));
			if (getWorld().isSpaceEmpty(pasajero, caja)) {
				return pos;
			}
		}
		return super.updatePassengerForDismount(pasajero);
	}

	@Override
	protected void removePassenger(Entity pasajero) {
		super.removePassenger(pasajero);
		if (!getWorld().isClient && pasajero instanceof ServerPlayerEntity sp && !sobreSuelo(1.5)) {
			sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0, true, false));
		}
	}

	// ------------------------------------------------------------------ interacción

	/** ¿El clic fue en la puerta? (lado derecho, mitad trasera). hit es relativo a la posición de la casa. */
	private boolean enPuerta(Vec3d hit) {
		Vec3d l = hit.rotateY(getYaw() * GRAD);
		return l.x < -0.9 && l.z > -1.8 && l.z < -0.2 && l.y < 3.0;
	}

	@Override
	public ActionResult interactAt(PlayerEntity jugador, Vec3d hit, Hand mano) {
		if (jugador.shouldCancelInteraction() || jugador.hasVehicle() || !enPuerta(hit)) {
			return ActionResult.PASS;
		}
		if (!getWorld().isClient && jugador instanceof ServerPlayerEntity sp) {
			if (Permisos.puede(sp)) {
				Interior.entrar(sp, this);
			} else {
				sp.sendMessage(Text.literal("Solo roleplayers"), true);
			}
		}
		return ActionResult.SUCCESS;
	}

	@Override
	public ActionResult interact(PlayerEntity jugador, Hand mano) {
		if (jugador.shouldCancelInteraction()) {
			return ActionResult.PASS;
		}
		if (getWorld().isClient) {
			return ActionResult.SUCCESS;
		}
		if (jugador instanceof ServerPlayerEntity sp && !Permisos.puede(sp)) {
			sp.sendMessage(Text.literal("Solo roleplayers"), true);
			return ActionResult.FAIL;
		}
		return jugador.startRiding(this) ? ActionResult.CONSUME : ActionResult.PASS;
	}

	/** Un golpe de un roleplayer la guarda (si está vacía); nada más le hace daño salvo el vacío. */
	@Override
	public boolean damage(DamageSource fuente, float cantidad) {
		if (getWorld().isClient || isRemoved()) {
			return true;
		}
		if (fuente.isOf(DamageTypes.OUT_OF_WORLD)) {
			discard();
			return true;
		}
		if (fuente.getAttacker() instanceof ServerPlayerEntity p && !hasPassengers() && Permisos.puede(p)) {
			ItemStack s = CasaItem.con(casa());
			if (!p.giveItemStack(s)) {
				dropStack(s);
			}
			discard();
			return true;
		}
		return false;
	}

	@Override
	public boolean canHit() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isFireImmune() {
		return true;
	}

	@Override
	public ItemStack getPickBlockStack() {
		return ItemStack.EMPTY;
	}

	/** El modelo mide 10 bloques de largo; la caja de la entidad es la del medio. */
	@Override
	public Box getVisibilityBoundingBox() {
		return getBoundingBox().expand(4.0, 1.0, 4.0);
	}
}
