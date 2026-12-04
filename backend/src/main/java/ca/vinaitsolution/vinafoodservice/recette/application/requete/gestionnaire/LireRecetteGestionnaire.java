package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.Optional;

/** Fiche d'une recette et historique de ses versions (CA-12) ; vide si inconnue ou d'un autre tenant. */
public class LireRecetteGestionnaire {

    private final RecetteLecture lecture;
    private final PorteeRecette portee;

    public LireRecetteGestionnaire(RecetteLecture lecture, PorteeRecette portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<RecetteVue> traiter(LireRecetteRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        return lecture.recette(requete.locataire(), requete.recette());
    }
}
