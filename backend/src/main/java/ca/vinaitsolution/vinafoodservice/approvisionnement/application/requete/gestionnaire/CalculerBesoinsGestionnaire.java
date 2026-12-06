package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.CalculerBesoinsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CalculDesBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BesoinsVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;

/**
 * Besoins expliqués d'un site de la portée de lecture (VF-09, EF-36) : menus approuvés × présences prévues − stock − en attente, par
 * denrée, sur 1 à 31 jours. Rien n'est enregistré.
 */
public class CalculerBesoinsGestionnaire {

    private final CalculDesBesoins calcul;
    private final SitesApprovisionnement sites;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public CalculerBesoinsGestionnaire(CalculDesBesoins calcul, SitesApprovisionnement sites, PorteeUtilisateur portee, Horloge horloge) {
        this.calcul = calcul;
        this.sites = sites;
        this.portee = portee;
        this.horloge = horloge;
    }

    @LectureComposeeBornee(borne = "1 à 31 jours de menus ; recettes des cycles approuvés (≤ 500 par cycle, lues par lots) ; denrées ≤ 6 000")
    public BesoinsVue traiter(CalculerBesoinsRequete requete) {
        if (!portee.autorise(PermissionApprovisionnement.LIRE.code(), requete.site().valeur().toString())
                || sites.site(requete.locataire(), requete.site()).isEmpty()) {
            throw new SiteIntrouvable();
        }
        PeriodeBesoins periode = new PeriodeBesoins(requete.du(), requete.au());
        return calcul.calculer(requete.locataire(), requete.site(), periode, horloge.aujourdhui());
    }
}
