package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AvisNonLusRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AvisNonLusVue;

import java.util.Objects;

/**
 * Nombre de mes avis d'alertes non lus (VF-56, ADR 0184) : un seul compte, sans page ni nom de site, lu à chaque écran par l'en-tête.
 * Le destinataire est le sujet de la session, jamais un paramètre.
 */
public class AvisNonLusGestionnaire {

    private final AvisAlertesLecture avis;

    public AvisNonLusGestionnaire(AvisAlertesLecture avis) {
        this.avis = Objects.requireNonNull(avis, "avis");
    }

    @LectureComposeeBornee(borne = "un compte sur l'index des avis non lus")
    public AvisNonLusVue traiter(AvisNonLusRequete requete) {
        return new AvisNonLusVue(avis.nonLus(requete.locataire(), requete.lecteur().sujet()));
    }
}
