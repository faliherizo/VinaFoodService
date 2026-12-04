package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.ContingentLecture;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerContingentsRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;

import java.util.List;

/** Contingents du tenant par nom ; seules les cédules des sites de la portée de l'utilisatrice sont rendues (VF-07a, CA-5). */
public class ListerContingentsGestionnaire {

    private final ContingentLecture lecture;
    private final PorteeUtilisateur portee;

    public ListerContingentsGestionnaire(ContingentLecture lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<ContingentVue> traiter(ListerContingentsRequete requete) {
        return lecture.contingents(requete.locataire()).stream().map(contingent -> contingent.avecCedules(contingent.cedules()
                .stream().filter(cedule -> portee.autorise(PermissionPrevision.LIRE.code(), cedule.siteId().toString())).toList()))
                .toList();
    }
}
