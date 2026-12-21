package ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Objects;

/**
 * Courriels de résumé des avis à préparer (VF-59, ADR 0186) : un par personne qui a consenti, à l'adresse nominative de son compte,
 * dans sa langue. Ni alerte, ni site, ni type, ni nombre d'avis : le courriel mène à « Mes avis ». Types du JDK seulement.
 */
public record CourrielsAvisDemandes(LocataireId locataire, List<Envoi> envois) implements EvenementDomaine {

    /** Adresse et langue (étiquette BCP 47) d'un courriel. */
    public record Envoi(String adresse, String langue) {

        public Envoi {
            Objects.requireNonNull(adresse, "adresse");
            Objects.requireNonNull(langue, "langue");
        }

        /** Jamais l'adresse dans une trace. */
        @Override
        public String toString() {
            return "Envoi[adresse=***, langue=" + langue + "]";
        }
    }

    public CourrielsAvisDemandes {
        Objects.requireNonNull(locataire, "locataire");
        envois = List.copyOf(envois);
    }
}
