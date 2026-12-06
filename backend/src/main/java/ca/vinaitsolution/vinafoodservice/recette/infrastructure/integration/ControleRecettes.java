package ca.vinaitsolution.vinafoodservice.recette.infrastructure.integration;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.VersionIncomplete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Contrôle des lignes d'un lot de recettes (VF-29), sans rien écrire : regroupement par mets, fiche lue sur la première ligne
 * (type de plat, portions) et répétée à l'identique ou laissée vide sur les suivantes, ingrédients et étapes validés par les objets
 * valeur du bottin, bornes et complétude d'une version à activer. Une recette dont une ligne est fautive est rejetée entière ; une
 * ligne sans nom de mets ne se rattache à aucune recette et rejette tout le lot, pour qu'aucune recette ne soit reprise incomplète.
 */
public final class ControleRecettes {

    public static final String RECETTE = "recette";
    public static final String TYPE_PLAT = "type_plat";
    public static final String PORTIONS = "portions";
    public static final String DENREE = "denree";
    public static final String QUANTITE = "quantite";
    public static final String UNITE = "unite";
    public static final String ETAPE = "etape";
    static final String TYPE_INCONNU = "recette.type-plat.inconnu";
    static final String FICHE_INCOHERENTE = "recette.reprise.fiche-incoherente";
    static final String DENREE_INCONNUE = "recette.ingredient.denree-inconnue";
    static final String DENREE_REQUISE = "recette.reprise.denree-requise";
    static final String UNITE_INCONNUE = "recette.unite.inconnue";
    static final String UNITE_SANS_CONVERSION = "recette.ingredient.unite-sans-conversion";
    static final String QUANTITE_INVALIDE = "recette.ingredient.quantite-invalide";
    static final String LIGNE_VIDE = "recette.reprise.ligne-vide";
    static final String RECETTE_REJETEE = "recette.reprise.recette-rejetee";
    static final String LIGNE_NON_RATTACHEE = "recette.reprise.ligne-non-rattachee";
    static final String TROP_D_ETAPES = "recette.etapes.trop-nombreuses";

    private final Map<Integer, VerdictRepriseVue> verdicts;
    private final List<RecetteLue> aCreer;

    /** Types de plat et unités en vigueur par code (majuscules), denrées du catalogue par code. */
    public record Referentiels(Map<String, UUID> typesPlat, Map<String, UUID> unites, Map<String, DenreeRepertorieeVue> denrees) {
    }

    /** Recette à créer : nom, type de plat, portions de base, ingrédients et étapes dans l'ordre du fichier. */
    public record RecetteLue(String nom, UUID typePlat, int portions, List<ModifierBrouillonCommande.IngredientSaisi> ingredients,
                             List<String> etapes) {
    }

    private ControleRecettes(Map<Integer, VerdictRepriseVue> verdicts, List<RecetteLue> aCreer) {
        this.verdicts = Map.copyOf(verdicts);
        this.aCreer = List.copyOf(aCreer);
    }

    /** Clé d'unicité d'un mets, celle du bottin. */
    public static String cle(String nom) {
        return NomMets.cle(nom);
    }

    /**
     * @param existe dit si un mets de cette clé est déjà au bottin
     */
    public static ControleRecettes controler(List<LigneRepriseVue> lignes, Referentiels referentiels, boolean activer,
                                             Predicate<String> existe) {
        Map<String, List<LigneRepriseVue>> parMets = new LinkedHashMap<>();
        List<LigneRepriseVue> orphelines = new ArrayList<>();
        lignes.forEach(ligne -> {
            String nom = ligne.valeur(RECETTE);
            if (nom.isBlank()) {
                orphelines.add(ligne);
            } else {
                parMets.computeIfAbsent(cle(nom), cle -> new ArrayList<>()).add(ligne);
            }
        });
        Map<Integer, VerdictRepriseVue> verdicts = new HashMap<>();
        List<RecetteLue> aCreer = new ArrayList<>();
        orphelines.forEach(ligne -> verdicts.put(ligne.numero(), VerdictRepriseVue.rejetee(ligne.numero(), "", erreursOrpheline(ligne))));
        parMets.forEach((cle, recette) -> new Groupe(recette, referentiels, activer).juger(existe.test(cle), !orphelines.isEmpty(),
                verdicts).ifPresent(aCreer::add));
        return new ControleRecettes(verdicts, aCreer);
    }

