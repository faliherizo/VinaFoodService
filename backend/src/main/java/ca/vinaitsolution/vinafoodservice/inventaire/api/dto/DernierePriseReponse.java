package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Dernière prise terminée d'un site et la valeur de ses ajustements, au cent. */
public record DernierePriseReponse(UUID id, UUID periodiciteId, Instant termineeLe, BigDecimal ecartValeur) {
}
