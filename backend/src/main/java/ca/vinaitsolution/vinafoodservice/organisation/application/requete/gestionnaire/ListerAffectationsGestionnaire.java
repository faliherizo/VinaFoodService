package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerAffectationsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.PartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.util.List;

/**
 * Affectations d'un partenaire, les plus récentes d'abord, avec leur état au jour de l'horloge (VF-01b, CA-5) ; seules
 * celles des sites que l'utilisateur peut lire sont rendues (portée par site) ; un partenaire d'un autre tenant répond 404.
 */
public class ListerAffectationsGestionnaire {

    private final PartenaireLecture lecture;
    private final Horloge horloge;
    private final PorteeUtilisateur portee;

    public ListerAffectationsGestionnaire(PartenaireLecture lecture, Horloge horloge, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.horloge = horloge;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<AffectationVue> traiter(ListerAffectationsRequete requete) {
        lecture.partenaire(requete.locataire(), requete.partenaire()).orElseThrow(PartenaireIntrouvable::new);
        return lecture.affectations(requete.locataire(), requete.partenaire(), horloge.aujourdhui()).stream()
                .filter(affectation -> portee.autorise(PermissionOrganisation.LIRE.code(), affectation.installationId().toString()))
                .toList();
    }
}
