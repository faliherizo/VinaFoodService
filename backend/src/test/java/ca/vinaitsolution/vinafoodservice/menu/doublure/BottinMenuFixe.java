package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutVarianteVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Bottin, référentiels et coûts fixes vus du menu (doublures des ports anticorruption) : chaque essai déclare ses mets, ses
 * références et leurs coûts ; tout ce qui n'est pas déclaré est inconnu.
 */
public final class BottinMenuFixe implements MetsMenu, ReferencesMenu, CoutsMenu, VariantesMenu {

    /** Ordre du bottin publié : nom (sans casse), puis identifiant. */
    private static final Comparator<MetsVue> PAR_NOM = Comparator.comparing((MetsVue vue) -> vue.nom().toLowerCase(Locale.ROOT))
            .thenComparing(MetsVue::id);

    private final List<MetsVue> mets = new ArrayList<>();
    private final Map<Usage, List<ReferenceMenuVue>> references = new EnumMap<>(Usage.class);
    private final Map<UUID, CoutMetsVue> couts = new HashMap<>();
    private final Map<RecetteId, GabaritMetsVue> gabarits = new HashMap<>();
    private final Map<MetsServi, CoutMetsVue> coutsVariantes = new HashMap<>();
    private int lecturesDeCouts;

    /** Mets actif de ce type de plat ; rend son identifiant. */
    public RecetteId mets(String nom, UUID typePlat) {
        MetsVue vue = new MetsVue(UUID.randomUUID(), nom, typePlat);
        mets.add(vue);
        return new RecetteId(vue.id());
    }

    /** Mets actif d'identifiant connu (jeux d'essai à identifiants fixes) ; rend son identifiant. */
    public RecetteId mets(RecetteId recette, String nom, UUID typePlat) {
        mets.add(new MetsVue(recette.valeur(), nom, typePlat));
        return recette;
    }

    /** Recette que le bottin connaît sans version active : jamais rendue comme mets ; rend son identifiant. */
    public RecetteId metsSansVersionActive() {
        return new RecetteId(UUID.randomUUID());
    }

    /** Valeur en vigueur (ou retirée) pour cet usage ; rend son identifiant. */
    public UUID reference(Usage usage, String code, boolean estEnVigueur) {
        ReferenceMenuVue vue = new ReferenceMenuVue(UUID.randomUUID(), code, Map.of("fr-CA", code), estEnVigueur);
        references.computeIfAbsent(usage, cle -> new ArrayList<>()).add(vue);
        return vue.id();
    }

    /** Coût par portion d'un mets, partiel ou non, et son intervalle. */
    public void cout(RecetteId recette, String montant, boolean estPartiel, Optional<String> intervalle) {
        couts.put(recette.valeur(), new CoutMetsVue(recette.valeur(), new java.math.BigDecimal(montant), estPartiel, intervalle));
    }

    /** Composante substituable d'un gabarit actif (version 1) : rang, denrée prévue et substituts ; chaque denrée est nommée. */
    public void gabarit(RecetteId recette, int rang, UUID prevue, UUID... substituts) {
        GabaritMetsVue actuel = gabarits.getOrDefault(recette, new GabaritMetsVue(recette.valeur(), 1, List.of()));
        List<GabaritMetsVue.Composante> composantes = new ArrayList<>(actuel.composantes());
        composantes.add(new GabaritMetsVue.Composante(rang, nommee(prevue),
                java.util.Arrays.stream(substituts).map(BottinMenuFixe::nommee).toList()));
        gabarits.put(recette, new GabaritMetsVue(recette.valeur(), 1, composantes));
    }

    /** Coût par portion d'un mets servi en variante (la variante doit être prévue par le gabarit pour être chiffrée). */
    public void coutVariante(MetsServi servi, String montant, boolean estPartiel) {
        coutsVariantes.put(servi, new CoutMetsVue(servi.recette().valeur(), new java.math.BigDecimal(montant), estPartiel,
                Optional.empty()));
    }

    public int lecturesDeCouts() {
        return lecturesDeCouts;
    }

    @Override
    public Page<MetsVue> mets(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        List<MetsVue> retenus = mets.stream().sorted(PAR_NOM)
                .filter(vue -> typePlat.map(type -> type.valeur().equals(vue.typePlatId())).orElse(true)).toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenus.size());
    }

    @Override
    public Map<RecetteId, MetsVue> actifs(LocataireId locataire, Set<RecetteId> recettes) {
        return mets.stream().filter(vue -> recettes.contains(new RecetteId(vue.id())))
                .collect(Collectors.toUnmodifiableMap(vue -> new RecetteId(vue.id()), Function.identity()));
    }

    @Override
    public List<ReferenceMenuVue> valeurs(LocataireId locataire, Usage usage) {
        return List.copyOf(references.getOrDefault(usage, List.of()));
    }

    @Override
    public Map<RecetteId, CoutMetsVue> couts(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes) {
        lecturesDeCouts++;
        return recettes.stream().filter(recette -> couts.containsKey(recette.valeur()))
                .collect(Collectors.toMap(recette -> recette, recette -> couts.get(recette.valeur())));
    }

    @Override
    public Map<MetsServi, CoutVarianteVue> variantes(LocataireId locataire, SiteId site, LocalDate jour, Set<MetsServi> servis) {
        lecturesDeCouts++;
        return servis.stream().collect(Collectors.toMap(Function.identity(), this::chiffrer));
    }

    @Override
    public Map<RecetteId, GabaritMetsVue> gabarits(LocataireId locataire, Set<RecetteId> recettes) {
        return gabarits.entrySet().stream().filter(entree -> recettes.contains(entree.getKey()))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Set<RecetteId> nonPrevues(LocataireId locataire, Map<RecetteId, VarianteServie> variantes) {
        return variantes.entrySet().stream().filter(entree -> !prevue(entree.getKey(), entree.getValue())).map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    private CoutVarianteVue chiffrer(MetsServi servi) {
        if (mets.stream().noneMatch(vue -> vue.id().equals(servi.recette().valeur()))) {
            return new CoutVarianteVue(CoutVarianteVue.Etat.SANS_VERSION_ACTIVE, Optional.empty());
        }
        if (!prevue(servi.recette(), servi.variante())) {
            return new CoutVarianteVue(CoutVarianteVue.Etat.NON_PREVUE, Optional.empty());
        }
        return new CoutVarianteVue(CoutVarianteVue.Etat.APPLICABLE, Optional.ofNullable(coutsVariantes.get(servi)));
    }

    private boolean prevue(RecetteId recette, VarianteServie variante) {
        GabaritMetsVue gabarit = gabarits.get(recette);
        return gabarit != null && variante.choix().entrySet().stream().allMatch(choix -> gabarit.composantes().stream()
                .anyMatch(composante -> composante.rang() == choix.getKey() && (composante.prevue().id().equals(choix.getValue())
                        || composante.substituts().stream().anyMatch(substitut -> substitut.id().equals(choix.getValue())))));
    }

    private static GabaritMetsVue.Denree nommee(UUID denree) {
        return new GabaritMetsVue.Denree(denree, Optional.of("Denrée " + denree.toString().substring(0, 8)));
    }
}
