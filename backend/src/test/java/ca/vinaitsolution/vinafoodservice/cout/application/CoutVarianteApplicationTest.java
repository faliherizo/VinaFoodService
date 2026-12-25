package ca.vinaitsolution.vinafoodservice.cout.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsVariantesPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutVarianteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsSelectionRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutVarianteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsSelectionGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutLotVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutVariantePublieVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteChiffreeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteDemandeeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CauseSansCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.BornesIntervalleRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CompositionsCoutFixes;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur.CoutsVariantesPubliesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/**
 * Coût d'une version et de sa variante, coût du lot et coût d'une page du bottin (VF-88, EF-02, EF-05, EF-08) sur doublures : mêmes
 * règles de prix que le coût des recettes, portée, bornes des demandes, devise de tenue.
 */
class CoutVarianteApplicationTest {

    private static final LocataireId LOCATAIRE = new LocataireId(new UUID(0xC8, 1));
    private static final UUID SITE = new UUID(0xC8, 2);
    private static final UUID AUTRE_SITE = new UUID(0xC8, 3);
    private static final UUID NORD = new UUID(0xC8, 4);
    private static final UUID POULET = new UUID(0xC8, 5);
    private static final UUID TOFU = new UUID(0xC8, 6);
    private static final UUID DINDE = new UUID(0xC8, 7);
    private static final UUID KG = new UUID(0xC8, 8);
    private static final UUID CASSEROLE = new UUID(0xC8, 9);
    private static final UUID SAUTE = new UUID(0xC8, 10);
    private static final UUID GRATIN = new UUID(0xC8, 11);
    private static final SitesCout SITES_DU_TENANT = (locataire, site) -> site.valeur().equals(SITE);
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUTRE_SITE_SEULEMENT = permission -> Optional.of(Set.of(AUTRE_SITE));
    private static final Instant MAINTENANT = Instant.parse("2026-12-04T15:00:00Z");

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final List<LocalDate> joursDesPrix = new ArrayList<>();
    private final List<Set<DenreeId>> denreesDesOffres = new ArrayList<>();
    /** Sauté (v2, 10 portions) : 1,5 kg de poulet (substituts : 1,2 kg de tofu, 1,5 kg de dinde) ; Gratin (v1, 4 portions) : 1 kg de poulet. */
    private final CompositionsCoutFixes compositions = new CompositionsCoutFixes(List.of(
            new CompositionVue(SAUTE, "Sauté", CASSEROLE, 2, 10, List.of(new CompositionVue.Ingredient(1, POULET, new BigDecimal("1.5"), KG))),
            new CompositionVue(GRATIN, "Gratin", CASSEROLE, 1, 4, List.of(new CompositionVue.Ingredient(1, POULET, BigDecimal.ONE, KG)))),
            Map.of(TOFU, new BigDecimal("1.2"), DINDE, new BigDecimal("1.5")));

    @Test
    void doitChiffrerLaVersionTellePrevueEtSonLotAuxPortionsDeBase() {
        // Act
        CoutLotVue lot = variante(TOUT_LE_TENANT).traiter(requete(Map.of(), Optional.empty())).orElseThrow();

        // Assert
        assertThat(lot.cout().recette()).isEqualTo(new CoutRecetteVue.Recette(SAUTE, "Sauté", CASSEROLE, 2, 10));
        assertThat(lot.cout().montants()).isEqualTo(new CoutRecetteVue.Montants(new BigDecimal("7.46"), new BigDecimal("0.75"), false,
                "EUR"));
        assertThat(lot.portions()).isEqualTo(10);
        assertThat(lot.coutLot()).isEqualTo(new BigDecimal("7.46"));
        assertThat(joursDesPrix).containsOnly(horloge.aujourdhui());
    }

