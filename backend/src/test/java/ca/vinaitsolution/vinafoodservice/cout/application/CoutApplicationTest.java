package ca.vinaitsolution.vinafoodservice.cout.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.RemplacerBornesCommande;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.gestionnaire.RemplacerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.validator.BornesValidation;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.FournisseursSiteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.ListerBornesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.FournisseursSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.ListerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesDuTenantVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.BornesHorsPortee;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CauseSansCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.IntervalleCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.BornesIntervalleRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CompositionsCoutFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/** Lectures et écritures du coût (VF-06, CA-1 à CA-9) sur doublures : chiffrage expliqué, portée, date par défaut, bornes. */
class CoutApplicationTest {

    private static final LocataireId LOCATAIRE = new LocataireId(new UUID(0xC0, 1));
    private static final UUID SITE = new UUID(0xC0, 2);
    private static final UUID AUTRE_SITE = new UUID(0xC0, 3);
    private static final UUID NORD = new UUID(0xC0, 4);
    private static final UUID INCONNU = new UUID(0xC0, 5);
    private static final UUID POULET = new UUID(0xC0, 6);
    private static final UUID RETIREE = new UUID(0xC0, 7);
    private static final UUID KG = new UUID(0xC0, 8);
    private static final UUID CASSEROLE = new UUID(0xC0, 9);
    private static final ArticleId ARTICLE = new ArticleId(new UUID(0xC0, 10));
    private static final SitesCout SITES_DU_TENANT = (locataire, site) -> site.valeur().equals(SITE);
    private static final Instant MAINTENANT = Instant.parse("2026-12-04T15:00:00Z");
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur SON_SITE = permission -> Optional.of(Set.of(SITE));
    private static final Acteur AUTEUR = new Acteur("conseillere-essai");

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final BornesIntervalleRepositoryMemoire bornes = new BornesIntervalleRepositoryMemoire();
    private final List<LocalDate> joursLus = new ArrayList<>();

