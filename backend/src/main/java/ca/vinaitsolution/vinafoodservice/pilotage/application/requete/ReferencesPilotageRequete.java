package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Sites et axes ouverts à l'utilisateur pour les rapports (VF-24). */
public record ReferencesPilotageRequete(LocataireId locataire) {

    public ReferencesPilotageRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
