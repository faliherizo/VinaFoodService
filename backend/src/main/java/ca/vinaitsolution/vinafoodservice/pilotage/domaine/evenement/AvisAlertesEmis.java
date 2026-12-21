package ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Set;

/**
 * Un passage d'émission a ajouté au moins un avis à ces destinataires (sujets) (VF-59, ADR 0186) : le courriel de résumé se prépare
 * après la validation de l'émission, hors de sa transaction. Ni alerte, ni site, ni type.
 */
public record AvisAlertesEmis(LocataireId locataire, Set<String> destinataires) implements EvenementDomaine {

    public AvisAlertesEmis {
        Objects.requireNonNull(locataire, "locataire");
        destinataires = Set.copyOf(destinataires);
    }
}
