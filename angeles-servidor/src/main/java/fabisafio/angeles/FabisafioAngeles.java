package fabisafio.angeles;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FabisafioAngeles implements ModInitializer {
   public static final Logger LOG = LoggerFactory.getLogger("fabisafio_angeles");

   public void onInitialize() {
      ModSonidos.init();
      Config.init();
      PayloadTypeRegistry.playS2C().register(EstadoPayload.ID, EstadoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(InfoPayload.ID, InfoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MaquinaPayload.ID, MaquinaPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(SalvadoPayload.ID, SalvadoPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(MuertePayload.ID, MuertePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(ObjetivoPayload.ID, ObjetivoPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(AccionPayload.ID, AccionPayload.CODEC);
      Fantasmas.init();
      ModoFantasma.init();
      Comandos.registrar();
      LOG.info("Fabisafio ángeles cargado ({} ángeles). Sistema {}.", Tipos.TODOS.size(), Config.activo ? "ACTIVADO" : "apagado (usa /angeles on)");
   }
}

