package ca.vinaitsolution.vinafoodservice.production.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Correction motivée d'une perte par une nouvelle écriture qui la remplace (registre en ajout seul, EF-46, EF-63). */
public record CorrigerPerteCommande(LocataireId locataire, PerteId perte, Rectification rectification, boolean confirmerDepassement,
                                    Acteur auteur) {

    /** Quantité rectifiée (zéro annule la perte), catégorie, cause et motif saisis. */
    public record Rectification(BigDecimal quantite, Optional<UUID> categorieId, Optional<UUID> causeId, String motif) {

        public Rectification {
            Objects.requireNonNull(categorieId, "categorieId");
            Objects.requireNonNull(causeId, "causeId");
        }
    }

    public CorrigerPerteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(perte, "perte");
        Objects.requireNonNull(rectification, "rectification");
        Objects.requireNonNull(auteur, "auteur");
    }
}
