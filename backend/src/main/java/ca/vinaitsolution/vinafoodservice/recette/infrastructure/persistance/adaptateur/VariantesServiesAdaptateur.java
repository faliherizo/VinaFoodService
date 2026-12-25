package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.DecoupageParLots;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.VersionRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.mappeur.RecettePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Variantes servies (VF-89, ADR 0204) : les versions actives des recettes demandées en une lecture par lot, leur contenu relu par le
 * domaine ({@link ContenuVersion#admet}, {@link ContenuVersion#substituer}), les fiches (nom, type de plat) et les noms des denrées en
 * une lecture chacun. Seules les versions actives sont lues : aucune portée d'utilisateur ici, comme les compositions publiées.
 */
@Component
public class VariantesServiesAdaptateur implements VariantesServies {

    private static final String ACTIVE = EtatVersion.ACTIVE.name();
    private static final String FICHES = "select r from RecetteJpa r where r.locataireId = :locataire and r.id in :ids";

    private final VersionRecetteDepot versions;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final DenreesRecette denrees;

    public VariantesServiesAdaptateur(RecetteRepositoryAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee,
                                      DenreesRecette denrees) {
        this.versions = depots.versions();
        this.entites = entites;
        this.portee = portee;
        this.denrees = denrees;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, GabaritActifVue> gabarits(LocataireId locataire, Set<UUID> recettes) {
        portee.appliquer(locataire);
        Map<UUID, VersionRecetteJpa> actives = actives(locataire, recettes);
        Map<UUID, ContenuVersion> gabarits = new LinkedHashMap<>();
        actives.forEach((recette, version) -> {
            ContenuVersion contenu = RecettePersistanceMappeur.contenu(version);
            if (contenu.estGabarit()) {
                gabarits.put(recette, contenu);
            }
        });
        Set<UUID> nommees = new HashSet<>();
        gabarits.values().forEach(contenu -> contenu.ingredients().stream().filter(Ingredient::estSubstituable)
                .flatMap(ingredient -> Stream.concat(Stream.of(ingredient.denree()), ingredient.substituts().stream().map(Substitut::denree)))
                .forEach(denree -> nommees.add(denree.valeur())));
        Map<UUID, DenreeIngredientVue> noms = nommees.isEmpty() ? Map.of() : denrees.denrees(locataire, nommees);
        Map<UUID, GabaritActifVue> vues = new LinkedHashMap<>();
        gabarits.forEach((recette, contenu) -> vues.put(recette, new GabaritActifVue(recette, actives.get(recette).cle().numero(),
                composantes(contenu, noms))));
        return vues;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VarianteServieVue> variantes(LocataireId locataire, List<DemandeVarianteVue> demandes) {
        portee.appliquer(locataire);
        Set<UUID> recettes = new HashSet<>();
        demandes.forEach(demande -> recettes.add(demande.recette()));
        Map<UUID, VersionRecetteJpa> actives = actives(locataire, recettes);
        Map<UUID, RecetteJpa> fiches = fiches(locataire, actives.keySet());
        return demandes.stream().map(demande -> Optional.ofNullable(fiches.get(demande.recette()))
                .map(fiche -> variante(demande, fiche, actives.get(demande.recette())))
                .orElseGet(() -> new VarianteServieVue(demande, VarianteServieVue.Etat.SANS_VERSION_ACTIVE, Optional.empty()))).toList();
    }

    /** La fiche n'est lue que pour une recette qui a une version active (et la même transaction lit les deux). */
    private static VarianteServieVue variante(DemandeVarianteVue demande, RecetteJpa fiche, VersionRecetteJpa active) {
        ContenuVersion contenu = RecettePersistanceMappeur.contenu(active);
        Optional<Substitutions> choix = substitutions(demande.choix());
        if (choix.isEmpty() || !contenu.admet(choix.get())) {
            return new VarianteServieVue(demande, VarianteServieVue.Etat.NON_PREVUE, Optional.empty());
        }
        return new VarianteServieVue(demande, VarianteServieVue.Etat.APPLICABLE,
                Optional.of(composition(fiche, active.cle().numero(), contenu.substituer(choix.get()))));
    }

    /** Choix lus comme des substitutions du domaine ; vide si un rang sort des bornes d'une version (jamais une exception). */
    private static Optional<Substitutions> substitutions(Map<Integer, UUID> choix) {
        if (choix.keySet().stream().anyMatch(rang -> rang < 1 || rang > ContenuVersion.INGREDIENTS_MAX)) {
            return Optional.empty();
        }
        Map<Integer, DenreeId> parRang = new HashMap<>();
        choix.forEach((rang, denree) -> parRang.put(rang, new DenreeId(denree)));
        return Optional.of(new Substitutions(parRang));
    }

    private static CompositionRecetteVue composition(RecetteJpa fiche, int numero, ContenuVersion effectif) {
        List<Ingredient> ingredients = effectif.ingredients();
        List<LigneCompositionVue> lignes = IntStream.range(0, ingredients.size()).mapToObj(indice -> new LigneCompositionVue(indice + 1,
                ingredients.get(indice).denree().valeur(), ingredients.get(indice).quantite().valeur(),
                ingredients.get(indice).quantite().unite().valeur())).toList();
        return new CompositionRecetteVue(fiche.cle().id(), fiche.fiche().nom(), fiche.fiche().typePlatId(), numero,
                effectif.portionnement().portionsBase().valeur(), lignes);
    }

    private static List<GabaritActifVue.Composante> composantes(ContenuVersion contenu, Map<UUID, DenreeIngredientVue> noms) {
        List<Ingredient> ingredients = contenu.ingredients();
        return IntStream.range(0, ingredients.size()).filter(indice -> ingredients.get(indice).estSubstituable())
                .mapToObj(indice -> new GabaritActifVue.Composante(indice + 1, denree(ingredients.get(indice).denree(), noms),
                        ingredients.get(indice).substituts().stream().map(substitut -> denree(substitut.denree(), noms)).toList()))
                .toList();
    }

    private static GabaritActifVue.Denree denree(DenreeId denree, Map<UUID, DenreeIngredientVue> noms) {
        return new GabaritActifVue.Denree(denree.valeur(), Optional.ofNullable(noms.get(denree.valeur())).map(DenreeIngredientVue::nom));
    }

    /** Versions actives des recettes, par lot ({@link DecoupageParLots}). */
    private Map<UUID, VersionRecetteJpa> actives(LocataireId locataire, Set<UUID> recettes) {
        Map<UUID, VersionRecetteJpa> actives = new HashMap<>();
        DecoupageParLots.lots(recettes).forEach(lot -> versions.findByLocataireIdAndRecetteIdInAndEtat(locataire.valeur(), lot, ACTIVE)
                .forEach(version -> actives.put(version.cle().recetteId(), version)));
        return actives;
    }

    private Map<UUID, RecetteJpa> fiches(LocataireId locataire, Set<UUID> recettes) {
        Map<UUID, RecetteJpa> fiches = new HashMap<>();
        DecoupageParLots.lots(recettes).forEach(lot -> entites.createQuery(FICHES, RecetteJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("ids", lot).getResultList()
                .forEach(fiche -> fiches.put(fiche.cle().id(), fiche)));
        return fiches;
    }
}
