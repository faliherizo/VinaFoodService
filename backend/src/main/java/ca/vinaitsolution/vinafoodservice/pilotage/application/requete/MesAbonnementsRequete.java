package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Mon abonnement aux alertes et ce que je peux suivre (VF-50). */
public record MesAbonnementsRequete(LocataireId locataire, Acteur lecteur) {

    public MesAbonnementsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(lecteur, "lecteur");
    }
}