    @Test
    void doitRecalculerLeCoutDeLaVarianteAuPrixEtALaQuantiteDuSubstitut() {
        // Act
        CoutLotVue lot = variante(TOUT_LE_TENANT).traiter(requete(Map.of(1, TOFU), Optional.empty())).orElseThrow();

        // Assert
        LigneCoutVue ligne = lot.cout().lignes().getFirst();
        assertThat(ligne.denree().id()).isEqualTo(TOFU);
        assertThat(ligne.denree().quantite()).contains(new BigDecimal("1.2"));
        assertThat(ligne.offre()).get().extracting(offre -> offre.codeProduit()).isEqualTo("T-1");
        assertThat(lot.cout().montants().cout()).isEqualTo(new BigDecimal("4.80"));
        assertThat(lot.cout().montants().coutParPortion()).isEqualTo(new BigDecimal("0.48"));
        assertThat(denreesDesOffres).containsExactly(Set.of(new DenreeId(TOFU)));
    }

    @Test
    void doitRendreUneVarianteSansPrixAuSitePartielleSansLaCompterAZero() {
        // Act
        CoutLotVue lot = variante(TOUT_LE_TENANT).traiter(requete(Map.of(1, DINDE), Optional.of(20))).orElseThrow();

        // Assert
        assertThat(lot.cout().montants().estPartiel()).isTrue();
        assertThat(lot.cout().intervalle()).isEmpty();
        assertThat(lot.cout().lignes()).extracting(LigneCoutVue::cause).containsExactly(Optional.of(CauseSansCout.SANS_PRIX));
        assertThat(lot.coutLot()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void doitChiffrerLeLotDesPortionsAProduireSurLaSommeExacte() {
        // Arrange
        CoutVarianteRequete requete = new CoutVarianteRequete(LOCATAIRE, new SiteId(SITE), Optional.of(LocalDate.of(2026, 12, 1)),
                new CompositionsCout.Variante(SAUTE, 2, Map.of()), Optional.of(148));

        // Act
        CoutLotVue lot = variante(TOUT_LE_TENANT).traiter(requete).orElseThrow();

        // Assert
        assertThat(lot.portions()).isEqualTo(148);
        assertThat(lot.coutLot()).isEqualTo(new BigDecimal("110.38"));
        assertThat(joursDesPrix).containsOnly(LocalDate.of(2026, 12, 1));
    }

    @Test
    void doitRefuserUnChoixQuiNEstPasUnSubstitutDeclare() {
        // Arrange
        CoutVarianteGestionnaire gestionnaire = variante(TOUT_LE_TENANT);
        CoutVarianteRequete requete = requete(Map.of(1, new UUID(0xC8, 99)), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(requete))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.non-prevue"));
    }

    @Test
    void doitRendreVideUneVersionInconnueSansLireLesPrix() {
        // Arrange
        CoutVarianteRequete requete = new CoutVarianteRequete(LOCATAIRE, new SiteId(SITE), Optional.empty(),
                new CompositionsCout.Variante(SAUTE, 9, Map.of()), Optional.empty());

        // Act
        Optional<CoutLotVue> lot = variante(TOUT_LE_TENANT).traiter(requete);

        // Assert
        assertThat(lot).isEmpty();
        assertThat(joursDesPrix).isEmpty();
    }

    @Test
    void doitRendreIntrouvableLeCoutDUneVarianteAUnSiteHorsDeLaPortee() {
        // Arrange
        CoutVarianteGestionnaire gestionnaire = variante(AUTRE_SITE_SEULEMENT);
        CoutVarianteRequete requete = requete(Map.of(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(SiteCoutIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100_001})
    void doitRefuserDesPortionsAProduireHorsBornes(int portions) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> requete(Map.of(), Optional.of(portions)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("portions", CoutVarianteRequete.PORTIONS_INVALIDES));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100_000})
    void doitAdmettreLesPortionsAuxBornes(int portions) {
        // Act
        CoutVarianteRequete requete = requete(Map.of(), Optional.of(portions));

        // Assert
        assertThat(requete.portions()).contains(portions);
    }

    @Test
    void doitChiffrerLesRecettesDUnePageDuBottinEnUneLectureGroupee() {
        // Arrange
        Set<UUID> page = Set.of(SAUTE, GRATIN, new UUID(0xC8, 98));

        // Act
        List<CoutRecetteVue> couts = selection(TOUT_LE_TENANT).traiter(new CoutsSelectionRequete(LOCATAIRE, new SiteId(SITE),
                Optional.empty(), page));

        // Assert
        assertThat(couts).extracting(cout -> cout.recette().nom()).containsExactly("Gratin", "Sauté");
        assertThat(couts).extracting(cout -> cout.montants().coutParPortion())
                .containsExactly(new BigDecimal("1.24"), new BigDecimal("0.75"));
        assertThat(compositions.lecturesParIdentifiants()).containsExactly(page);
        assertThat(denreesDesOffres).hasSize(1);
    }

    @Test
    void doitRendreIntrouvableLeCoutDUnePageAUnSiteHorsDeLaPortee() {
        // Arrange
        CoutsSelectionGestionnaire gestionnaire = selection(AUTRE_SITE_SEULEMENT);
        CoutsSelectionRequete requete = new CoutsSelectionRequete(LOCATAIRE, new SiteId(SITE), Optional.empty(), Set.of(SAUTE));

        // Act & Assert
        assertThatExceptionOfType(SiteCoutIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 101})
    void doitRefuserUnePageSansRecetteOuPlusGrandeQueLaPagination(int nombre) {
        // Arrange
        Set<UUID> recettes = new HashSet<>(IntStream.range(0, nombre).mapToObj(rang -> new UUID(0xC9, rang)).toList());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new CoutsSelectionRequete(LOCATAIRE, new SiteId(SITE), Optional.empty(), recettes))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("recetteId", CoutsSelectionRequete.SELECTION_INVALIDE));
    }

