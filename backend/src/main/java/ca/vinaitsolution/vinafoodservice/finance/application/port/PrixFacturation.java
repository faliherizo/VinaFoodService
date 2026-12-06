package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Couche anticorruption vers la tarification (VF-21) : le prix de référence de chaque article d'un fournisseur pour un site à une date
 * — le prix convenu au contrat d'approvisionnement, sinon le prix de la liste en vigueur. Aucun type de la tarification ne traverse.
 */
public interface PrixFacturation {

    /** Fournisseur, site livré et jour de la livraison. */
    record Achat(FournisseurId fournisseur, SiteId site, LocalDate jour) {

        public Achat {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
        }
    }

    /** Prix de référence de chaque article qui en a un (au plus 500 articles) ; un article sans prix est absent. */
    Map<UUID, PrixReference> prix(LocataireId locataire, Achat achat, Set<UUID> articles);
}
