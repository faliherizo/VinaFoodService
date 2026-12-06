package ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : un mets est une recette ayant une version
 * active ; seuls son nom et son type de plat sont lus. La variante servie d'un gabarit n'est pas publiée (point ouvert de VF-08).
 */
@Component
public class MetsMenuAdaptateur implements MetsMenu {

    private final CompositionsRecettes compositions;

    public MetsMenuAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Page<MetsVue> mets(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        return compositions.actives(locataire, typePlat.map(TypePlatId::valeur), pagination)
                .convertir(MetsMenuAdaptateur::mets);
    }

    @Override
    public Map<RecetteId, MetsVue> actifs(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toUnmodifiableMap(composition -> new RecetteId(composition.id()), MetsMenuAdaptateur::mets));
    }

    private static MetsVue mets(CompositionRecetteVue composition) {
        return new MetsVue(composition.id(), composition.nom(), composition.typePlatId());
    }
}
