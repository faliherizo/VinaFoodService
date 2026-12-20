package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Abonnements par rôle du tenant (VF-50). */
public record AbonnementsRolesRequete(LocataireId locataire) {

    public AbonnementsRolesRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
