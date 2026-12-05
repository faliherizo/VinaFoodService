package ca.vinaitsolution.vinafoodservice.recette.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Consigne;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Duree;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ModeCuissonId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Perte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Pertes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portionnement;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Temperature;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Valide le contenu d'un brouillon tel que reçu et le rend en valeurs du domaine (EF-03, EF-04, EF-06) : toutes les erreurs sont
 * rendues ensemble, une par motif et par champ de liste. Une valeur de référentiel retirée reste admise si le brouillon courant la
 * portait déjà ; une unité d'ingrédient est l'unité principale de sa denrée ou l'une de ses conversions (ADR 0108). Un substitut
 * (EF-02) est une denrée active de la **même catégorie** que la denrée prévue, dans une unité qu'elle sait convertir.
 */
public final class ContenuValidation {

    static final String UNITE_INCONNUE = "recette.unite.inconnue";
    static final String MODE_INCONNU = "recette.mode-cuisson.inconnu";
    static final String DENREE_INCONNUE = "recette.ingredient.denree-inconnue";
    static final String UNITE_SANS_CONVERSION = "recette.ingredient.unite-sans-conversion";
    static final String SUBSTITUT_INCONNU = "recette.substitut.denree-inconnue";
    static final String SUBSTITUT_AUTRE_CATEGORIE = "recette.substitut.categorie-differente";
    static final String SUBSTITUT_SANS_CONVERSION = "recette.substitut.unite-sans-conversion";
    static final String USTENSILE_INCONNU = "recette.ustensile.inconnu";
    static final String NOMBRE_INVALIDE = "recette.ustensile.nombre-invalide";
    // Unité provisoire quand l'unité saisie est refusée : la quantité se valide quand même, pour rendre toutes les erreurs.
    private static final UniteId UNITE_PROVISOIRE = new UniteId(new UUID(0L, 0L));

    private final ReferencesRecette references;
    private final DenreesRecette denrees;

    public ContenuValidation(ReferencesRecette references, DenreesRecette denrees) {
        this.references = references;
        this.denrees = denrees;
    }

    /** @throws ValidationEchouee avec toutes les erreurs de champ */
    public ContenuVersion valider(LocataireId locataire, ModifierBrouillonCommande.Saisie saisie, ContenuVersion actuel) {
        Contexte contexte = new Contexte(locataire, actuel, new ErreursValidation(), new TreeSet<>());
        Optional<Portionnement> portionnement = portionnement(contexte, saisie.portionnement());
        Optional<Cuisson> cuisson = cuisson(contexte, saisie.cuisson());
        Optional<MaintienQualite> maintien = maintien(contexte, saisie.maintien());
        List<Etape> etapes = etapes(contexte, saisie.lignes().etapes());
        List<Ingredient> ingredients = ingredients(contexte, saisie.lignes().ingredients());
        List<UstensileService> ustensiles = ustensiles(contexte, saisie.lignes().ustensiles());
        contexte.motifs().forEach(motif -> contexte.erreurs().ajouter(motif.champ(), motif.code()));
        contexte.erreurs().verifier();
        return assembler(contexte, new Preparation(cuisson.orElseThrow(), maintien.orElseThrow(), etapes),
                portionnement.orElseThrow(), new Lignes(ingredients, ustensiles));
    }

    private static ContenuVersion assembler(Contexte contexte, Preparation preparation, Portionnement portionnement, Lignes lignes) {
        Optional<ContenuVersion> contenu = contexte.erreurs().champ(() -> new ContenuVersion(portionnement, preparation,
                lignes.ingredients(), lignes.ustensiles()));
        contexte.erreurs().verifier();
        return contenu.orElseThrow();
    }

    private Optional<Portionnement> portionnement(Contexte contexte, ModifierBrouillonCommande.Portionnement saisi) {
        ErreursValidation erreurs = contexte.erreurs();
        Optional<Portions> portions = erreurs.champ(() -> Portions.lire(saisi.portionsBase().orElse(null)));
        Optional<Optional<Quantite>> portion = portion(contexte, saisi.portion());
        Optional<Perte> preparation = erreurs.champ(() -> Perte.lire(saisi.pertePreparation().orElse(BigDecimal.ZERO), "pertePreparation"));
        Optional<Perte> cuisson = erreurs.champ(() -> Perte.lire(saisi.perteCuisson().orElse(BigDecimal.ZERO), "perteCuisson"));
        if (portions.isEmpty() || portion.isEmpty() || preparation.isEmpty() || cuisson.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Portionnement(portions.get(), portion.get(), new Pertes(preparation.get(), cuisson.get())));
    }

