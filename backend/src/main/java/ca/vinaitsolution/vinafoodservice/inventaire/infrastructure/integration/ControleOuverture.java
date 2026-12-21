package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.CalendrierOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.LotValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.QuantiteValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisationCoutMoyenPondere;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DateOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


/**
 * Contrôle des lignes d'un lot d'inventaire d'ouverture (VF-49), le temps d'une validation ou d'une application : sites où
 * l'utilisateur écrit l'inventaire, unités désignées et denrées actives lus une fois ; lieux de stockage et exploitation lus une
 * fois par site, avec son premier mouvement : une ouverture ne se date pas après lui (VF-64). Chaque erreur d'une ligne est rapportée
 * sur sa colonne, toutes ensemble.
 */
public final class ControleOuverture {

    public static final String SITE = "site";
    public static final String DENREE = "denree";
    public static final String QUANTITE = "quantite";
    public static final String UNITE = "unite";
    public static final String COUT = "cout_unitaire";
    public static final String LIEU = "lieu";
    public static final String NUMERO_LOT = "numero_lot";
    public static final String PEREMPTION = "peremption";

    static final String SITE_INCONNU = "inventaire.reprise.site-inconnu";
    static final String UNITE_INCONNUE = "inventaire.reprise.unite-inconnue";
    static final String QUANTITE_INVALIDE = "inventaire.reprise.quantite-invalide";
    static final String SITE_EN_EXPLOITATION = "inventaire.reprise.site-en-exploitation";
    static final String DOUBLON = "integration.reprise.doublon";
    static final String DATE_INVALIDE = "integration.reprise.date-invalide";
    /** Nombre décimal sans exposant, virgule ou point décimal (les tableurs du client écrivent la virgule). */
    private static final Pattern NOMBRE = Pattern.compile("-?\\d{1,15}(?:[.,]\\d{1,15})?");
    private static final Champ CHAMP_SITE = new Champ(SITE, SITE_INCONNU);
    private static final Champ CHAMP_DENREE = new Champ(DENREE, AjustementValidation.DENREE_INCONNUE);
    private static final Champ CHAMP_UNITE = new Champ(UNITE, UNITE_INCONNUE);

    private final Sources sources;
    private final MouvementRepository mouvements;
    private final LocataireId locataire;
    private final Map<SiteId, Map<String, LieuId>> lieux = new HashMap<>();
    private final Map<SiteId, Boolean> exploites = new HashMap<>();
    private final Map<SiteId, Boolean> dejaOuverts = new HashMap<>();
    private final CalendrierOuverture.Ouverture ouverture;
    private final Set<String> cles = new HashSet<>();

    public ControleOuverture(Sources sources, MouvementRepository mouvements, LocataireId locataire,
                             CalendrierOuverture.Ouverture ouverture) {
        this.sources = sources;
        this.mouvements = mouvements;
        this.locataire = locataire;
        this.ouverture = ouverture;
    }

    /** Un verdict par ligne, dans l'ordre. */
    public List<LigneOuverture> controler(List<LigneRepriseVue> lignes) {
        Referentiels referentiels = referentiels(lignes);
        return lignes.stream().map(ligne -> controler(ligne, referentiels)).toList();
    }

