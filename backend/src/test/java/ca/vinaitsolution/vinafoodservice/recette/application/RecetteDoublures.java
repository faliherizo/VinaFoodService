package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Doublures des ports secondaires de l'application recette : catalogue des denrées, référentiels désignés, portée. */
final class RecetteDoublures {

    static final AllergeneId LAIT = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a1"));
    static final AllergeneId BLE = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a2"));
    static final AllergeneId SOJA = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a3"));
    static final UUID RETIRE = UUID.fromString("00000000-0000-4000-8000-00000000c0ff");
    static final UUID PROTEINES = UUID.fromString("00000000-0000-4000-8000-0000000000c1");
    static final UUID LAITIERS = UUID.fromString("00000000-0000-4000-8000-0000000000c2");
    static final UUID EPICERIE = UUID.fromString("00000000-0000-4000-8000-0000000000c3");

    private RecetteDoublures() {
    }

    /**
     * Poulet (kg), lait (l, convertible en ml, contient du lait), farine (kg, contient du blé), tofu (kg, protéine, contient du
     * soja) et dinde (kg, protéine), toutes actives.
     */
    static Denrees denrees() {
        Denrees denrees = new Denrees();
        denrees.ajouter(new DenreeIngredientVue(RecetteFabrique.POULET.valeur(), "PRO-0001", "Poulet", true, PROTEINES, RecetteFabrique.KG.valeur(),
                Map.of(), Map.of()));
        denrees.ajouter(new DenreeIngredientVue(RecetteFabrique.LAIT.valeur(), "LAI-0002", "Lait 2 %", true, LAITIERS, RecetteFabrique.L.valeur(),
                Map.of(RecetteFabrique.ML.valeur(), new BigDecimal("0.001")), Map.of(LAIT, PresenceAllergene.CONTIENT)));
        denrees.ajouter(new DenreeIngredientVue(RecetteFabrique.FARINE.valeur(), "EPI-0003", "Farine", true, EPICERIE, RecetteFabrique.KG.valeur(),
                Map.of(), Map.of(BLE, PresenceAllergene.CONTIENT, LAIT, PresenceAllergene.TRACES)));
        denrees.ajouter(new DenreeIngredientVue(RecetteFabrique.TOFU.valeur(), "PRO-0004", "Tofu ferme", true, PROTEINES,
                RecetteFabrique.KG.valeur(), Map.of(), Map.of(SOJA, PresenceAllergene.CONTIENT)));
        denrees.ajouter(new DenreeIngredientVue(RecetteFabrique.DINDE.valeur(), "PRO-0005", "Dinde", true, PROTEINES,
                RecetteFabrique.KG.valeur(), Map.of(), Map.of()));
        return denrees;
    }

    /** Les valeurs de la fabrique, en vigueur ; plus une valeur retirée dans chaque usage. */
    static References references() {
        References references = new References();
        references.ajouter(ReferencesRecette.Usage.TYPES_PLAT, RecetteFabrique.CASSEROLE.valeur(), RecetteFabrique.VEGETARIEN.valeur());
        references.ajouter(ReferencesRecette.Usage.MODES_CUISSON, RecetteFabrique.FOUR.valeur());
        references.ajouter(ReferencesRecette.Usage.USTENSILES, RecetteFabrique.LOUCHE.valeur());
        references.ajouter(ReferencesRecette.Usage.UNITES, RecetteFabrique.KG.valeur(), RecetteFabrique.L.valeur(),
                RecetteFabrique.ML.valeur());
        references.ajouter(ReferencesRecette.Usage.ALLERGENES, LAIT.valeur(), BLE.valeur());
        return references;
    }

    /** Denrées du catalogue, indexées par identifiant. */
    static final class Denrees implements DenreesRecette {

        /** Comme le port publié du catalogue : au plus vingt propositions. */
        private static final int PROPOSITIONS_MAX = 20;

        private final Map<UUID, DenreeIngredientVue> connues = new LinkedHashMap<>();
        private final Map<UUID, ValeursDenree> valeurs = new HashMap<>();
        private int lectures;

        /** Déclare les valeurs nutritives d'une denrée connue. */
        public void nourrir(UUID denree, ValeursDenree declarees) {
            valeurs.put(denree, declarees);
        }

