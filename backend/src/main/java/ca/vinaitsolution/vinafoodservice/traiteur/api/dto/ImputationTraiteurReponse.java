package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Paramètres d'imputation des services de traiteur du tenant (ADR 0176) : catégorie budgétaire ({@code CONSOMMATION},
 * {@code ENGAGEMENT}, {@code AUCUNE}), forfaits par personne de chaque type de service et version (ETag).
 */
public record ImputationTraiteurReponse(String categorie, List<Forfait> forfaits, long version) {

    /** Forfait par personne d'un type de service, au cent. */
    public record Forfait(UUID typeTraiteurId, BigDecimal montantParPersonne) {
    }
}
