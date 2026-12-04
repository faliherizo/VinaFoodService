package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerFacteursRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PeriodeConsultation;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.FacteurVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;

import java.util.List;

/** Facteurs d'un site de la portée de lecture qui chevauchent une période d'au plus 366 jours (VF-16, CA-4). */
public class ListerFacteursGestionnaire {

    static final int JOURS_MAXIMUM = 366;

    private final FacteurRepository facteurs;
    private final SiteLisible site;

    public ListerFacteursGestionnaire(FacteurRepository facteurs, SiteLisible site) {
        this.facteurs = facteurs;
        this.site = site;
    }

    @LectureComposeeBornee(borne = "période ≤ 366 jours ; facteurs bornés à 1 000 par tenant, plafond appliqué à la déclaration")
    public List<FacteurVue> traiter(ListerFacteursRequete requete) {
        site.verifier(requete.locataire(), requete.site());
        PeriodeConsultation.verifier(requete.du(), requete.au(), JOURS_MAXIMUM, PeriodeConsultation.FACTEURS_INVALIDE);
        return facteurs.duSite(requete.locataire(), requete.site(), requete.du(), requete.au()).stream()
                .map(ListerFacteursGestionnaire::vue).toList();
    }

    static FacteurVue vue(FacteurPrevision facteur) {
        return new FacteurVue(facteur.id().valeur(), facteur.site().valeur(), facteur.nature().nature().name(),
                facteur.nature().type().valeur(), new FacteurVue.Periode(facteur.portee().periode().du(),
                facteur.portee().periode().au()), facteur.effet().valeur(), facteur.description().valeur());
    }
}
