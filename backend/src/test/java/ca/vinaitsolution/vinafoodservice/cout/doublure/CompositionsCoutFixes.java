package ca.vinaitsolution.vinafoodservice.cout.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Bottin fixe vu du coût : les compositions actives déclarées par l'essai, triées par nom puis identifiant, pour tout tenant. */
public final class CompositionsCoutFixes implements CompositionsCout {

    private final List<CompositionVue> compositions;

    public CompositionsCoutFixes(List<CompositionVue> compositions) {
        this.compositions = compositions.stream()
                .sorted(Comparator.comparing(CompositionVue::nom).thenComparing(CompositionVue::recetteId)).toList();
    }

    @Override
    public Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        List<CompositionVue> retenues = compositions.stream()
                .filter(composition -> typePlat.map(type -> type.valeur().equals(composition.typePlatId())).orElse(true)).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public List<CompositionVue> desRecettes(LocataireId locataire, Set<UUID> recettes) {
        return compositions.stream().filter(composition -> recettes.contains(composition.recetteId())).toList();
    }
}
