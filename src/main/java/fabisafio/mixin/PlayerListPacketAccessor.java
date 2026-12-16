package fabisafio.mixin;

import java.util.List;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Para mandar una entrada de la lista del Tab con "listed" a mano (el dueño oculto). */
@Mixin(PlayerListS2CPacket.class)
public interface PlayerListPacketAccessor {
	@Mutable
	@Accessor("entries")
	void fabisafio$setEntries(List<PlayerListS2CPacket.Entry> entries);
}
