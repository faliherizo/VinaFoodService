package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ChargerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reprise des prix des fournisseurs (VF-29, EF-59 ; ADR 0136) : une ligne par prix, clé naturelle = fournisseur, code produit et
 * date d'entrée en vigueur. Les lignes valides d'un même fournisseur à une même date forment une liste de prix chargée par la
 * commande publiée de la tarification (VF-03) : le prix s'ajoute sans rien écraser et une variation au-delà du seuil du tenant
 * reste en quarantaine, comme pour toute liste. Un prix égal au prix en vigueur à cette date est déjà présent : il ne s'ajoute pas,
 * et rejouer le lot ne charge aucune liste.
 */
public class ReprisePrixAdaptateur implements CibleReprise {

    static final String TYPE = "prix";
    static final String FOURNISSEUR = "fournisseur";
    static final String CODE = "code_produit";
    static final String PRIX = "prix";
    static final String DATE = "en_vigueur_le";
    static final String DOUBLON = "integration.reprise.doublon";
    static final String DATE_INVALIDE = "integration.reprise.date-invalide";
    static final String FOURNISSEUR_INCONNU = "tarification.liste.fournisseur-inconnu";
    static final String DATE_HORS_BORNES = "tarification.liste.date-hors-bornes";
    static final String ARTICLE_INCONNU = "tarification.ligne.article-inconnu";
    static final String PRIX_INVALIDE = "tarification.ligne.prix-invalide";
    /** Borne de la date d'entrée en vigueur d'une liste de prix (VF-03, CA-3). */
    static final long ECART_MAXIMAL_JOURS = 366;
    private static final GabaritRepriseVue GABARIT = new GabaritRepriseVue(TYPE, 2, List.of(
            new ColonneRepriseVue(FOURNISSEUR, "supplier", true), new ColonneRepriseVue(CODE, "product_code", true),
            new ColonneRepriseVue(PRIX, "price", true), new ColonneRepriseVue(DATE, "effective_date", true)),
            FOURNISSEUR + "+" + CODE + "+" + DATE);

    private final ChargerListePrixGestionnaire.Sources sources;
    private final ChargerListePrixGestionnaire chargement;
    private final Horloge horloge;

    public ReprisePrixAdaptateur(ChargerListePrixGestionnaire.Sources sources, ChargerListePrixGestionnaire chargement,
                                 Horloge horloge) {
        this.sources = sources;
        this.chargement = chargement;
        this.horloge = horloge;
    }

    @Override
    public GabaritRepriseVue gabarit() {
        return GABARIT;
    }