    /** Vide en cas d'erreur ; sinon la portion servie, absente si rien n'est saisi. */
    private Optional<Optional<Quantite>> portion(Contexte contexte, Optional<ModifierBrouillonCommande.Portion> saisie) {
        if (saisie.isEmpty()) {
            return Optional.of(Optional.empty());
        }
        Optional<UUID> actuelle = contexte.actuel().portionnement().portion().map(quantite -> quantite.unite().valeur());
        Optional<UUID> unite = saisie.get().uniteId().filter(id -> admise(contexte, ReferencesRecette.Usage.UNITES, id, actuelle));
        if (unite.isEmpty()) {
            contexte.erreurs().ajouter("portion", UNITE_INCONNUE);
        }
        Optional<Quantite> quantite = contexte.erreurs().champ(() -> Quantite.dePortion(saisie.get().valeur().orElse(null),
                unite.map(UniteId::new).orElse(UNITE_PROVISOIRE)));
        return unite.isPresent() && quantite.isPresent() ? Optional.of(quantite) : Optional.empty();
    }

    private Optional<Cuisson> cuisson(Contexte contexte, ModifierBrouillonCommande.Cuisson saisie) {
        ErreursValidation erreurs = contexte.erreurs();
        Optional<UUID> actuel = contexte.actuel().preparation().cuisson().mode().map(ModeCuissonId::valeur);
        Optional<ModeCuissonId> mode = saisie.modeId().filter(id -> admise(contexte, ReferencesRecette.Usage.MODES_CUISSON, id, actuel))
                .map(ModeCuissonId::new);
        if (saisie.modeId().isPresent() && mode.isEmpty()) {
            erreurs.ajouter("modeCuissonId", MODE_INCONNU);
        }
        Optional<Optional<Duree>> preparation = facultatif(erreurs, saisie.tempsPreparation(), saisi -> Duree.lire(saisi, "tempsPreparation"));
        Optional<Optional<Duree>> duree = facultatif(erreurs, saisie.tempsCuisson(), saisi -> Duree.lire(saisi, "tempsCuisson"));
        Optional<Optional<Temperature>> temperature = facultatif(erreurs, saisie.temperature(),
                saisi -> Temperature.lire(saisi, "temperatureCuisson"));
        if (saisie.modeId().isPresent() != mode.isPresent() || preparation.isEmpty() || duree.isEmpty() || temperature.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Cuisson(mode, preparation.get(), duree.get(), temperature.get()));
    }

    private static Optional<MaintienQualite> maintien(Contexte contexte, ModifierBrouillonCommande.Maintien saisie) {
        ErreursValidation erreurs = contexte.erreurs();
        Optional<Optional<Consigne>> consigne = facultatif(erreurs, saisie.consigne().filter(texte -> !texte.isBlank()), Consigne::new);
        Optional<Optional<Temperature>> temperature = facultatif(erreurs, saisie.temperature(),
                saisi -> Temperature.lire(saisi, "temperatureMaintien"));
        Optional<Optional<Duree>> duree = facultatif(erreurs, saisie.dureeMaximale(), saisi -> Duree.lire(saisi, "dureeMaintien"));
        if (consigne.isEmpty() || temperature.isEmpty() || duree.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MaintienQualite(consigne.get(), temperature.get(), duree.get()));
    }

    private static List<Etape> etapes(Contexte contexte, List<String> saisies) {
        List<Etape> etapes = new ArrayList<>();
        saisies.forEach(texte -> contexte.ligne(() -> new Etape(texte)).ifPresent(etapes::add));
        return etapes;
    }

