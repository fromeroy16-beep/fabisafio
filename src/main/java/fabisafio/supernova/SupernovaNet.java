package fabisafio.supernova;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

/** El estado de cada supernova viaja al cliente en este paquete (el cliente dibuja todo a partir de él). */
public final class SupernovaNet {
	private static boolean registrado;

	private SupernovaNet() {
	}

	public static void init() {
		if (!registrado) {
			registrado = true;
			PayloadTypeRegistry.playS2C().register(SyncMessage.TYPE, SyncMessage.CODEC);
		}
	}

	public static void broadcast(SupernovaEntity e, boolean quitar) {
		if (e.getWorld() instanceof ServerWorld sl) {
			SyncMessage m = SyncMessage.of(e, quitar);
			for (ServerPlayerEntity p : sl.getPlayers()) {
				ServerPlayNetworking.send(p, m);
			}
		}
	}

	public static void sendTo(ServerPlayerEntity p, SupernovaEntity e) {
		ServerPlayNetworking.send(p, SyncMessage.of(e, false));
	}

	public static final class SyncMessage implements CustomPayload {
		public static final CustomPayload.Id<SyncMessage> TYPE = new CustomPayload.Id<>(Identifier.of("fabisafio", "supernova_sync"));
		public static final PacketCodec<PacketByteBuf, SyncMessage> CODEC = PacketCodec.of(SyncMessage::encode, SyncMessage::decode);
		public final int id;
		public final String dim;
		public final double x;
		public final double y;
		public final double z;
		public final float maxRadius;
		public final int born;
		public final int detonated;
		public final int hold;
		public final boolean remove;

		public SyncMessage(int id, String dim, double x, double y, double z, float maxRadius, int born, int detonated, int hold, boolean remove) {
			this.id = id;
			this.dim = dim;
			this.x = x;
			this.y = y;
			this.z = z;
			this.maxRadius = maxRadius;
			this.born = born;
			this.detonated = detonated;
			this.hold = hold;
			this.remove = remove;
		}

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return TYPE;
		}

		static SyncMessage of(SupernovaEntity e, boolean quitar) {
			return new SyncMessage(e.getId(), e.getWorld().getRegistryKey().getValue().toString(), e.getX(), e.getY(), e.getZ(), e.getMaxRadius(),
				e.bornTick(), e.detonatedTick(), e.getHoldTicks(), quitar);
		}

		public SupernovaState toState() {
			return new SupernovaState(this.id, this.dim, this.x, this.y, this.z, this.maxRadius, this.born, this.detonated, this.hold);
		}

		static void encode(SyncMessage m, PacketByteBuf b) {
			b.writeInt(m.id);
			b.writeString(m.dim);
			b.writeDouble(m.x);
			b.writeDouble(m.y);
			b.writeDouble(m.z);
			b.writeFloat(m.maxRadius);
			b.writeInt(m.born);
			b.writeInt(m.detonated);
			b.writeInt(m.hold);
			b.writeBoolean(m.remove);
		}

		static SyncMessage decode(PacketByteBuf b) {
			return new SyncMessage(b.readInt(), b.readString(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readInt(), b.readInt(),
				b.readInt(), b.readBoolean());
		}
	}
}
