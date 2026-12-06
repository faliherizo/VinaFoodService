package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DenreesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.RechercherDenreesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;

import java.util.List;

/** Denrées actives proposables : au plus 20, sur un texte de 2 à 100 caractères. */
public class RechercherDenreesTraiteurGestionnaire {

    static final String TEXTE_INVALIDE = "traiteur.denree.texte-invalide";
    static final int MINIMUM = 2;
    static final int MAXIMUM = 100;

    private final DenreesTraiteur denrees;

    public RechercherDenreesTraiteurGestionnaire(DenreesTraiteur denrees) {
        this.denrees = denrees;
    }

    @ReferentielBorne
    public List<DenreeTraiteurVue> traiter(RechercherDenreesTraiteurRequete requete) {
        String texte = requete.texte() == null ? "" : requete.texte().strip();
        if (texte.length() < MINIMUM || texte.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("texte", TEXTE_INVALIDE);
        }
        return denrees.rechercher(requete.locataire(), texte);
    }
}
