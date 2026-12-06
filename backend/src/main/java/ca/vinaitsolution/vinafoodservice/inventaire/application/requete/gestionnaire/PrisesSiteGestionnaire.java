package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.PrisesSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

/** Prises d'inventaire d'un site (EF-32), de la plus récente à la plus ancienne. */
public class PrisesSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;

    public PrisesSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        this.contexte = contexte;
        this.lectures = lectures;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    public Page<PriseVue> traiter(PrisesSiteRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site(), PermissionInventaire.LIRE);
        return lectures.prises().prises(requete.locataire(), requete.site(), requete.pagination())
                .convertir(prise -> lectures.prise(requete.locataire(), prise));
    }
}