    /**
     * Les bornes se vérifient avant de lire le catalogue : la lecture reste bornée à {@value ContenuVersion#INGREDIENTS_MAX}
     * ingrédients de {@value Ingredient#SUBSTITUTS_MAX} substituts au plus (660 denrées), et une liste trop longue rend le code de
     * la recette plutôt que celui d'une lecture trop vaste du catalogue (OWASP API4).
     */
    private List<Ingredient> ingredients(Contexte contexte, List<ModifierBrouillonCommande.IngredientSaisi> saisis) {
        boolean tropDIngredients = saisis.size() > ContenuVersion.INGREDIENTS_MAX;
        boolean tropDeSubstituts = saisis.stream().anyMatch(saisi -> saisi.substituts().size() > Ingredient.SUBSTITUTS_MAX);
        if (tropDIngredients) {
            contexte.motif("ingredients", ContenuVersion.TROP_D_INGREDIENTS);
        }
        if (tropDeSubstituts) {
            contexte.motif("ingredients", Ingredient.TROP_DE_SUBSTITUTS);
        }
        return tropDIngredients || tropDeSubstituts ? List.of() : ingredientsBornes(contexte, saisis);
    }

    private List<Ingredient> ingredientsBornes(Contexte contexte, List<ModifierBrouillonCommande.IngredientSaisi> saisis) {
        Set<UUID> identifiants = new HashSet<>();
        saisis.forEach(saisi -> {
            saisi.denreeId().ifPresent(identifiants::add);
            saisi.substituts().forEach(substitut -> substitut.denreeId().ifPresent(identifiants::add));
        });
        Map<UUID, DenreeIngredientVue> connues = identifiants.isEmpty() ? Map.of() : denrees.denrees(contexte.locataire(), identifiants);
        List<Ingredient> ingredients = new ArrayList<>();
        for (ModifierBrouillonCommande.IngredientSaisi saisi : saisis) {
            ingredient(contexte, saisi, connues).ifPresent(ingredients::add);
        }
        return ingredients;
    }

    private static Optional<Ingredient> ingredient(Contexte contexte, ModifierBrouillonCommande.IngredientSaisi saisi,
                                                   Map<UUID, DenreeIngredientVue> connues) {
        Optional<DenreeIngredientVue> denree = saisi.denreeId().map(connues::get).filter(DenreeIngredientVue::estActive);
        if (denree.isEmpty()) {
            contexte.motif("ingredients", DENREE_INCONNUE);
        }
        Optional<UUID> unite = saisi.uniteId().filter(id -> denree.map(connue -> connue.facteurVersPrincipale(id).isPresent()).orElse(true));
        if (unite.isEmpty()) {
            contexte.motif("ingredients", UNITE_SANS_CONVERSION);
        }
        Optional<Quantite> quantite = contexte.ligne(() -> Quantite.dIngredient(saisi.quantite().orElse(null),
                unite.map(UniteId::new).orElse(UNITE_PROVISOIRE)));
        Optional<Optional<Precision>> precision = contexte.facultatif(saisi.precision().filter(texte -> !texte.isBlank()), Precision::new);
        Optional<List<Substitut>> substituts = substituts(contexte, saisi.substituts(), denree, connues);
        if (denree.isEmpty() || unite.isEmpty() || quantite.isEmpty() || precision.isEmpty() || substituts.isEmpty()) {
            return Optional.empty();
        }
        return contexte.ligne(() -> new Ingredient(new DenreeId(denree.get().id()), quantite.get(), precision.get(), substituts.get()));
    }

    /** Vide si un substitut est fautif (motifs collectés) ; sinon les substituts dans l'ordre saisi. */
    private static Optional<List<Substitut>> substituts(Contexte contexte, List<ModifierBrouillonCommande.SubstitutSaisi> saisis,
                                                        Optional<DenreeIngredientVue> prevue, Map<UUID, DenreeIngredientVue> connues) {
        List<Substitut> substituts = new ArrayList<>();
        for (ModifierBrouillonCommande.SubstitutSaisi saisi : saisis) {
            substitut(contexte, saisi, prevue, connues).ifPresent(substituts::add);
        }
        return substituts.size() == saisis.size() ? Optional.of(substituts) : Optional.empty();
    }

