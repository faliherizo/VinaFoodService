package ca.vinaitsolution.vinafoodservice.cout.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteDemandeeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Bottin fixe vu du coût : les compositions déclarées par l'essai, triées par nom puis identifiant, pour tout tenant. Une variante
 * remplace la denrée d'un rang par un substitut déclaré (denrée → sa quantité), comme le bottin ; un autre choix est refusé avec le
 * code du bottin. Compte les lectures par identifiants.
 */
public final class CompositionsCoutFixes implements CompositionsCout {

    static final String NON_PREVUE = "recette.substitution.non-prevue";
    static final String RANG_INVALIDE = "recette.substitution.rang-invalide";

    private final List<CompositionVue> compositions;
    private final Map<UUID, BigDecimal> substituts;
    private final List<Set<UUID>> lecturesParIdentifiants = new ArrayList<>();

    public CompositionsCoutFixes(List<CompositionVue> compositions) {
        this(compositions, Map.of());
    }

    public CompositionsCoutFixes(List<CompositionVue> compositions, Map<UUID, BigDecimal> substituts) {
        this.compositions = compositions.stream()
                .sorted(Comparator.comparing(CompositionVue::nom).thenComparing(CompositionVue::recetteId)).toList();
        this.substituts = Map.copyOf(substituts);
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
        lecturesParIdentifiants.add(Set.copyOf(recettes));
        return compositions.stream().filter(composition -> recettes.contains(composition.recetteId())).toList();
    }

    @Override
    public Optional<CompositionVue> variante(LocataireId locataire, Variante variante) {
        return compositions.stream().filter(composition -> composition.recetteId().equals(variante.recette())
                && composition.version() == variante.numero()).findFirst().map(composition -> substituer(composition, variante.choix()));
    }

    @Override
    public List<VarianteServieLueVue> variantesServies(LocataireId locataire, List<VarianteDemandeeVue> variantes) {
        return variantes.stream().map(this::servie).toList();
    }

    /** La composition fixe tient lieu de version active ; un choix non déclaré n'est pas prévu, comme le bottin. */
    private VarianteServieLueVue servie(VarianteDemandeeVue variante) {
        Optional<CompositionVue> active = compositions.stream().filter(composition -> composition.recetteId().equals(variante.recette()))
                .findFirst();
        if (active.isEmpty()) {
            return new VarianteServieLueVue(variante, VarianteServieLueVue.Etat.SANS_VERSION_ACTIVE, Optional.empty());
        }
        try {
            return new VarianteServieLueVue(variante, VarianteServieLueVue.Etat.APPLICABLE,
                    Optional.of(substituer(active.get(), variante.choix())));
        } catch (ValidationEchouee nonPrevue) {
            return new VarianteServieLueVue(variante, VarianteServieLueVue.Etat.NON_PREVUE, Optional.empty());
        }
    }

    /** Identifiants demandés à chaque lecture par identifiants, dans l'ordre des appels. */
    public List<Set<UUID>> lecturesParIdentifiants() {
        return List.copyOf(lecturesParIdentifiants);
    }

    private CompositionVue substituer(CompositionVue composition, Map<Integer, UUID> choix) {
        if (choix.keySet().stream().anyMatch(rang -> rang > composition.ingredients().size())) {
            throw ValidationEchouee.surLeChamp("substitution", RANG_INVALIDE);
        }
        return new CompositionVue(composition.recetteId(), composition.nom(), composition.typePlatId(), composition.version(),
                composition.portionsBase(), composition.ingredients().stream().map(ingredient -> Optional.ofNullable(choix.get(ingredient.rang()))
                        .map(denree -> ligne(ingredient, denree)).orElse(ingredient)).toList());
    }

    private CompositionVue.Ingredient ligne(CompositionVue.Ingredient prevu, UUID denree) {
        if (denree.equals(prevu.denreeId())) {
            return prevu;
        }
        BigDecimal quantite = Optional.ofNullable(substituts.get(denree))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("substitution", NON_PREVUE));
        return new CompositionVue.Ingredient(prevu.rang(), denree, quantite, prevu.uniteId());
    }
}
