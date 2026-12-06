package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Mouvement du journal ; champs facultatifs {@code null} s'ils sont absents. */
public record MouvementReponse(UUID id, String nature, UUID denreeId, String nomDenree, BigDecimal quantite, UUID uniteId, BigDecimal coutUnitaire,
                               BigDecimal valeur, UUID motifId, String commentaire, OrigineReponse origine, String auteur, Instant survenuLe) {
}