    @Test
    void doitChiffrerEtExpliquerChaqueRecetteDeLaPage() {
        // Arrange
        remplacer(TOUT_LE_TENANT, "0.10", "0.50", VersionAgregat.INITIALE);

        // Act
        Page<CoutRecetteVue> page = couts(TOUT_LE_TENANT).traiter(requete(Optional.of(LocalDate.of(2026, 12, 1))));

        // Assert
        CoutRecetteVue cout = page.elements().getFirst();
        assertThat(cout.recette()).isEqualTo(new CoutRecetteVue.Recette(UUID.fromString("00000000-0000-0000-0000-0000000000aa"), "Sauté",
                CASSEROLE, 2, 10));
        assertThat(cout.montants()).isEqualTo(new CoutRecetteVue.Montants(new BigDecimal("7.46"), new BigDecimal("0.75"), true, "CAD"));
        assertThat(cout.intervalle()).isEmpty();
        assertThat(cout.lignes()).extracting(LigneCoutVue::cause).containsExactly(Optional.empty(), Optional.of(CauseSansCout.SANS_CONVERSION));
        assertThat(cout.lignes().getFirst().offre()).get().satisfies(offre -> {
            assertThat(offre.fournisseur()).contains("Distribution Nord");
            assertThat(offre.coutUnitaire()).isEqualTo(new BigDecimal("4.9722"));
        });
        assertThat(cout.lignes().get(1).denree()).isEqualTo(new LigneCoutVue.Denree(RETIREE, Optional.empty(), Optional.empty(),
                Optional.empty()));
        assertThat(joursLus).containsExactly(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));
    }

    @Test
    void doitClasserUneRecetteCompleteEtNommerVideUnFournisseurInconnu() {
        // Arrange
        remplacer(TOUT_LE_TENANT, "0.10", "0.50", VersionAgregat.INITIALE);
        CoutsRecettesGestionnaire gestionnaire = new CoutsRecettesGestionnaire(chiffrage(sources(List.of(ingredient(1, POULET)))),
                new ContexteLecture(TOUT_LE_TENANT, SITES_DU_TENANT, horloge));

        // Act
        CoutRecetteVue cout = gestionnaire.traiter(requete(Optional.empty())).elements().getFirst();

        // Assert
        assertThat(cout.intervalle()).contains(IntervalleCout.PLUS_CHER);
        assertThat(cout.lignes().getFirst().offre()).get().extracting(offre -> offre.fournisseur()).isEqualTo(Optional.empty());
        assertThat(joursLus).containsOnly(horloge.aujourdhui());
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsDeLaPortee() {
        // Arrange
        CoutsRecettesGestionnaire gestionnaire = couts(permission -> Optional.of(Set.of(AUTRE_SITE)));

        // Act & Assert
        assertThatExceptionOfType(SiteCoutIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(requete(Optional.empty())));
    }

    @Test
    void doitRendreIntrouvableUnSiteInconnuDuTenantMemePourToutLeTenant() {
        // Arrange
        FournisseursSiteGestionnaire gestionnaire = new FournisseursSiteGestionnaire(fournisseurs(),
                new ContexteLecture(TOUT_LE_TENANT, SITES_DU_TENANT, horloge));

        // Act & Assert
        assertThatExceptionOfType(SiteCoutIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(new FournisseursSiteRequete(LOCATAIRE,
                new SiteId(AUTRE_SITE), Optional.empty())));
    }

    @Test
    void doitListerLesFournisseursDuSiteAuJourDeLHorlogeParDefaut() {
        // Arrange
        FournisseursSiteGestionnaire gestionnaire = new FournisseursSiteGestionnaire(fournisseurs(), new ContexteLecture(SON_SITE, SITES_DU_TENANT, horloge));

        // Act
        List<FournisseurSiteVue> fournisseurs = gestionnaire.traiter(new FournisseursSiteRequete(LOCATAIRE, new SiteId(SITE),
                Optional.empty()));

        // Assert
        assertThat(fournisseurs).extracting(FournisseurSiteVue::nom).containsExactly(Optional.of("Distribution Nord"));
        assertThat(joursLus).containsExactly(horloge.aujourdhui());
    }

    @Test
    void doitRefuserLesFournisseursDUnSiteHorsDeLaPortee() {
        // Arrange
        FournisseursSiteGestionnaire gestionnaire = new FournisseursSiteGestionnaire(fournisseurs(), new ContexteLecture(SON_SITE, SITES_DU_TENANT, horloge));

        // Act & Assert
        assertThatExceptionOfType(SiteCoutIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(new FournisseursSiteRequete(LOCATAIRE,
                new SiteId(AUTRE_SITE), Optional.empty())));
    }

    @Test
    void doitDefinirPuisRemplacerLesBornesEtLesLister() {
        // Arrange
        remplacer(TOUT_LE_TENANT, "0.70", "1.20", VersionAgregat.INITIALE);

        // Act
        VersionEnregistreeVue version = remplacer(TOUT_LE_TENANT, "0.80", "1.30", new VersionAgregat(1));

        // Assert
        assertThat(version.version()).isEqualTo(2);
        assertThat(new ListerBornesGestionnaire(bornes, locataire -> "EUR").traiter(new ListerBornesRequete(LOCATAIRE)))
                .isEqualTo(new BornesDuTenantVue("EUR", List.of(new BornesIntervalleVue(CASSEROLE, new BigDecimal("0.80"),
                        new BigDecimal("1.30"), 2))));
    }

    @Test
    void doitTrierLesBornesParTypeDePlat() {
        // Arrange
        UUID premier = new UUID(0, 1);
        UUID second = new UUID(0, 2);
        RemplacerBornesGestionnaire gestionnaire = new RemplacerBornesGestionnaire(bornes, new BornesValidation((locataire, type) -> true),
                TOUT_LE_TENANT, horloge);
        gestionnaire.traiter(new RemplacerBornesCommande(LOCATAIRE, new TypePlatId(second), saisie("0.70", "1.20"),
                VersionAgregat.INITIALE, AUTEUR));
        gestionnaire.traiter(new RemplacerBornesCommande(LOCATAIRE, new TypePlatId(premier), saisie("0.10", "0.20"),
                VersionAgregat.INITIALE, AUTEUR));

        // Act
        List<BornesIntervalleVue> liste = new ListerBornesGestionnaire(bornes, locataire -> "CAD").traiter(new ListerBornesRequete(LOCATAIRE))
                .bornes();

        // Assert
        assertThat(liste).extracting(BornesIntervalleVue::typePlatId).containsExactly(premier, second);
    }

    @Test
    void doitRefuserLesBornesAUnePorteeLimiteeADesSites() {
        // Act & Assert
        assertThatExceptionOfType(BornesHorsPortee.class).isThrownBy(() -> remplacer(SON_SITE, "0.70", "1.20", VersionAgregat.INITIALE));
    }

    @Test
    void doitRefuserEnUneFoisUnTypeDePlatHorsDuBottinEtDesBornesInversees() {
        // Arrange
        RemplacerBornesGestionnaire gestionnaire = new RemplacerBornesGestionnaire(bornes, new BornesValidation((locataire, type) -> false),
                TOUT_LE_TENANT, horloge);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande("1.20", "0.70",
                        VersionAgregat.INITIALE))).extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("typePlatId", BornesValidation.TYPE_PLAT_INCONNU),
                        new ErreurChamp("borneHaute", Bornes.ORDRE));
    }

    @Test
    void doitRefuserDesBornesSurUneVersionDepassee() {
        // Arrange
        remplacer(TOUT_LE_TENANT, "0.70", "1.20", VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> remplacer(TOUT_LE_TENANT, "0.80", "1.30", VersionAgregat.INITIALE));
    }

    @ParameterizedTest
    @MethodSource("assemblagesIncomplets")
    void doitExigerChaqueSourceEtLeContexte(ThrowingCallable assemblage) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(assemblage);
    }

    static Stream<ThrowingCallable> assemblagesIncomplets() {
        FournisseursSite fournisseurs = (locataire, site, jour) -> List.of();
        CompositionsCout compositions = new CompositionsCoutFixes(List.of());
        DenreesCout denrees = (locataire, ids) -> Map.of();
        OffresSite offres = (locataire, criteres) -> Map.of();
        return Stream.of(() -> new SourcesCout(null, compositions, denrees, offres), () -> new SourcesCout(fournisseurs, null, denrees, offres),
                () -> new SourcesCout(fournisseurs, compositions, null, offres), () -> new SourcesCout(fournisseurs, compositions, denrees, null),
                () -> new ContexteLecture(null, SITES_DU_TENANT, new HorlogeReglable(MAINTENANT)),
                () -> new ContexteLecture(TOUT_LE_TENANT, null, new HorlogeReglable(MAINTENANT)),
                () -> new ContexteLecture(TOUT_LE_TENANT, SITES_DU_TENANT, null), () -> new BornesValidation(null),
                () -> new DenreeCoutVue(POULET, "Poulet", null),
                () -> new ChiffrageDesRecettes(new SourcesCout(fournisseurs, compositions, denrees, offres), (locataire) -> List.of(),
                        new CalculCoutRecette(new PolitiqueOffreLaMoinsChere()), null));
    }

    private CoutsRecettesGestionnaire couts(PorteeUtilisateur portee) {
        return new CoutsRecettesGestionnaire(chiffrage(sources(List.of(ingredient(1, POULET), ingredient(2, RETIREE)))),
                new ContexteLecture(portee, SITES_DU_TENANT, horloge));
    }

    private ChiffrageDesRecettes chiffrage(SourcesCout sources) {
        return new ChiffrageDesRecettes(sources, bornes, new CalculCoutRecette(new PolitiqueOffreLaMoinsChere()), locataire -> "CAD");
    }

    /** Une recette « Sauté » de 10 portions ; le poulet a une offre de Nord (89,50 $ les 18 kg), la denrée retirée aucune. */
    private SourcesCout sources(List<CompositionVue.Ingredient> ingredients) {
        CompositionsCout compositions = new CompositionsCoutFixes(List.of(new CompositionVue(
                UUID.fromString("00000000-0000-0000-0000-0000000000aa"), "Sauté", CASSEROLE, 2, 10, ingredients)));
        DenreesCout denrees = (locataire, ids) -> Map.of(new DenreeId(POULET), new DenreeCoutVue(POULET, "Poulet", new ConversionsDenree(KG, Map.of())));
        OffresSite offres = (locataire, criteres) -> {
            joursLus.add(criteres.jour());
            UUID fournisseur = ingredients.size() == 1 ? INCONNU : NORD;
            return Map.of(new DenreeId(POULET), List.of(new Offre(ARTICLE, new FournisseurId(fournisseur),
                    new Offre.Conditionnement("N-1", "Caisse de 18 kg", new BigDecimal("18")), new BigDecimal("89.50"))));
        };
        return new SourcesCout(fournisseurs(), compositions, denrees, offres);
    }

    private FournisseursSite fournisseurs() {
        return (locataire, site, jour) -> {
            joursLus.add(jour);
            return List.of(new FournisseurSiteVue(NORD, Optional.of("Distribution Nord")));
        };
    }

    private static CompositionVue.Ingredient ingredient(int rang, UUID denree) {
        return new CompositionVue.Ingredient(rang, denree, new BigDecimal("1.5"), KG);
    }

    private static CoutsRecettesRequete requete(Optional<LocalDate> jour) {
        return new CoutsRecettesRequete(LOCATAIRE, new SiteId(SITE), jour, Optional.of(new TypePlatId(CASSEROLE)), new Pagination(1, 20));
    }

    private VersionEnregistreeVue remplacer(PorteeUtilisateur portee, String basse, String haute, VersionAgregat versionLue) {
        return new RemplacerBornesGestionnaire(bornes, new BornesValidation((locataire, type) -> true), portee, horloge)
                .traiter(commande(basse, haute, versionLue));
    }

    private static RemplacerBornesCommande commande(String basse, String haute, VersionAgregat versionLue) {
        return new RemplacerBornesCommande(LOCATAIRE, new TypePlatId(CASSEROLE), saisie(basse, haute), versionLue, AUTEUR);
    }

    private static RemplacerBornesCommande.Saisie saisie(String basse, String haute) {
        return new RemplacerBornesCommande.Saisie(Optional.of(new BigDecimal(basse)), Optional.of(new BigDecimal(haute)));
    }
}
