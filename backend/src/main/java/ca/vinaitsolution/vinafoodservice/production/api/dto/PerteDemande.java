package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Perte d'un mets (en portions) ou d'une denrée (dans son unité principale), sa catégorie et sa cause ; repas, lieu et commentaire
 * facultatifs ; {@code confirmerDepassement} confirme une perte supérieure à la production enregistrée (EF-63).
 */
public record PerteDemande(UUID siteId, LocalDate jour, UUID typeRepasId, ObjetPerteDemande objet, BigDecimal quantite, UUID categorieId,
                           UUID causeId, UUID lieuId, String commentaire, Boolean confirmerDepassement) {

    /** {@code METS} ou {@code DENREE}, et son identifiant. */
    public record ObjetPerteDemande(String nature, UUID id) {
    }
}
