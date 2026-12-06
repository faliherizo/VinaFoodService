package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.RechercherDenreesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;

import java.util.List;

/** Denrées actives dont le nom ou le code contient le texte (au moins deux caractères ; au plus 20 propositions). */
public class RechercherDenreesFinanceGestionnaire {

    public static final String TEXTE_INVALIDE = "finance.recherche.texte-invalide";
    static final int LONGUEUR_MIN = 2;
    static final int LONGUEUR_MAX = 100;

    private final ObjetsFinance objets;

    public RechercherDenreesFinanceGestionnaire(ObjetsFinance objets) {
        this.objets = objets;
    }

    @ReferentielBorne
    public List<ObjetFinanceVue> traiter(RechercherDenreesFinanceRequete requete) {
        String texte = requete.texte().map(String::strip).filter(saisi -> saisi.length() >= LONGUEUR_MIN && saisi.length() <= LONGUEUR_MAX)
                .orElseThrow(() -> ValidationEchouee.surLeChamp("texte", TEXTE_INVALIDE));
        return objets.rechercherDenrees(requete.locataire(), texte);
    }
}
