package ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/**
 * Un avis de ce destinataire (sujet) vient d'être marqué lu (VF-77, ADR 0194) : son nombre d'avis non lus a baissé. Ni avis, ni
 * alerte, ni site.
 */
public record AvisAlerteLu(LocataireId locataire, String destinataire) implements EvenementDomaine {

    public AvisAlerteLu {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(destinataire, "destinataire");
    }
}