    private static List<ErreurRepriseVue> erreursOrpheline(LigneRepriseVue ligne) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(ligne.erreursLecture());
        ErreurRepriseVue.lire(erreurs, RECETTE, () -> new NomMets(ligne.valeur(RECETTE)));
        return erreurs;
    }

    /** Verdicts dans l'ordre des lignes reçues. */
    public List<VerdictRepriseVue> verdicts(List<LigneRepriseVue> lignes) {
        return lignes.stream().map(ligne -> verdicts.get(ligne.numero())).toList();
    }

    public List<RecetteLue> aCreer() {
        return aCreer;
    }

    /** Lignes d'un même mets. */
    private static final class Groupe {

        private final List<LigneRepriseVue> lignes;
        private final Referentiels referentiels;
        private final boolean activer;
        private final Map<Integer, List<ErreurRepriseVue>> erreurs = new HashMap<>();
        private final List<ModifierBrouillonCommande.IngredientSaisi> ingredients = new ArrayList<>();
        private final List<String> etapes = new ArrayList<>();

        Groupe(List<LigneRepriseVue> lignes, Referentiels referentiels, boolean activer) {
            this.lignes = lignes;
            this.referentiels = referentiels;
            this.activer = activer;
            lignes.forEach(ligne -> erreurs.put(ligne.numero(), new ArrayList<>(ligne.erreursLecture())));
        }

        /** Verdicts de chaque ligne ; la recette à créer si elle est valide et absente du bottin. */
        Optional<RecetteLue> juger(boolean existe, boolean loteIncomplet, Map<Integer, VerdictRepriseVue> verdicts) {
            LigneRepriseVue premiere = lignes.getFirst();
            Optional<NomMets> nom = ErreurRepriseVue.lire(erreurs(premiere), RECETTE, () -> new NomMets(premiere.valeur(RECETTE)));
            Optional<UUID> type = typePlat(premiere);
            Optional<Portions> portions = portions(premiere);
            lignes.forEach(this::ligne);
            bornes(premiere, loteIncomplet);
            String cle = nom.map(NomMets::valeur).orElse(premiere.valeur(RECETTE));
            boolean rejetee = erreurs.values().stream().anyMatch(liste -> !liste.isEmpty());
            lignes.forEach(ligne -> verdicts.put(ligne.numero(), verdict(ligne, cle, rejetee, existe)));
            if (rejetee || existe) {
                return Optional.empty();
            }
            return Optional.of(new RecetteLue(nom.orElseThrow().valeur(), type.orElseThrow(), portions.orElseThrow().valeur(),
                    ingredients, etapes));
        }

        private VerdictRepriseVue verdict(LigneRepriseVue ligne, String cle, boolean rejetee, boolean existe) {
            if (!rejetee) {
                return existe ? VerdictRepriseVue.inchangee(ligne.numero(), cle) : VerdictRepriseVue.aAppliquer(ligne.numero(), cle);
            }
            List<ErreurRepriseVue> propres = erreurs(ligne);
            return VerdictRepriseVue.rejetee(ligne.numero(), cle, propres.isEmpty() ? List.of(ErreurRepriseVue.surLaLigne(RECETTE_REJETEE))
                    : propres);
        }

        private Optional<UUID> typePlat(LigneRepriseVue premiere) {
            Optional<UUID> type = Optional.ofNullable(referentiels.typesPlat().get(premiere.valeur(TYPE_PLAT).toUpperCase(Locale.ROOT)));
            if (type.isEmpty()) {
                erreurs(premiere).add(ErreurRepriseVue.surLaColonne(TYPE_PLAT, TYPE_INCONNU));
            }
            lignes.stream().skip(1).filter(ligne -> different(ligne, premiere, TYPE_PLAT))
                    .forEach(ligne -> erreurs(ligne).add(ErreurRepriseVue.surLaColonne(TYPE_PLAT, FICHE_INCOHERENTE)));
            return type;
        }

        private Optional<Portions> portions(LigneRepriseVue premiere) {
            Optional<Portions> portions = ErreurRepriseVue.lire(erreurs(premiere), PORTIONS, () -> Portions.lire(entier(premiere
                    .valeur(PORTIONS))));
            lignes.stream().skip(1).filter(ligne -> different(ligne, premiere, PORTIONS))
                    .forEach(ligne -> erreurs(ligne).add(ErreurRepriseVue.surLaColonne(PORTIONS, FICHE_INCOHERENTE)));
            return portions;
        }

        private void ligne(LigneRepriseVue ligne) {
            boolean ingredient = !ligne.valeur(DENREE).isEmpty() || !ligne.valeur(QUANTITE).isEmpty() || !ligne.valeur(UNITE).isEmpty();
            String etape = ligne.valeur(ETAPE);
            if (!ingredient && etape.isEmpty()) {
                erreurs(ligne).add(ErreurRepriseVue.surLaLigne(LIGNE_VIDE));
                return;
            }
            if (ingredient) {
                ingredient(ligne);
            }
            if (!etape.isEmpty()) {
                ErreurRepriseVue.lire(erreurs(ligne), ETAPE, () -> new Etape(etape)).ifPresent(lue -> etapes.add(lue.texte()));
            }
        }

        private void ingredient(LigneRepriseVue ligne) {
            List<ErreurRepriseVue> propres = erreurs(ligne);
            Optional<DenreeRepertorieeVue> denree = Optional.ofNullable(referentiels.denrees().get(ligne.valeur(DENREE)
                    .toUpperCase(Locale.ROOT)));
            if (denree.isEmpty()) {
                propres.add(ErreurRepriseVue.surLaColonne(DENREE, ligne.valeur(DENREE).isEmpty() ? DENREE_REQUISE : DENREE_INCONNUE));
            }
            Optional<UUID> unite = Optional.ofNullable(referentiels.unites().get(ligne.valeur(UNITE).toUpperCase(Locale.ROOT)));
            if (unite.isEmpty()) {
                propres.add(ErreurRepriseVue.surLaColonne(UNITE, UNITE_INCONNUE));
            } else if (denree.isPresent() && !convertible(denree.get(), unite.get())) {
                propres.add(ErreurRepriseVue.surLaColonne(UNITE, UNITE_SANS_CONVERSION));
            }
            Optional<BigDecimal> quantite = decimal(ligne.valeur(QUANTITE)).flatMap(valeur -> ErreurRepriseVue.lire(propres, QUANTITE,
                    () -> Quantite.dIngredient(valeur, new UniteId(unite.orElse(new UUID(0L, 0L)))).valeur()));
            if (decimal(ligne.valeur(QUANTITE)).isEmpty()) {
                propres.add(ErreurRepriseVue.surLaColonne(QUANTITE, QUANTITE_INVALIDE));
            }
            if (denree.isPresent() && unite.isPresent() && quantite.isPresent()) {
                ingredients.add(new ModifierBrouillonCommande.IngredientSaisi(Optional.of(denree.get().id()), quantite,
                        unite, Optional.empty()));
            }
        }

        private void bornes(LigneRepriseVue premiere, boolean loteIncomplet) {
            List<ErreurRepriseVue> propres = erreurs(premiere);
            if (ingredients.size() > ContenuVersion.INGREDIENTS_MAX) {
                propres.add(ErreurRepriseVue.surLaLigne(ContenuVersion.TROP_D_INGREDIENTS));
            }
            if (etapes.size() > Preparation.ETAPES_MAX) {
                propres.add(ErreurRepriseVue.surLaLigne(TROP_D_ETAPES));
            }
            if (activer && (ingredients.isEmpty() || etapes.isEmpty())) {
                propres.add(ErreurRepriseVue.surLaLigne(VersionIncomplete.CODE));
            }
            if (loteIncomplet) {
                propres.add(ErreurRepriseVue.surLaLigne(LIGNE_NON_RATTACHEE));
            }
        }

        private List<ErreurRepriseVue> erreurs(LigneRepriseVue ligne) {
            return erreurs.get(ligne.numero());
        }

        private static boolean different(LigneRepriseVue ligne, LigneRepriseVue premiere, String colonne) {
            String valeur = ligne.valeur(colonne);
            return !valeur.isEmpty() && !valeur.equalsIgnoreCase(premiere.valeur(colonne));
        }

        private static boolean convertible(DenreeRepertorieeVue denree, UUID unite) {
            return denree.unitePrincipaleId().equals(unite) || denree.conversions().containsKey(unite);
        }

        private static Integer entier(String saisie) {
            try {
                return Integer.valueOf(saisie);
            } catch (NumberFormatException illisible) {
                return null;
            }
        }

        private static Optional<BigDecimal> decimal(String saisie) {
            try {
                return Optional.of(new BigDecimal(saisie.replace(',', '.')));
            } catch (NumberFormatException illisible) {
                return Optional.empty();
            }
        }
    }
}
