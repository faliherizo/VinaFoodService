package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

import java.util.List;

/** Denrées actives proposées pour un ingrédient (CA-15) : texte de 2 à 60 caractères, sans caractère de contrôle. */
public class RechercherDenreesGestionnaire {

    static final String RECHERCHE_INVALIDE = "recette.recherche.invalide";
    private static final int MINIMUM = 2;
    private static final int MAXIMUM = 60;

    private final DenreesRecette denrees;
    private final PorteeRecette portee;

    public RechercherDenreesGestionnaire(DenreesRecette denrees, PorteeRecette portee) {
        this.denrees = denrees;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<DenreeIngredientVue> traiter(RechercherDenreesRequete requete) {
        if (!portee.estOuverte(PermissionRecette.PROPOSER)) {
            throw new RecetteHorsPortee();
        }
        String texte = requete.recherche() == null ? "" : requete.recherche().strip();
        if (texte.length() < MINIMUM || texte.length() > MAXIMUM || texte.chars().anyMatch(Character::isISOControl)) {
            throw ValidationEchouee.surLeChamp("recherche", RECHERCHE_INVALIDE);
        }
        return denrees.rechercher(requete.locataire(), texte);
    }
}
