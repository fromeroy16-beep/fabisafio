package fabisafio.limusina;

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
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Limusina para 8 personas. La conduce el primero que se sube: W avanza hacia donde apunta la cámara,
 * Espacio sube, Ctrl baja, S frena y da marcha atrás, Shift sale. El movimiento lo calcula el cliente del
 * conductor (como en un bote) y el servidor lo recibe por el paquete de movimiento del vehículo.
 */
public class LimusinaEntity extends Entity {
	public static final int PLAZAS = 8;
	/** Velocidad máxima: 0,3 bloques por tick = 6 bloques por segundo (caminar un poco rápido). */
	public static final double VEL_MAX = 0.3;
	public static final double VEL_ATRAS = 0.12;
	public static final double ACELERA = 0.02;
	public static final double FRENA = 0.03;
	public static final double VEL_VERTICAL = 0.2;
	/** Giro máximo hacia donde apunta la cámara, en grados por tick. */
	public static final float GIRO = 3.5f;
	public static final double RADIO_RUEDA = 0.5;

	public static final int ADELANTE = 1, ATRAS = 2, SUBIR = 4, BAJAR = 8;

	/** Lo pone el cliente: teclas pulsadas y aviso de manejo. Vacío en el servidor dedicado. */
	public interface Cliente {
		int entrada();
		void aviso();
	}

	public static volatile Cliente CLIENTE;
	private static boolean avisado;

	/** Asientos (x a la izquierda del coche, y, z al frente): conductor, copiloto y dos bancas de 3. */
	private static final Vec3d[] ASIENTOS = {
		new Vec3d(0.5, 0.25, 1.9), new Vec3d(-0.5, 0.25, 1.9),
		new Vec3d(0.62, 0.25, 0.0), new Vec3d(0.62, 0.25, -1.0), new Vec3d(0.62, 0.25, -2.0),
		new Vec3d(-0.62, 0.25, 0.0), new Vec3d(-0.62, 0.25, -1.0), new Vec3d(-0.62, 0.25, -2.0),
	};

	private double rapidez;
	private double velY;
	private int pasosLerp;
	private double lx, ly, lz;
	private float lyaw;

	/** Solo para dibujar (en el cliente): 0 = ruedas fuera, 1 = ruedas recogidas. */
	public float alas, alasAnt;
	public float rodado, rodadoAnt;

	public LimusinaEntity(EntityType<?> tipo, World mundo) {
		super(tipo, mundo);
		this.setNoGravity(true);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
	}

	// ------------------------------------------------------------------ movimiento

	@Override
	public void tick() {
		super.tick();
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
		if (getY() > getWorld().getTopY() - 4 && velY > 0) {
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

	private boolean sobreSuelo(double distancia) {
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
		Vec3d o = ASIENTOS[Math.min(i, PLAZAS - 1)].rotateY(-getYaw() * (float) (Math.PI / 180.0));
		poner.accept(pasajero, getX() + o.x, getY() + o.y, getZ() + o.z);
	}

	@Override
	public Vec3d updatePassengerForDismount(LivingEntity pasajero) {
		int i = Math.max(0, getPassengerList().indexOf(pasajero));
		double lado = ASIENTOS[Math.min(i, PLAZAS - 1)].x >= 0 ? 1 : -1;
		double z = ASIENTOS[Math.min(i, PLAZAS - 1)].z;
		for (double l : new double[] {lado, -lado}) {
			Vec3d pos = getPos().add(new Vec3d(l * 2.0, 0, z).rotateY(-getYaw() * (float) (Math.PI / 180.0)));
			Box caja = pasajero.getBoundingBox(pasajero.getPose()).offset(pos.subtract(pasajero.getPos()));
			if (getWorld().isSpaceEmpty(pasajero, caja)) {
				return pos;
			}
		}
		return super.updatePassengerForDismount(pasajero);
	}

	/** Si alguien se baja en el aire, cae despacio unos segundos. */
	@Override
	protected void removePassenger(Entity pasajero) {
		super.removePassenger(pasajero);
		if (!getWorld().isClient && pasajero instanceof ServerPlayerEntity sp && !sobreSuelo(1.5)) {
			sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0, true, false));
		}
	}

	// ------------------------------------------------------------------ interacción

	@Override
	public ActionResult interact(PlayerEntity jugador, Hand mano) {
		if (jugador.shouldCancelInteraction()) {
			return ActionResult.PASS;
		}
		if (getWorld().isClient) {
			return ActionResult.SUCCESS;
		}
		return jugador.startRiding(this) ? ActionResult.CONSUME : ActionResult.PASS;
	}

	/** Un golpe de jugador la recoge (si está vacía); nada más le hace daño salvo el vacío. */
	@Override
	public boolean damage(DamageSource fuente, float cantidad) {
		if (getWorld().isClient || isRemoved()) {
			return true;
		}
		if (fuente.isOf(DamageTypes.OUT_OF_WORLD)) {
			discard();
			return true;
		}
		if (fuente.getAttacker() instanceof PlayerEntity p && !hasPassengers()) {
			if (!p.isCreative()) {
				dropStack(new ItemStack(Limusina.ITEM));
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
		return new ItemStack(Limusina.ITEM);
	}

	/** El modelo mide 9,2 bloques de largo; la caja de colisión es más corta. */
	@Override
	public Box getVisibilityBoundingBox() {
		return getBoundingBox().expand(3.0, 0.5, 3.0);
	}
}
