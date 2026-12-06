package ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : nom, type de plat et denrées de la composition
 * prévue de la version active (VF-19, ingrédients communs).
 */
@Component
public class CompositionsMenuAdaptateur implements CompositionsMenu {

    private final CompositionsRecettes compositions;

    public CompositionsMenuAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    @LectureComposeeBornee(borne = "les mets demandés : au plus 500 (cycle, candidats, surplus)")
    public Map<RecetteId, MetsComposeVue> composes(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toUnmodifiableMap(composition -> new RecetteId(composition.id()), CompositionsMenuAdaptateur::vue));
    }

    @Override
    @LectureComposeeBornee(borne = "au plus « maximum » (≤ 20) mets d'un type de plat")
    public List<MetsComposeVue> candidats(LocataireId locataire, TypePlatId typePlat, int maximum) {
        return compositions.actives(locataire, Optional.of(typePlat.valeur()), new Pagination(1, maximum)).elements().stream()
                .map(CompositionsMenuAdaptateur::vue).toList();
    }

    private static MetsComposeVue vue(CompositionRecetteVue composition) {
        return new MetsComposeVue(composition.id(), composition.nom(), composition.typePlatId(),
                composition.lignes().stream().map(LigneCompositionVue::denreeId).collect(Collectors.toSet()));
    }
}