    private LigneOuverture controler(LigneRepriseVue ligne, Referentiels referentiels) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(ligne.erreursLecture());
        Saisie saisie = new Saisie(trouver(referentiels.sites(), ligne, CHAMP_SITE, erreurs),
                trouver(referentiels.denrees(), ligne, CHAMP_DENREE, erreurs), trouver(referentiels.unites(), ligne, CHAMP_UNITE, erreurs),
                quantite(ligne.valeur(QUANTITE), erreurs), cout(ligne.valeur(COUT), erreurs));
        Optional<CaracteristiquesLot> lot = lot(ligne, saisie.site().map(SiteRepris::id), erreurs);
        verifierConversion(saisie, erreurs);
        String cle = cle(ligne, lot);
        if (saisie.site().isPresent() && saisie.denree().isPresent() && !cles.add(cle)) {
            erreurs.add(ErreurRepriseVue.surLaColonne(DENREE, DOUBLON));
        }
        if (!erreurs.isEmpty()) {
            return new LigneOuverture(VerdictRepriseVue.rejetee(ligne.numero(), cle, erreurs), Optional.empty());
        }
        LigneOuverture.Entree entree = entree(saisie, lot.orElseThrow());
        return new LigneOuverture(verdict(ligne.numero(), cle, entree, saisie.site().orElseThrow()), Optional.of(entree));
    }

    /** Déjà présente si la clé est déjà reprise, quelle que soit la date ; sinon refusée ou à appliquer. */
    private VerdictRepriseVue verdict(int numero, String cle, LigneOuverture.Entree entree, SiteRepris site) {
        if (mouvements.existe(locataire, entree.site(), entree.origine(), entree.denree())) {
            return VerdictRepriseVue.inchangee(numero, cle);
        }
        return refus(site).map(erreur -> VerdictRepriseVue.rejetee(numero, cle, List.of(erreur)))
                .orElseGet(() -> VerdictRepriseVue.aAppliquer(numero, cle));
    }

    /** Site déjà exploité, période close depuis la validation du lot, ou premier mouvement d'un jour antérieur à l'ouverture. */
    private Optional<ErreurRepriseVue> refus(SiteRepris site) {
        if (exploites.computeIfAbsent(site.id(), lu -> mouvements.aUnMouvementHors(locataire, lu, TypeOrigine.REPRISE))) {
            return Optional.of(ErreurRepriseVue.surLaColonne(SITE, SITE_EN_EXPLOITATION));
        }
        if (ouverture.estClose()) {
            return Optional.of(ErreurRepriseVue.surLaLigne(DateOuverture.PERIODE_CLOSE));
        }
        return dejaOuverts.computeIfAbsent(site.id(), lu -> mouvements.premierMouvement(locataire, lu)
                .filter(premier -> ouverture.date().suit(premier, site.fuseau())).isPresent())
                ? Optional.of(ErreurRepriseVue.surLaColonne(SITE, DateOuverture.POSTERIEURE)) : Optional.empty();
    }

    private LigneOuverture.Entree entree(Saisie saisie, CaracteristiquesLot lot) {
        SiteRepris repris = saisie.site().orElseThrow();
        SiteId site = repris.id();
        DenreeId denree = new DenreeId(saisie.denree().orElseThrow().id());
        UUID origine = UUID.nameUUIDFromBytes(("reprise:" + site.valeur() + ":" + denree.valeur() + ":" + lot.numero().orElse(""))
                .getBytes(StandardCharsets.UTF_8));
        return new LigneOuverture.Entree(site, denree, new QuantiteSaisie(saisie.quantite(), saisie.unite()), saisie.cout().orElseThrow(),
                lot, new OrigineMouvement(TypeOrigine.REPRISE, origine), ouverture.date().moment(repris.fuseau()));
    }

    /** Unité convertible pour la denrée, quantité encore dans les bornes et coût par unité principale borné, une fois converties. */
    private static void verifierConversion(Saisie saisie, List<ErreurRepriseVue> erreurs) {
        if (saisie.denree().isEmpty() || saisie.unite().isEmpty() || saisie.quantite().isEmpty()) {
            return;
        }
        BigDecimal quantite = saisie.quantite().get();
        Optional<BigDecimal> convertie = saisie.denree().get().conversions().enUnitePrincipale(quantite, saisie.unite().get());
        if (convertie.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(UNITE, QuantiteValidation.UNITE_INCONVERTIBLE));
        } else if (!BornesQuantite.estPositive(convertie)) {
            erreurs.add(ErreurRepriseVue.surLaColonne(QUANTITE, QUANTITE_INVALIDE));
        } else if (saisie.cout().map(cout -> cout.multiply(quantite).divide(convertie.get(), Position.DECIMALES_COUT, RoundingMode.HALF_UP))
                .filter(parUnitePrincipale -> parUnitePrincipale.compareTo(PolitiqueValorisationCoutMoyenPondere.COUT_MAXIMAL) > 0)
                .isPresent()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(COUT, PolitiqueValorisationCoutMoyenPondere.COUT_INVALIDE));
        }
    }

    private static Optional<BigDecimal> quantite(String saisie, List<ErreurRepriseVue> erreurs) {
        Optional<BigDecimal> quantite = nombre(saisie).filter(valeur -> BornesQuantite.estPositive(Optional.of(valeur)));
        if (quantite.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(QUANTITE, QUANTITE_INVALIDE));
        }
        return quantite;
    }

    private static Optional<BigDecimal> cout(String saisie, List<ErreurRepriseVue> erreurs) {
        if (saisie.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(COUT, PolitiqueValorisationCoutMoyenPondere.COUT_REQUIS));
            return Optional.empty();
        }
        Optional<BigDecimal> cout = nombre(saisie).filter(valeur -> valeur.signum() >= 0
                && valeur.compareTo(PolitiqueValorisationCoutMoyenPondere.COUT_MAXIMAL) <= 0);
        if (cout.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(COUT, PolitiqueValorisationCoutMoyenPondere.COUT_INVALIDE));
        }
        return cout;
    }

    private static Optional<BigDecimal> nombre(String saisie) {
        return NOMBRE.matcher(saisie).matches() ? Optional.of(new BigDecimal(saisie.replace(',', '.'))) : Optional.empty();
    }

    /** Lot de la ligne (sans numéro ni péremption, il n'en crée aucun) ; vide si le numéro est trop long. */
    private Optional<CaracteristiquesLot> lot(LigneRepriseVue ligne, Optional<SiteId> site, List<ErreurRepriseVue> erreurs) {
        Optional<LieuId> lieu = site.flatMap(connu -> lieu(connu, ligne.valeur(LIEU), erreurs));
        Optional<LocalDate> peremption = peremption(ligne.valeur(PEREMPTION), erreurs);
        return ErreurRepriseVue.lire(erreurs, NUMERO_LOT, () -> new CaracteristiquesLot(peremption, Optional.of(ligne.valeur(NUMERO_LOT)),
                lieu));
    }

    private Optional<LieuId> lieu(SiteId site, String code, List<ErreurRepriseVue> erreurs) {
        if (code.isEmpty()) {
            return Optional.empty();
        }
        Optional<LieuId> lieu = Optional.ofNullable(lieux.computeIfAbsent(site, connu -> sources.lieux().lieux(locataire, connu).stream()
                .collect(Collectors.toMap(candidat -> majuscules(candidat.code()), candidat -> new LieuId(candidat.id()),
                        (premier, second) -> premier))).get(majuscules(code)));
        if (lieu.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(LIEU, LotValidation.LIEU_INCONNU));
        }
        return lieu;
    }

    private static Optional<LocalDate> peremption(String saisie, List<ErreurRepriseVue> erreurs) {
        if (saisie.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(saisie));
        } catch (DateTimeParseException illisible) {
            erreurs.add(ErreurRepriseVue.surLaColonne(PEREMPTION, DATE_INVALIDE));
            return Optional.empty();
        }
    }

    /** Site, denrée et numéro de lot tels que saisis (codes en majuscules). */
    private static String cle(LigneRepriseVue ligne, Optional<CaracteristiquesLot> lot) {
        String numero = lot.flatMap(CaracteristiquesLot::numero).map(texte -> "/" + texte).orElse("");
        return majuscules(ligne.valeur(SITE)) + "/" + majuscules(ligne.valeur(DENREE)) + numero;
    }

    private static <T> Optional<T> trouver(Map<String, T> parCode, LigneRepriseVue ligne, Champ champ, List<ErreurRepriseVue> erreurs) {
        Optional<T> trouve = Optional.ofNullable(parCode.get(majuscules(ligne.valeur(champ.colonne()))));
        if (trouve.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(champ.colonne(), champ.erreur()));
        }
        return trouve;
    }

    /** Sites où l'utilisateur écrit l'inventaire, unités en vigueur, denrées actives citées : chacun par son code en majuscules. */
    private Referentiels referentiels(List<LigneRepriseVue> lignes) {
        Map<String, SiteRepris> sites = sources.contexte().sites().sites(locataire).stream()
                .filter(site -> sources.contexte().autorise(new SiteId(site.id()), PermissionInventaire.ECRIRE))
                .collect(Collectors.toMap(site -> majuscules(site.code()), site -> new SiteRepris(new SiteId(site.id()),
                        ZoneId.of(site.fuseau())), (premier, second) -> premier));
        Map<String, UniteId> unites = sources.references().valeurs(locataire, RoleReference.UNITES).stream()
                .filter(ReferenceInventaireVue::estEnVigueur)
                .collect(Collectors.toMap(unite -> majuscules(unite.code()), unite -> new UniteId(unite.id()), (premier, second) -> premier));
        Set<String> codes = lignes.stream().map(ligne -> majuscules(ligne.valeur(DENREE))).filter(code -> !code.isEmpty())
                .collect(Collectors.toSet());
        Map<String, DenreeInventaireVue> denrees = sources.denrees().parCodes(locataire, codes).values().stream()
                .filter(DenreeInventaireVue::estActive).collect(Collectors.toMap(denree -> majuscules(denree.code()), Function.identity()));
        return new Referentiels(sites, unites, denrees);
    }

    private static String majuscules(String code) {
        return code.toUpperCase(Locale.ROOT);
    }

    /** Lectures qu'exige le contrôle d'une ligne : sites et portée, lieux de stockage, unités désignées, denrées du catalogue. */
    public record Sources(ContexteInventaire contexte, LieuxInventaire lieux, ReferencesInventaire references, DenreesInventaire denrees) {

        public Sources {
            Objects.requireNonNull(contexte, "contexte");
            Objects.requireNonNull(lieux, "lieux");
            Objects.requireNonNull(references, "references");
            Objects.requireNonNull(denrees, "denrees");
        }
    }

    /** Colonne d'une référence désignée par son code, et l'erreur d'un code inconnu. */
    private record Champ(String colonne, String erreur) {
    }

    /** Site du lot et son fuseau, où commence le jour d'ouverture. */
    private record SiteRepris(SiteId id, ZoneId fuseau) {
    }

    private record Referentiels(Map<String, SiteRepris> sites, Map<String, UniteId> unites, Map<String, DenreeInventaireVue> denrees) {
    }

    /** Valeurs lues d'une ligne ; chacune vide si elle est refusée. */
    private record Saisie(Optional<SiteRepris> site, Optional<DenreeInventaireVue> denree, Optional<UniteId> unite,
                          Optional<BigDecimal> quantite, Optional<BigDecimal> cout) {
    }
}