    private static Optional<Substitut> substitut(Contexte contexte, ModifierBrouillonCommande.SubstitutSaisi saisi,
                                                 Optional<DenreeIngredientVue> prevue, Map<UUID, DenreeIngredientVue> connues) {
        Optional<DenreeIngredientVue> denree = saisi.denreeId().map(connues::get).filter(DenreeIngredientVue::estActive);
        if (denree.isEmpty()) {
            contexte.motif("ingredients", SUBSTITUT_INCONNU);
        }
        boolean memeCategorie = denree.flatMap(substitut -> prevue.map(attendue -> attendue.categorieId().equals(substitut.categorieId())))
                .orElse(true);
        if (!memeCategorie) {
            contexte.motif("ingredients", SUBSTITUT_AUTRE_CATEGORIE);
        }
        Optional<UUID> unite = saisi.uniteId().filter(id -> denree.map(connue -> connue.facteurVersPrincipale(id).isPresent()).orElse(true));
        if (unite.isEmpty()) {
            contexte.motif("ingredients", SUBSTITUT_SANS_CONVERSION);
        }
        Optional<Quantite> quantite = contexte.ligne(() -> Quantite.dIngredient(saisi.quantite().orElse(null),
                unite.map(UniteId::new).orElse(UNITE_PROVISOIRE)));
        if (denree.isEmpty() || !memeCategorie || unite.isEmpty() || quantite.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Substitut(new DenreeId(denree.get().id()), quantite.get()));
    }

    private List<UstensileService> ustensiles(Contexte contexte, List<ModifierBrouillonCommande.UstensileSaisi> saisis) {
        Set<UUID> actuels = new HashSet<>(contexte.actuel().ustensiles().stream().map(ustensile -> ustensile.ustensile().valeur()).toList());
        Set<UUID> enVigueur = saisis.isEmpty() ? Set.of() : references.enVigueur(contexte.locataire(), ReferencesRecette.Usage.USTENSILES);
        List<UstensileService> ustensiles = new ArrayList<>();
        for (ModifierBrouillonCommande.UstensileSaisi saisi : saisis) {
            Optional<UUID> ustensile = saisi.ustensileId().filter(id -> enVigueur.contains(id) || actuels.contains(id));
            if (ustensile.isEmpty()) {
                contexte.motif("ustensiles", USTENSILE_INCONNU);
            }
            if (saisi.nombre().isEmpty()) {
                contexte.motif("ustensiles", NOMBRE_INVALIDE);
            }
            Optional<UstensileService> lu = ustensile.flatMap(id -> saisi.nombre()
                    .flatMap(nombre -> contexte.ligne(() -> new UstensileService(new UstensileId(id), nombre))));
            lu.ifPresent(ustensiles::add);
        }
        return ustensiles;
    }

    private boolean admise(Contexte contexte, ReferencesRecette.Usage usage, UUID valeur, Optional<UUID> actuelle) {
        return actuelle.filter(valeur::equals).isPresent() || references.enVigueur(contexte.locataire(), usage).contains(valeur);
    }

    /** Vide si la saisie est fautive (erreur collectée) ; sinon la valeur, absente si rien n'est saisi. */
    private static <S, T> Optional<Optional<T>> facultatif(ErreursValidation erreurs, Optional<S> saisie,
                                                         Function<S, T> lecture) {
        if (saisie.isEmpty()) {
            return Optional.of(Optional.empty());
        }
        return erreurs.champ(() -> lecture.apply(saisie.get())).map(Optional::of);
    }

    /** Ingrédients et ustensiles validés. */
    private record Lignes(List<Ingredient> ingredients, List<UstensileService> ustensiles) {
    }

    /** Erreur de liste : une seule par motif et par champ, quel que soit le nombre de lignes fautives. */
    private record Motif(String champ, String code) implements Comparable<Motif> {

        @Override
        public int compareTo(Motif autre) {
            return (champ + code).compareTo(autre.champ + autre.code);
        }
    }

    /** Ce que la validation partage : tenant, contenu courant, erreurs de champ et motifs des listes. */
    private record Contexte(LocataireId locataire, ContenuVersion actuel, ErreursValidation erreurs, Set<Motif> motifs) {

        void motif(String champ, String code) {
            motifs.add(new Motif(champ, code));
        }

        /** Construit une valeur de liste ; ses erreurs deviennent des motifs (dédoublonnés). */
        <T> Optional<T> ligne(Supplier<T> construction) {
            try {
                return Optional.of(construction.get());
            } catch (ValidationEchouee refus) {
                refus.erreurs().forEach(erreur -> motif(erreur.champ(), erreur.code()));
                return Optional.empty();
            }
        }

        <S, T> Optional<Optional<T>> facultatif(Optional<S> saisie, Function<S, T> lecture) {
            if (saisie.isEmpty()) {
                return Optional.of(Optional.empty());
            }
            return ligne(() -> lecture.apply(saisie.get())).map(Optional::of);
        }
    }
}
