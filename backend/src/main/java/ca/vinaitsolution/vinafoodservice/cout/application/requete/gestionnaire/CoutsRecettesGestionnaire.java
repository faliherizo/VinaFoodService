package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;

/**
 * Coûts de revient des recettes actives à un site de la portée et à une date des prix (VF-06, CA-2 à CA-7) : une page de recettes,
 * leurs denrées, les offres des fournisseurs du site et les bornes du tenant sont lues une fois chacune, puis chaque recette est
 * chiffrée par le domaine.
 */
public class CoutsRecettesGestionnaire {

    private final ChiffrageDesRecettes chiffrage;
    private final ContexteLecture contexte;

    public CoutsRecettesGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        this.chiffrage = chiffrage;
        this.contexte = contexte;
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    public Page<CoutRecetteVue> traiter(CoutsRecettesRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        return chiffrage.chiffrerPage(requete, contexte.jour(requete.jour()));
    }
}
