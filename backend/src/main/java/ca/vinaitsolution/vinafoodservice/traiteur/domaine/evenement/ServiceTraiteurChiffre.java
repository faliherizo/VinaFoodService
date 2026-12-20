package ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Le coût de revient d'un service de traiteur servi est établi et doit être imputé au budget de son site (ADR 0176) : catégorie
 * choisie par le tenant ({@code CONSOMMATION} ou {@code ENGAGEMENT}), montant au cent dans la devise de tenue, référence lisible et
 * instant du service. Aucun renseignement sur le demandeur. Types du JDK seulement.
 */
public record ServiceTraiteurChiffre(LocataireId locataire, UUID demandeId, UUID siteId, Imputation imputation) implements EvenementDomaine {

    /** Catégorie, montant, référence et instant du service. */
    public record Imputation(String categorie, BigDecimal montant, String reference, Instant le) {

        public Imputation {
            Objects.requireNonNull(categorie, "categorie");
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(reference, "reference");
            Objects.requireNonNull(le, "le");
        }
    }

    public ServiceTraiteurChiffre {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeId, "demandeId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(imputation, "imputation");
    }
}
