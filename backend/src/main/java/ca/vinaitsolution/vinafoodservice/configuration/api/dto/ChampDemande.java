package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/** Champ d'un formulaire : code, libellés, type, caractère obligatoire, contraintes selon le type. */
public record ChampDemande(String code, Map<String, String> libelles, String type, Boolean estObligatoire, Integer longueurMaximale,
                           BigDecimal minimum, BigDecimal maximum, UUID catalogueId) {
}
