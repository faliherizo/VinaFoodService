package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Paramètres des alertes du tenant (EF-47). */
public record LireParametresAlertesRequete(LocataireId locataire) {

    public LireParametresAlertesRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
