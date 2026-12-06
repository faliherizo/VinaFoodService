package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Site de la portée et prestataire qui le sert au jour (nuls si aucun). */
public record SiteBudgetReponse(UUID id, String code, String nom, UUID prestataireId, String prestataireNom) {
}
