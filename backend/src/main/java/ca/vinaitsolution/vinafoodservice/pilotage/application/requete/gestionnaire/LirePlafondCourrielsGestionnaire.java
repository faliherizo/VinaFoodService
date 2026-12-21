package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.PlafondCourrielsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PlafondCourrielsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.util.Objects;

/** Plafond quotidien des courriels d'avis du tenant, avec ses bornes (VF-59). */
public class LirePlafondCourrielsGestionnaire {

    private final CanauxCourrielAvisRepository canaux;

    public LirePlafondCourrielsGestionnaire(CanauxCourrielAvisRepository canaux) {
        this.canaux = Objects.requireNonNull(canaux, "canaux");
    }

    @LectureComposeeBornee(borne = "une ligne de paramètres du tenant")
    public PlafondCourrielsVue traiter(PlafondCourrielsRequete requete) {
        return new PlafondCourrielsVue(canaux.plafond(requete.locataire()).parJour(), PlafondCourrielsAvis.MINIMUM,
                PlafondCourrielsAvis.MAXIMUM);
    }
}