    @Test
    void doitAdmettreCentRecettesParPage() {
        // Arrange
        Set<UUID> recettes = new HashSet<>(IntStream.range(0, 100).mapToObj(rang -> new UUID(0xC9, rang)).toList());

        // Act
        CoutsSelectionRequete requete = new CoutsSelectionRequete(LOCATAIRE, new SiteId(SITE), Optional.empty(), recettes);

        // Assert
        assertThat(requete.recettes()).hasSize(CoutsSelectionRequete.RECETTES_MAX);
    }

    @ParameterizedTest
    @MethodSource("demandesIncompletes")
    void doitExigerChaqueElementDeLaDemande(ThrowingCallable demande) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(demande);
    }

    static Stream<ThrowingCallable> demandesIncompletes() {
        SiteId site = new SiteId(SITE);
        CompositionsCout.Variante variante = new CompositionsCout.Variante(SAUTE, 1, Map.of());
        return Stream.of(() -> new CoutsSelectionRequete(null, site, Optional.empty(), Set.of(SAUTE)),
                () -> new CoutsSelectionRequete(LOCATAIRE, null, Optional.empty(), Set.of(SAUTE)),
                () -> new CoutsSelectionRequete(LOCATAIRE, site, null, Set.of(SAUTE)),
                () -> new CoutVarianteRequete(null, site, Optional.empty(), variante, Optional.empty()),
                () -> new CoutVarianteRequete(LOCATAIRE, null, Optional.empty(), variante, Optional.empty()),
                () -> new CoutVarianteRequete(LOCATAIRE, site, null, variante, Optional.empty()),
                () -> new CoutVarianteRequete(LOCATAIRE, site, Optional.empty(), null, Optional.empty()),
                () -> new CoutVarianteRequete(LOCATAIRE, site, Optional.empty(), variante, null),
                () -> new CompositionsCout.Variante(null, 1, Map.of()),
                () -> new CoutLotVue(null, 1, BigDecimal.ONE));
    }

    @Test
    void doitChiffrerLesVariantesServiesEnUnePreparationEtDireCellesQuiNeSAppliquentPas() {
        // Arrange
        List<VarianteDemandeeVue> servies = List.of(new VarianteDemandeeVue(SAUTE, Map.of(1, TOFU)),
                new VarianteDemandeeVue(SAUTE, Map.of(1, UUID.randomUUID())),
                new VarianteDemandeeVue(UUID.randomUUID(), Map.of(1, TOFU)), new VarianteDemandeeVue(GRATIN, Map.of()));

        // Act
        List<VarianteChiffreeVue> chiffrees = chiffrage().chiffrerVariantesServies(LOCATAIRE, new SiteId(SITE), LocalDate.parse("2026-12-04"),
                servies);

        // Assert
        assertThat(chiffrees).extracting(chiffree -> chiffree.lue().etat()).containsExactly(VarianteServieLueVue.Etat.APPLICABLE,
                VarianteServieLueVue.Etat.NON_PREVUE, VarianteServieLueVue.Etat.SANS_VERSION_ACTIVE, VarianteServieLueVue.Etat.APPLICABLE);
        assertThat(chiffrees.getFirst().cout()).get().extracting(cout -> cout.montants().coutParPortion())
                .isEqualTo(new BigDecimal("0.48"));
        assertThat(chiffrees.get(1).cout()).isEmpty();
        assertThat(chiffrees.get(2).cout()).isEmpty();
        assertThat(joursDesPrix).containsExactly(LocalDate.parse("2026-12-04"));
        assertThat(denreesDesOffres).containsExactly(Set.of(new DenreeId(TOFU), new DenreeId(POULET)));
    }

    @Test
    void doitNeLireAucunPrixQuandAucuneVarianteServieNeSApplique() {
        // Act
        List<VarianteChiffreeVue> chiffrees = chiffrage().chiffrerVariantesServies(LOCATAIRE, new SiteId(SITE), LocalDate.parse("2026-12-04"),
                List.of(new VarianteDemandeeVue(SAUTE, Map.of(2, TOFU))));

        // Assert
        assertThat(chiffrees).singleElement().satisfies(chiffree -> assertThat(chiffree.cout()).isEmpty());
        assertThat(joursDesPrix).isEmpty();
    }

    @Test
    void doitPublierLeCoutDesVariantesServiesDansLOrdreDemande() {
        // Arrange
        CoutsVariantesPubliesAdaptateur publies = new CoutsVariantesPubliesAdaptateur(chiffrage());
        CoutsVariantesPublies.Demande demande = new CoutsVariantesPublies.Demande(SITE, LocalDate.parse("2026-12-04"),
                List.of(new CoutsVariantesPublies.Variante(SAUTE, Map.of(1, TOFU)), new CoutsVariantesPublies.Variante(GRATIN,
                        Map.of(1, UUID.randomUUID()))));

        // Act
        List<CoutVariantePublieVue> lus = publies.variantes(LOCATAIRE, demande);

        // Assert
        assertThat(lus).extracting(CoutVariantePublieVue::recetteId, CoutVariantePublieVue::etat, lu -> lu.cout().isPresent())
                .containsExactly(tuple(SAUTE, "APPLICABLE", true), tuple(GRATIN, "NON_PREVUE", false));
        assertThat(lus.getFirst().choix()).isEqualTo(Map.of(1, TOFU));
        assertThat(publies.variantes(LOCATAIRE, new CoutsVariantesPublies.Demande(SITE, LocalDate.parse("2026-12-04"), List.of())))
                .isEmpty();
    }

    @Test
    void doitRefuserUneDemandeDeVariantesTropVaste() {
        // Arrange
        List<CoutsVariantesPublies.Variante> trop = IntStream.rangeClosed(0, CoutsPublies.RECETTES_MAX)
                .mapToObj(rang -> new CoutsVariantesPublies.Variante(UUID.randomUUID(), Map.of())).toList();
        LocalDate jour = LocalDate.parse("2026-12-04");

        // Act & Assert
        assertThatExceptionOfType(DemandeDeCoutTropVaste.class).isThrownBy(() -> new CoutsVariantesPublies.Demande(SITE, jour, trop));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("variantesIncompletes")
    void doitRefuserUneDemandeOuUneVarianteIncomplete(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> variantesIncompletes() {
        LocalDate jour = LocalDate.parse("2026-12-04");
        VarianteDemandeeVue servie = new VarianteDemandeeVue(SAUTE, Map.of());
        VarianteServieLueVue applicable = new VarianteServieLueVue(servie, VarianteServieLueVue.Etat.NON_PREVUE, Optional.empty());
        return Stream.of(() -> new CoutsVariantesPublies.Demande(null, jour, List.of()),
                () -> new CoutsVariantesPublies.Demande(SITE, null, List.of()), () -> new CoutsVariantesPublies.Variante(null, Map.of()),
                () -> new VarianteDemandeeVue(null, Map.of()),
                () -> new VarianteServieLueVue(null, VarianteServieLueVue.Etat.NON_PREVUE, Optional.empty()),
                () -> new VarianteServieLueVue(servie, null, Optional.empty()),
                () -> new VarianteServieLueVue(servie, VarianteServieLueVue.Etat.NON_PREVUE, null),
                () -> new VarianteChiffreeVue(null, Optional.empty()), () -> new VarianteChiffreeVue(applicable, null));
    }

    @Test
    void doitExigerUneCompositionPourUneVarianteApplicable() {
        // Arrange
        VarianteDemandeeVue servie = new VarianteDemandeeVue(SAUTE, Map.of());

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new VarianteServieLueVue(servie,
                VarianteServieLueVue.Etat.APPLICABLE, Optional.empty()));
    }

    @Test
    void doitRefuserUneCompositionPourUneVarianteNonApplicable() {
        // Arrange
        VarianteDemandeeVue servie = new VarianteDemandeeVue(SAUTE, Map.of());
        Optional<CompositionVue> composition = Optional.of(compositions.desRecettes(LOCATAIRE, Set.of(SAUTE)).getFirst());

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new VarianteServieLueVue(servie,
                VarianteServieLueVue.Etat.SANS_VERSION_ACTIVE, composition));
    }

    private CoutVarianteGestionnaire variante(PorteeUtilisateur portee) {
        return new CoutVarianteGestionnaire(chiffrage(), new ContexteLecture(portee, SITES_DU_TENANT, horloge));
    }

    private CoutsSelectionGestionnaire selection(PorteeUtilisateur portee) {
        return new CoutsSelectionGestionnaire(chiffrage(), new ContexteLecture(portee, SITES_DU_TENANT, horloge));
    }

    /** Nord vend la caisse de 18 kg de poulet 89,50 $ et le bloc de 3 kg de tofu 12 $ ; personne ne vend la dinde. Devise : EUR. */
    private ChiffrageDesRecettes chiffrage() {
        FournisseursSite fournisseurs = (locataire, site, jour) -> List.of(new FournisseurSiteVue(NORD, Optional.of("Distribution Nord")));
        DenreesCout denrees = (locataire, ids) -> Map.of(new DenreeId(POULET), denree(POULET, "Poulet"), new DenreeId(TOFU),
                denree(TOFU, "Tofu ferme"), new DenreeId(DINDE), denree(DINDE, "Dinde"));
        OffresSite offres = (locataire, criteres) -> {
            joursDesPrix.add(criteres.jour());
            denreesDesOffres.add(criteres.denrees());
            return Map.of(new DenreeId(POULET), List.of(offre(new UUID(0xC8, 20), "P-1", "18", "89.50")),
                    new DenreeId(TOFU), List.of(offre(new UUID(0xC8, 21), "T-1", "3", "12.00")));
        };
        return new ChiffrageDesRecettes(new SourcesCout(fournisseurs, compositions, denrees, offres), new BornesIntervalleRepositoryMemoire(),
                new CalculCoutRecette(new PolitiqueOffreLaMoinsChere()), locataire -> "EUR");
    }

    private static DenreeCoutVue denree(UUID id, String nom) {
        return new DenreeCoutVue(id, nom, new ConversionsDenree(KG, Map.of()));
    }

    private static Offre offre(UUID article, String code, String facteur, String prix) {
        return new Offre(new ArticleId(article), new FournisseurId(NORD), new Offre.Conditionnement(code, "Caisse", new BigDecimal(facteur)),
                new BigDecimal(prix));
    }

    private static CoutVarianteRequete requete(Map<Integer, UUID> choix, Optional<Integer> portions) {
        return new CoutVarianteRequete(LOCATAIRE, new SiteId(SITE), Optional.empty(), new CompositionsCout.Variante(SAUTE, 2, choix),
                portions);
    }
}
