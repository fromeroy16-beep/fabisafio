package fabisafio.angeles;

import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.sound.SoundEvent;
import net.minecraft.registry.Registries;

public final class ModSonidos {
   public static final SoundEvent SALVADO_EPICO = reg("salvado.epico");
   public static final SoundEvent SALVADO_LEYENDA = reg("salvado.leyenda");
   public static final SoundEvent MUERTE = reg("muerte");

   private ModSonidos() {
   }

   private static SoundEvent reg(String path) {
      Identifier id = Identifier.of("fabisafio_angeles", path);
      return (SoundEvent)Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
   }

   public static SoundEvent vanilla(String path) {
      return (SoundEvent)Registries.SOUND_EVENT.get(Identifier.of("minecraft", path));
   }

   public static void init() {
   }
}

