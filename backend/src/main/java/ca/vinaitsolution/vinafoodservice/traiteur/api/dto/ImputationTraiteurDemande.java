package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Catégorie budgétaire du traiteur ({@code CONSOMMATION}, {@code ENGAGEMENT}, {@code AUCUNE}) et forfaits par personne (au plus 50,
 * un par type de service en vigueur, de 0 à 1 000, au cent ; absents : aucun forfait), ADR 0176.
 */
public record ImputationTraiteurDemande(String categorie, List<Forfait> forfaits) {

    /** Type de service et montant par personne. */
    public record Forfait(UUID typeTraiteurId, BigDecimal montantParPersonne) {
    }
}
