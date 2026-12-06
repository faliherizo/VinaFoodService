package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.production.application.port.DenreesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;

import java.util.List;

/** Denrées actives proposées pour une perte : au plus 20, sur un texte de 2 à 100 caractères. */
public class RechercherDenreesGestionnaire {

    static final String TEXTE_INVALIDE = "production.denree.texte-invalide";
    static final int MINIMUM = 2;
    static final int MAXIMUM = 100;

    private final DenreesProduction denrees;

    public RechercherDenreesGestionnaire(DenreesProduction denrees) {
        this.denrees = denrees;
    }

    @ReferentielBorne
    public List<DenreeProductionVue> traiter(RechercherDenreesRequete requete) {
        String texte = requete.texte() == null ? "" : requete.texte().strip();
        if (texte.length() < MINIMUM || texte.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("texte", TEXTE_INVALIDE);
        }
        return denrees.rechercher(requete.locataire(), texte);
    }
}
