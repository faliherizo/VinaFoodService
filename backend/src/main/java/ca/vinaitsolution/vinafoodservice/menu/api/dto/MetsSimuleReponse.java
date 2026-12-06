package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Portions d'un mets à la référence et au scénario ; nom {@code null} pour un mets sans version active. */
public record MetsSimuleReponse(UUID recetteId, String nom, BigDecimal reference, BigDecimal scenario) {
}
