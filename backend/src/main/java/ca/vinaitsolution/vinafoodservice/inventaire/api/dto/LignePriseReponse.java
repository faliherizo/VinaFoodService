package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Article d'une prise ; théorique, écart et pourcentage {@code null} s'ils ne sont pas révélés (comptage à l'aveugle). */
public record LignePriseReponse(UUID denreeId, String code, String nom, UUID unitePrincipaleId, List<UUID> unites, BigDecimal quantite, boolean aConfirmer,
                                BigDecimal theorique, BigDecimal ecart, BigDecimal ecartPourcentage) {
}