    @Override
    public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options) {
        return controler(locataire, lignes).stream().map(Controle::verdict).toList();
    }

    @Override
    public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur) {
        List<Controle> controles = controler(locataire, lignes);
        Map<Liste, List<Controle>> listes = controles.stream().filter(controle -> controle.verdict().statut()
                == VerdictRepriseVue.Statut.A_APPLIQUER).collect(Collectors.groupingBy(Controle::liste, LinkedHashMap::new,
                Collectors.toList()));
        listes.forEach((liste, prix) -> chargement.traiter(new ChargerListePrixCommande(locataire, new ChargerListePrixCommande.Saisie(
                Optional.of(liste.fournisseur()), Optional.of(liste.date()), fichier(prix)), auteur)));
        return controles.stream().map(controle -> controle.verdict().statut() == VerdictRepriseVue.Statut.A_APPLIQUER
                ? VerdictRepriseVue.appliquee(controle.verdict().numero(), controle.verdict().cle()) : controle.verdict()).toList();
    }

    /** Liste de prix au format de VF-03 (code_produit;prix), codes cités : rien ne s'y lit comme un séparateur. */
    private static byte[] fichier(List<Controle> prix) {
        return prix.stream().map(controle -> "\"" + controle.code().replace("\"", "\"\"") + "\";" + controle.montant().valeur().toPlainString())
                .collect(Collectors.joining("\n", "code_produit;prix\n", "\n")).getBytes(StandardCharsets.UTF_8);
    }

    private List<Controle> controler(LocataireId locataire, List<LigneRepriseVue> lignes) {
        Map<String, UUID> fournisseurs = sources.references().fournisseurs(locataire).stream().collect(Collectors.toMap(
                fournisseur -> fournisseur.code().toUpperCase(Locale.ROOT), ReferenceVue::id, (premier, second) -> premier));
        List<Lue> lues = lignes.stream().map(ligne -> lire(ligne, fournisseurs)).toList();
        Map<UUID, Map<String, ArticleRetenu>> articles = articles(locataire, lues);
        Set<String> vues = new HashSet<>();
        List<Controle> controles = lues.stream().map(lue -> juger(lue, articles, vues)).toList();
        Map<LocalDate, Map<ArticleId, Montant>> enVigueur = enVigueur(locataire, controles);
        return controles.stream().map(controle -> controle.article() != null && controle.montant().equals(enVigueur
                .get(controle.liste().date()).get(controle.article())) ? controle.inchangee() : controle).toList();
    }

    /** Prix en vigueur des articles à appliquer, à leur date : une lecture par date. */
    private Map<LocalDate, Map<ArticleId, Montant>> enVigueur(LocataireId locataire, List<Controle> controles) {
        Map<LocalDate, Set<ArticleId>> parDate = controles.stream().filter(controle -> controle.article() != null).collect(
                Collectors.groupingBy(controle -> controle.liste().date(), Collectors.mapping(Controle::article, Collectors.toSet())));
        return parDate.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entree -> sources.prix().prix(locataire, entree.getValue(), entree.getKey())));
    }

    private Lue lire(LigneRepriseVue ligne, Map<String, UUID> fournisseurs) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(ligne.erreursLecture());
        Optional<UUID> fournisseur = Optional.ofNullable(fournisseurs.get(ligne.valeur(FOURNISSEUR).toUpperCase(Locale.ROOT)));
        if (fournisseur.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(FOURNISSEUR, FOURNISSEUR_INCONNU));
        }
        Optional<Montant> montant = Montant.lire(ligne.valeur(PRIX));
        if (montant.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(PRIX, PRIX_INVALIDE));
        }
        Optional<LocalDate> date = date(ligne.valeur(DATE), erreurs);
        String cle = ligne.valeur(FOURNISSEUR).toUpperCase(Locale.ROOT) + "/" + ligne.valeur(CODE) + "/" + ligne.valeur(DATE);
        return new Lue(ligne.numero(), cle, ligne.valeur(CODE), new Saisie(fournisseur, montant, date), erreurs);
    }

    private Optional<LocalDate> date(String saisie, List<ErreurRepriseVue> erreurs) {
        try {
            LocalDate date = LocalDate.parse(saisie);
            if (Math.abs(ChronoUnit.DAYS.between(horloge.aujourdhui(), date)) > ECART_MAXIMAL_JOURS) {
                erreurs.add(ErreurRepriseVue.surLaColonne(DATE, DATE_HORS_BORNES));
                return Optional.empty();
            }
            return Optional.of(date);
        } catch (DateTimeParseException illisible) {
            erreurs.add(ErreurRepriseVue.surLaColonne(DATE, DATE_INVALIDE));
            return Optional.empty();
        }
    }

    /** Articles actifs de chaque fournisseur lu, par code : une lecture par fournisseur. */
    private Map<UUID, Map<String, ArticleRetenu>> articles(LocataireId locataire, List<Lue> lues) {
        Map<UUID, Set<String>> codes = lues.stream().filter(lue -> lue.saisie().fournisseur().isPresent()).collect(Collectors.groupingBy(
                lue -> lue.saisie().fournisseur().orElseThrow(), Collectors.mapping(Lue::code, Collectors.toSet())));
        return codes.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entree -> sources.articles()
                .actifsParCode(locataire, new FournisseurId(entree.getKey()), entree.getValue())));
    }

    private static Controle juger(Lue lue, Map<UUID, Map<String, ArticleRetenu>> articles, Set<String> vues) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(lue.erreurs());
        Optional<ArticleRetenu> article = lue.saisie().fournisseur().map(articles::get).map(parCode -> parCode.get(lue.code()));
        if (lue.saisie().fournisseur().isPresent() && article.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(CODE, ARTICLE_INCONNU));
        }
        if (!vues.add(lue.cle())) {
            erreurs.add(ErreurRepriseVue.surLaColonne(CODE, DOUBLON));
        }
        if (!erreurs.isEmpty()) {
            return new Controle(VerdictRepriseVue.rejetee(lue.numero(), lue.cle(), erreurs), null, null, new Prix(lue.code(), null));
        }
        return new Controle(VerdictRepriseVue.aAppliquer(lue.numero(), lue.cle()), new Liste(lue.saisie().fournisseur().orElseThrow(),
                lue.saisie().date().orElseThrow()), article.orElseThrow().article(), new Prix(lue.code(), lue.saisie().montant()
                .orElseThrow()));
    }

    /** Fournisseur, montant et date, chacun absent s'il est refusé. */
    private record Saisie(Optional<UUID> fournisseur, Optional<Montant> montant, Optional<LocalDate> date) {
    }

    /** Ligne lue : numéro, clé naturelle, code produit, saisie et erreurs déjà trouvées. */
    private record Lue(int numero, String cle, String code, Saisie saisie, List<ErreurRepriseVue> erreurs) {
    }

    /** Liste de prix à charger : un fournisseur, une date. */
    private record Liste(UUID fournisseur, LocalDate date) {
    }

    /** Code produit lu et montant retenu (absent si la ligne est rejetée). */
    private record Prix(String code, Montant montant) {
    }

    /** Verdict d'une ligne et, si elle est valide, sa liste, son article et son prix. */
    private record Controle(VerdictRepriseVue verdict, Liste liste, ArticleId article, Prix prix) {

        String code() {
            return prix.code();
        }

        Montant montant() {
            return prix.montant();
        }

        Controle inchangee() {
            return new Controle(VerdictRepriseVue.inchangee(verdict.numero(), verdict.cle()), liste, article, prix);
        }
    }
}
