package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/** Champ d'une version de formulaire. */
public record ChampReponse(String code, Map<String, String> libelles, String type, boolean estObligatoire, Integer longueurMaximale,
                           BigDecimal minimum, BigDecimal maximum, UUID catalogueId) {
}
