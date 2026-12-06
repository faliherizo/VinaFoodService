package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Valeur d'un indicateur à un site compté. */
public record ValeurSiteIndicateurReponse(UUID siteId, String nom, BigDecimal valeur) {
}
