package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsDateesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursDesSites;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste;
import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CompositionsCoutFixes;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur.CoutsHistoriquesAdaptateur;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur.CompositionsDateesCoutAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsEnVigueur;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Coûts datés publiés (VF-24, ADR 0128) : version en vigueur à un jour, prix à un autre ; demandes découpées par lots ; tous les sites
 * chiffrés en une lecture de chaque source, chacun sur ses fournisseurs (VF-81).
 */
class CoutsHistoriquesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(new UUID(0xD4, 1));
    private static final UUID SITE = new UUID(0xD4, 2);
    private static final UUID NORD = new UUID(0xD4, 3);
    private static final UUID POULET = new UUID(0xD4, 4);
    private static final UUID KG = new UUID(0xD4, 5);
    private static final UUID SAUTE = new UUID(0xD4, 6);
    private static final LocalDate VERSION = LocalDate.of(2026, 10, 31);
    private static final LocalDate PRIX = LocalDate.of(2026, 11, 30);
    private static final Clock TORONTO = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("America/Toronto"));

    private static final UUID AILLEURS = new UUID(0xD4, 7);

    private final List<LocalDate> joursDesPrix = new ArrayList<>();
    private final List<Set<SiteId>> sitesDesFournisseurs = new ArrayList<>();
    private final ChiffrageDesRecettes chiffrage = new ChiffrageDesRecettes(sources(), locataire -> List.of(),
            new CalculCoutRecette(new PolitiqueOffreLaMoinsChere()), locataire -> "CAD");
    /** Nord dessert le site ; aucun fournisseur ne dessert « ailleurs ». */
    private final FournisseursDesSites fournisseurs = (locataire, sites, jour) -> {
        sitesDesFournisseurs.add(sites);
        return sites.contains(new SiteId(SITE)) ? Map.of(new SiteId(SITE), Set.of(new FournisseurId(NORD))) : Map.of();
    };

    @Test
    void doitChiffrerLaVersionDateeAuxPrixDUnAutreJour() {
        // Arrange
        List<LocalDate> joursDesVersions = new ArrayList<>();
        CompositionsDateesCout compositions = (locataire, recettes, jour) -> {
            joursDesVersions.add(jour);
            return List.of(saute());
        };
        CoutsHistoriques couts = new CoutsHistoriquesAdaptateur(compositions, fournisseurs, chiffrage);

        // Act
        List<CoutPublieVue> chiffres = couts.coutsDesSites(LOCATAIRE, demande(Map.of(SITE, Set.of(SAUTE)))).get(SITE);

        // Assert
        assertThat(chiffres).singleElement().satisfies(cout -> {
            assertThat(cout.recetteId()).isEqualTo(SAUTE);
            assertThat(cout.coutParPortion()).isEqualByComparingTo("0.75");
        });
        assertThat(joursDesVersions).containsExactly(VERSION);
        assertThat(joursDesPrix).containsOnly(PRIX);
    }

    @Test
    void doitChiffrerTousLesSitesEnUneLectureDeChaqueSourceChacunSurSesFournisseurs() {
        // Arrange
        List<Set<UUID>> lectures = new ArrayList<>();
        CompositionsDateesCout compositions = (locataire, recettes, jour) -> {
            lectures.add(recettes);
            return List.of(saute());
        };
        CoutsHistoriques couts = new CoutsHistoriquesAdaptateur(compositions, fournisseurs, chiffrage);

        // Act
        Map<UUID, List<CoutPublieVue>> chiffres = couts.coutsDesSites(LOCATAIRE, demande(Map.of(SITE, Set.of(SAUTE),
                AILLEURS, Set.of(SAUTE, new UUID(0xD4, 8)))));

        // Assert
        assertThat(chiffres).containsOnlyKeys(SITE, AILLEURS);
        assertThat(chiffres.get(SITE)).singleElement().satisfies(cout -> {
            assertThat(cout.coutParPortion()).isEqualByComparingTo("0.75");
            assertThat(cout.estPartiel()).isFalse();
        });
        assertThat(chiffres.get(AILLEURS)).singleElement().satisfies(cout -> {
            assertThat(cout.recetteId()).isEqualTo(SAUTE);
            assertThat(cout.estPartiel()).isTrue();
        });
        assertThat(lectures).containsExactly(Set.of(SAUTE, new UUID(0xD4, 8)));
        assertThat(sitesDesFournisseurs).containsExactly(Set.of(new SiteId(SITE), new SiteId(AILLEURS)));
        assertThat(joursDesPrix).containsExactly(PRIX);
    }

    @Test
    void doitRendreUneListeVideAChaqueSiteSansRecetteNiComposition() {
        // Arrange
        CoutsHistoriques couts = new CoutsHistoriquesAdaptateur((locataire, recettes, jour) -> List.of(), fournisseurs, chiffrage);

        // Act
        Map<UUID, List<CoutPublieVue>> sansRecette = couts.coutsDesSites(LOCATAIRE, demande(Map.of(SITE, Set.of(), AILLEURS, Set.of())));

        // Assert
        assertThat(sansRecette).isEqualTo(Map.of(SITE, List.of(), AILLEURS, List.of()));
        assertThat(couts.coutsDesSites(LOCATAIRE, demande(Map.of(SITE, Set.of(SAUTE))))).isEqualTo(Map.of(SITE, List.of()));
        assertThat(couts.coutsDesSites(LOCATAIRE, demande(Map.of()))).isEmpty();
        assertThat(sitesDesFournisseurs).containsExactly(Set.of(new SiteId(SITE)));
        assertThat(chiffrage.chiffrer(LOCATAIRE, new SiteId(SITE), PRIX, Set.of())).isEmpty();
        assertThat(chiffrage.chiffrer(LOCATAIRE, new SiteId(SITE), PRIX, Set.of(SAUTE))).isEmpty();
        assertThat(joursDesPrix).isEmpty();
    }

    @Test
    void doitLireLesVersionsEnVigueurParLotsAMinuitDuLendemainDansLeFuseauDeLHorloge() {
        // Arrange
        List<Instant> instants = new ArrayList<>();
        List<Integer> lots = new ArrayList<>();
        CompositionsEnVigueur bottin = (locataire, recettes, instant) -> {
            instants.add(instant);
            lots.add(recettes.size());
            return recettes.stream().filter(SAUTE::equals).map(recette -> new CompositionRecetteVue(recette, "Sauté", KG, 2, 10,
                    List.of())).toList();
        };
        Set<UUID> recettes = IntStream.range(0, 600).mapToObj(rang -> new UUID(0xD5, rang)).collect(Collectors.toSet());
        recettes.add(SAUTE);

        // Act
        List<CompositionVue> lues = new CompositionsDateesCoutAdaptateur(bottin, TORONTO).enVigueur(LOCATAIRE, recettes, VERSION);

        // Assert
        assertThat(lots).containsExactly(500, 101);
        assertThat(instants).containsOnly(Instant.parse("2026-11-01T04:00:00Z"));
        assertThat(lues).singleElement().satisfies(composition -> assertThat(composition.version()).isEqualTo(2));
    }

    @Test
    void doitCompterPourLeJourMemeUneVersionActiveeLeSoirHeureDeLaPlateforme() {
        // Arrange
        Instant activation = Instant.parse("2026-12-23T01:00:00Z");
        CompositionsEnVigueur bottin = (locataire, recettes, instant) -> instant.isAfter(activation)
                ? List.of(new CompositionRecetteVue(SAUTE, "Sauté", KG, 1, 10, List.of())) : List.of();
        Clock soir = Clock.fixed(activation, ZoneId.of("America/Toronto"));

        // Act
        List<CompositionVue> lues = new CompositionsDateesCoutAdaptateur(bottin, soir)
                .enVigueur(LOCATAIRE, Set.of(SAUTE), LocalDate.of(2026, 12, 22));

        // Assert
        assertThat(lues).singleElement().satisfies(composition -> assertThat(composition.version()).isEqualTo(1));
    }

    @Test
    void doitAdmettreCinqCentsRecettesDistinctes() {
        // Arrange
        Set<UUID> cinqCents = cinqCentsRecettes();

        // Act
        CoutsHistoriques.DemandeSites admise = demande(Map.of(SITE, cinqCents, AILLEURS, cinqCents));

        // Assert
        assertThat(admise.toutes()).hasSize(500);
    }

    @Test
    void doitRefuserPlusDeCinqCentsRecettesDistinctes() {
        // Arrange
        Map<UUID, Set<UUID>> cinqCentUne = Map.of(SITE, cinqCentsRecettes(), AILLEURS, Set.of(SAUTE));

        // Act & Assert
        assertThatExceptionOfType(DemandeDeCoutTropVaste.class).isThrownBy(() -> demande(cinqCentUne));
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSites() {
        // Arrange
        Map<UUID, Set<UUID>> deuxCentUnSites = IntStream.range(0, 201).boxed()
                .collect(Collectors.toMap(rang -> new UUID(0xD7, rang), rang -> Set.of()));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> demande(deuxCentUnSites));
    }

    private static Set<UUID> cinqCentsRecettes() {
        return IntStream.range(0, 500).mapToObj(rang -> new UUID(0xD6, rang)).collect(Collectors.toSet());
    }

    private static CoutsHistoriques.DemandeSites demande(Map<UUID, Set<UUID>> recettes) {
        return new CoutsHistoriques.DemandeSites(VERSION, PRIX, recettes);
    }

    private static CompositionVue saute() {
        return new CompositionVue(SAUTE, "Sauté", KG, 2, 10, List.of(new CompositionVue.Ingredient(1, POULET, new BigDecimal("1.5"), KG)));
    }

    private SourcesCout sources() {
        FournisseursSite fournisseurs = (locataire, site, jour) -> List.of(new FournisseurSiteVue(NORD, Optional.of("Nord")));
        DenreesCout denrees = (locataire, ids) -> Map.of(new DenreeId(POULET), new DenreeCoutVue(POULET, "Poulet",
                new ConversionsDenree(KG, Map.of())));
        OffresSite offres = (locataire, criteres) -> {
            joursDesPrix.add(criteres.jour());
            return Map.of(new DenreeId(POULET), List.of(new Offre(new ArticleId(new UUID(0xD4, 9)), new FournisseurId(NORD),
                    new Offre.Conditionnement("N-1", "Caisse de 10 kg", BigDecimal.TEN), new BigDecimal("50.00"))));
        };
        return new SourcesCout(fournisseurs, new CompositionsCoutFixes(List.of()), denrees, offres);
    }
}
