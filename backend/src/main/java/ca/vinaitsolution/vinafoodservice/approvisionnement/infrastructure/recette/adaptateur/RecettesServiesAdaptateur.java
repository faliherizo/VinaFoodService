package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RecettesServies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Recettes servies vues de l'approvisionnement : la composition prévue de leur version active, publiée par le bottin (lue par lots). */
@Component
public class RecettesServiesAdaptateur implements RecettesServies {

    private final CompositionsRecettes compositions;

    public RecettesServiesAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Map<RecetteId, CompositionRecette> compositions(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .map(RecettesServiesAdaptateur::composition).collect(Collectors.toMap(CompositionRecette::id, Function.identity()));
    }

    static CompositionRecette composition(CompositionRecetteVue recette) {
        return new CompositionRecette(new RecetteId(recette.id()), recette.nom(), recette.portionsBase(), recette.lignes().stream()
                .map(ligne -> new IngredientRecette(new DenreeId(ligne.denreeId()), ligne.quantite(), new UniteId(ligne.uniteId()))).toList());
    }
}
