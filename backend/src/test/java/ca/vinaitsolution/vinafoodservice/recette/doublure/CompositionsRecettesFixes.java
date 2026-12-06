package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Bottin publié fixe (doublure de {@link CompositionsRecettes}) : les compositions actives déclarées par l'essai, triées par nom
 * normalisé puis identifiant, pour tout tenant ; compte les lectures par identifiants.
 */
public final class CompositionsRecettesFixes implements CompositionsRecettes {

    private final List<CompositionRecetteVue> compositions;
    private final List<Set<UUID>> lecturesParIdentifiants = new ArrayList<>();

    public CompositionsRecettesFixes(List<CompositionRecetteVue> compositions) {
        this.compositions = compositions.stream().sorted(Comparator.comparing((CompositionRecetteVue composition) ->
                composition.nom().toLowerCase(Locale.ROOT)).thenComparing(CompositionRecetteVue::id)).toList();
    }

    @Override
    public Page<CompositionRecetteVue> actives(LocataireId locataire, Optional<UUID> typePlat, Pagination pagination) {
        List<CompositionRecetteVue> retenues = compositions.stream()
                .filter(composition -> typePlat.map(type -> type.equals(composition.typePlatId())).orElse(true)).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public List<CompositionRecetteVue> desRecettes(LocataireId locataire, Set<UUID> recettes) {
        lecturesParIdentifiants.add(Set.copyOf(recettes));
        return compositions.stream().filter(composition -> recettes.contains(composition.id())).toList();
    }

    /** Identifiants demandés à chaque lecture par identifiants, dans l'ordre des appels. */
    public List<Set<UUID>> lecturesParIdentifiants() {
        return List.copyOf(lecturesParIdentifiants);
    }
}
