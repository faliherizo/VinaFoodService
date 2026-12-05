package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.Chiffrage;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;

import java.time.LocalDate;
import java.util.List;

/**
 * Coûts de revient des recettes actives à un site de la portée et à une date des prix (VF-06, CA-2 à CA-7) : une page de recettes,
 * leurs denrées, les offres des fournisseurs du site et les bornes du tenant sont lues une fois chacune, puis chaque recette est
 * chiffrée par le domaine.
 */
public class CoutsRecettesGestionnaire {

    private final SourcesCout sources;
    private final CalculCoutRecette calcul;
    private final ContexteLecture contexte;
    private final ChiffrageDesRecettes chiffrage;

    public CoutsRecettesGestionnaire(SourcesCout sources, BornesLecture bornes, CalculCoutRecette calcul,
                                     ContexteLecture contexte) {
        this.sources = sources;
        this.calcul = calcul;
        this.contexte = contexte;
        this.chiffrage = new ChiffrageDesRecettes(sources, bornes, calcul);
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    public Page<CoutRecetteVue> traiter(CoutsRecettesRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        LocalDate jour = contexte.jour(requete.jour());
        List<FournisseurSiteVue> fournisseurs = sources.fournisseurs().fournisseurs(requete.locataire(), requete.site(), jour);
        Page<CompositionVue> page = sources.compositions().actives(requete.locataire(), requete.typePlat(), requete.pagination());
        Chiffrage prepare = chiffrage.preparer(requete.locataire(), page.elements(), fournisseurs, jour);
        return page.convertir(composition -> prepare.chiffrer(composition, calcul));
    }
}
