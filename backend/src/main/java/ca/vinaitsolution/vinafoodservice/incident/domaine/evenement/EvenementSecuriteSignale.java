package ca.vinaitsolution.vinafoodservice.incident.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/** Un événement de sécurité vient d'être détecté (ST-12 a, règle 3) : le signalement immédiat en découle. Types neutres. */
public record EvenementSecuriteSignale(LocataireId locataire, UUID evenement) implements EvenementDomaine {

    public EvenementSecuriteSignale {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(evenement, "evenement");
    }
}
