package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsSelectionRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;

import java.util.List;

/**
 * Coûts des recettes d'une page du bottin à un site de la portée (VF-88, EF-08) : une lecture groupée — compositions actives, denrées,
 * offres des fournisseurs du site, bornes et devise lues une fois pour toutes —, jamais une requête par recette. Une recette sans
 * version active, inconnue ou d'un autre tenant est absente.
 */
public class CoutsSelectionGestionnaire {

    private final ChiffrageDesRecettes chiffrage;
    private final ContexteLecture contexte;

    public CoutsSelectionGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        this.chiffrage = chiffrage;
        this.contexte = contexte;
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    @LectureComposeeBornee(borne = "≤ 100 recettes nommées (une page du bottin), ≤ 6 000 denrées, fournisseurs du site ≤ 200")
    public List<CoutRecetteVue> traiter(CoutsSelectionRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        return chiffrage.chiffrer(requete.locataire(), requete.site(), contexte.jour(requete.jour()), requete.recettes());
    }
}
