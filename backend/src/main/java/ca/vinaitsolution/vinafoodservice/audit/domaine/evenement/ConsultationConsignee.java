package ca.vinaitsolution.vinafoodservice.audit.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Une consultation sensible vient d'être consignée (ST-12 a) : publiée après la consignation, pour la détection d'accès anormal.
 * Types neutres seulement ; jamais une valeur d'identifiant.
 */
public record ConsultationConsignee(LocataireId locataire, String acteur, String nature, UUID personne) implements EvenementDomaine {

    public ConsultationConsignee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(personne, "personne");
    }
}