        /** Nombre de lectures par identifiants, pour prouver qu'une saisie hors bornes ne lit pas le catalogue. */
        public int lectures() {
            return lectures;
        }

        public void ajouter(DenreeIngredientVue denree) {
            connues.put(denree.id(), denree);
        }

        @Override
        public Map<UUID, DenreeIngredientVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
            lectures++;
            return connues.values().stream().filter(denree -> identifiants.contains(denree.id()))
                    .collect(Collectors.toMap(DenreeIngredientVue::id, denree -> denree));
        }

        @Override
        public Map<UUID, DenreeNutritive> denreesNutritives(LocataireId locataire, Set<UUID> identifiants) {
            lectures++;
            return connues.values().stream().filter(denree -> identifiants.contains(denree.id()))
                    .collect(Collectors.toMap(DenreeIngredientVue::id, denree -> new DenreeNutritive(denree.nom(),
                            new UniteId(denree.unitePrincipaleId()), denree.conversions().entrySet().stream().collect(Collectors.toMap(
                                    conversion -> new UniteId(conversion.getKey()), Map.Entry::getValue)),
                            Optional.ofNullable(valeurs.get(denree.id())))));
        }

        @Override
        public Set<UUID> contenantAllergene(LocataireId locataire, AllergeneId allergene) {
            return connues.values().stream().filter(denree -> denree.allergenes().containsKey(allergene)).map(DenreeIngredientVue::id)
                    .collect(Collectors.toSet());
        }

        @Override
        public List<DenreeIngredientVue> rechercher(LocataireId locataire, String texte) {
            String motif = texte.toLowerCase(Locale.ROOT);
            return connues.values().stream().filter(DenreeIngredientVue::estActive)
                    .filter(denree -> denree.nom().toLowerCase(Locale.ROOT).contains(motif) || denree.code().toLowerCase(Locale.ROOT).contains(motif))
                    .sorted(Comparator.comparing((DenreeIngredientVue denree) -> denree.nom().toLowerCase(Locale.ROOT))
                            .thenComparing(DenreeIngredientVue::code))
                    .limit(PROPOSITIONS_MAX).toList();
        }
    }

    /** Valeurs des catalogues désignés, chacune avec une valeur retirée ({@link #RETIRE}). */
    static final class References implements ReferencesRecette {

        private final Map<Usage, List<ReferenceRecetteVue>> valeurs = new EnumMap<>(Usage.class);

        void ajouter(Usage usage, UUID... identifiants) {
            List<ReferenceRecetteVue> liste = new ArrayList<>(Arrays.stream(identifiants)
                    .map(id -> new ReferenceRecetteVue(id, "V-" + id.toString().substring(32), Map.of("fr-CA", "Valeur"), true)).toList());
            liste.add(new ReferenceRecetteVue(RETIRE, "RETIREE", Map.of("fr-CA", "Retirée"), false));
            valeurs.put(usage, liste);
        }

        /** Une valeur en vigueur de ce code, ajoutée aux valeurs de l'usage. */
        void ajouterValeur(Usage usage, UUID id, String code) {
            valeurs.computeIfAbsent(usage, inconnu -> new ArrayList<>()).add(new ReferenceRecetteVue(id, code, Map.of("fr-CA", code), true));
        }

        @Override
        public List<ReferenceRecetteVue> valeurs(LocataireId locataire, Usage usage) {
            return valeurs.getOrDefault(usage, List.of());
        }
    }

    /** Portée ouverte pour les seules permissions données. */
    static final class Portee implements PorteeRecette {

        private final Set<PermissionRecette> ouvertes;

        Portee(Set<PermissionRecette> ouvertes) {
            this.ouvertes = EnumSet.noneOf(PermissionRecette.class);
            this.ouvertes.addAll(ouvertes);
        }

        static Portee complete() {
            return new Portee(EnumSet.allOf(PermissionRecette.class));
        }

        static Portee fermee() {
            return new Portee(Set.of());
        }

        @Override
        public boolean estOuverte(PermissionRecette permission) {
            return ouvertes.contains(permission);
        }
    }
}
