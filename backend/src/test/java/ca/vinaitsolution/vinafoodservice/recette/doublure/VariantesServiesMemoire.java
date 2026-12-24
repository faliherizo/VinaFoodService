package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;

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

/** Doublure du port publié des variantes servies sur la doublure d'écriture du bottin ; mêmes garanties que l'adaptateur (contrat). */
public final class VariantesServiesMemoire implements VariantesServies {

    private final RecetteRepositoryMemoire recettes;
    private final DenreesRecette denrees;

    public VariantesServiesMemoire(RecetteRepositoryMemoire recettes, DenreesRecette denrees) {
        this.recettes = recettes;
        this.denrees = denrees;
    }

    @Override
    public Map<UUID, GabaritActifVue> gabarits(LocataireId locataire, Set<UUID> demandees) {
        Map<UUID, VersionRecette> gabarits = new LinkedHashMap<>();
        actives(locataire, demandees).forEach((recette, active) -> {
            if (active.contenu().estGabarit()) {
                gabarits.put(recette.id().valeur(), active);
            }
        });
        Set<UUID> nommees = new HashSet<>();
        gabarits.values().forEach(active -> active.contenu().ingredients().stream().filter(Ingredient::estSubstituable)
                .flatMap(ligne -> Stream.concat(Stream.of(ligne.denree()), ligne.substituts().stream().map(Substitut::denree)))
                .forEach(denree -> nommees.add(denree.valeur())));
        Map<UUID, DenreeIngredientVue> noms = nommees.isEmpty() ? Map.of() : denrees.denrees(locataire, nommees);
        Map<UUID, GabaritActifVue> vues = new LinkedHashMap<>();
        gabarits.forEach((recette, active) -> {
            List<Ingredient> lignes = active.contenu().ingredients();
            vues.put(recette, new GabaritActifVue(recette, active.numero(), IntStream.range(0, lignes.size())
                    .filter(indice -> lignes.get(indice).estSubstituable())
                    .mapToObj(indice -> new GabaritActifVue.Composante(indice + 1, denree(lignes.get(indice).denree(), noms),
                            lignes.get(indice).substituts().stream().map(substitut -> denree(substitut.denree(), noms)).toList()))
                    .toList()));
        });
        return vues;
    }

    @Override
    public List<VarianteServieVue> variantes(LocataireId locataire, List<DemandeVarianteVue> demandes) {
        Set<UUID> demandees = new HashSet<>();
        demandes.forEach(demande -> demandees.add(demande.recette()));
        Map<UUID, Map.Entry<Recette, VersionRecette>> actives = new HashMap<>();
        actives(locataire, demandees).forEach((recette, active) -> actives.put(recette.id().valeur(), Map.entry(recette, active)));
        return demandes.stream().map(demande -> Optional.ofNullable(actives.get(demande.recette()))
                .map(lue -> variante(demande, lue.getKey(), lue.getValue()))
                .orElseGet(() -> new VarianteServieVue(demande, VarianteServieVue.Etat.SANS_VERSION_ACTIVE, Optional.empty()))).toList();
    }

    private static VarianteServieVue variante(DemandeVarianteVue demande, Recette recette, VersionRecette active) {
        if (demande.choix().keySet().stream().anyMatch(rang -> rang < 1 || rang > ContenuVersion.INGREDIENTS_MAX)) {
            return new VarianteServieVue(demande, VarianteServieVue.Etat.NON_PREVUE, Optional.empty());
        }
        Map<Integer, DenreeId> parRang = new HashMap<>();
        demande.choix().forEach((rang, denree) -> parRang.put(rang, new DenreeId(denree)));
        Substitutions choix = new Substitutions(parRang);
        if (!active.contenu().admet(choix)) {
            return new VarianteServieVue(demande, VarianteServieVue.Etat.NON_PREVUE, Optional.empty());
        }
        List<Ingredient> lignes = active.contenu().substituer(choix).ingredients();
        return new VarianteServieVue(demande, VarianteServieVue.Etat.APPLICABLE, Optional.of(new CompositionRecetteVue(
                recette.id().valeur(), recette.fiche().nom().valeur(), recette.fiche().typePlat().valeur(), active.numero(),
                active.contenu().portionnement().portionsBase().valeur(), IntStream.range(0, lignes.size())
                .mapToObj(indice -> new LigneCompositionVue(indice + 1, lignes.get(indice).denree().valeur(),
                        lignes.get(indice).quantite().valeur(), lignes.get(indice).quantite().unite().valeur())).toList())));
    }

    private Map<Recette, VersionRecette> actives(LocataireId locataire, Set<UUID> demandees) {
        Map<Recette, VersionRecette> actives = new LinkedHashMap<>();
        recettes.toutes().stream().filter(recette -> recette.locataire().equals(locataire))
                .filter(recette -> demandees.contains(recette.id().valeur()))
                .forEach(recette -> recette.versionActive().ifPresent(active -> actives.put(recette, active)));
        return actives;
    }

    private static GabaritActifVue.Denree denree(DenreeId denree, Map<UUID, DenreeIngredientVue> noms) {
        return new GabaritActifVue.Denree(denree.valeur(), Optional.ofNullable(noms.get(denree.valeur())).map(DenreeIngredientVue::nom));
    }
}
