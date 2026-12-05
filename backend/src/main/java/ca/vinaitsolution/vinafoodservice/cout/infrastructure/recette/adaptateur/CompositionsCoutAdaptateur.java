package ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Recettes actives vues du coût : la composition prévue de leur version active, publiée par le bottin. */
@Component
public class CompositionsCoutAdaptateur implements CompositionsCout {

    private final CompositionsRecettes compositions;

    public CompositionsCoutAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        return compositions.actives(locataire, typePlat.map(TypePlatId::valeur), pagination)
                .convertir(CompositionsCoutAdaptateur::composition);
    }

    static CompositionVue composition(CompositionRecetteVue recette) {
        return new CompositionVue(recette.id(), recette.nom(), recette.typePlatId(), recette.version(), recette.portionsBase(),
                recette.lignes().stream().map(ligne -> new CompositionVue.Ingredient(ligne.rang(), ligne.denreeId(), ligne.quantite(),
                        ligne.uniteId())).toList());
    }
}
