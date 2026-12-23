package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresPopulariteCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PopularitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.EstimerPopulariteRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresPopulariteRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.EstimerPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EstimationsPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresRemplacesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopularitesRepasVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.DemandePopulariteTropVaste;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopulariteObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPopulariteMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PortionsServiesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.TypesMetsMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur.PopularitesPublieesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Popularité relative sur doublures (VF-17, EF-23 ; ADR 0104, 0126) : configurations observées, estimation de celle demandée ou de
 * la plus fréquente, facteurs (contingents, cédules, fenêtre), bornes, port publié aux autres modules et paramètres du tenant.
 *
 * <p>Jeu : au dîner du camp, du 1er au 10 novembre 2026, « Sauté » (casserole) 30 portions et « Pouding » (dessert) 10, plus du pain
 * sans type (ignoré) ; les 11 et 12, un potage (soupe) s'ajoute ; le 13, aucune portion servie. Au souper, les 5 et 6, le sauté seul,
 * les 7 et 8, le sauté et le pouding. L'équipe A (cédule 14-7) est présente chaque jour sauf le 2.
 */
class PopulariteApplicationTest {

    private final DonneesExcluesMemoire exclusions = new DonneesExcluesMemoire();

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final UUID EQUIPE = UUID.randomUUID();
    private static final LocalDate SANS_EQUIPE = LocalDate.of(2026, 11, 2);
    private static final TypePrevisionVue TYPE_CASSEROLE = new TypePrevisionVue(UUID.randomUUID(), "CASSEROLE",
            Map.of("fr-CA", "Casserole"), true);

    /** L'équipe A, présente chaque jour sauf le 2 novembre ; une autre rotation, d'un contingent absent, n'est pas publiée. */
    private static final CedulesSite CEDULES = new CedulesSite() {
        @Override
        public List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour) {
            return List.of(new RotationVue(EQUIPE, "Équipe A", 40, 14, 7), new RotationVue(UUID.randomUUID(), "Équipe B", 20, 7, 7));
        }

        @Override
        public List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au) {
            return du.datesUntil(au.plusDays(1)).filter(jour -> !jour.equals(SANS_EQUIPE)).map(jour -> new JourPresenceVue(jour,
                    List.of(new ContingentPresentVue(EQUIPE, "Équipe A", 40)))).toList();
        }

        @Override
        public Map<String, List<JourPresenceVue>> presencesDesSites(LocataireId locataire, Set<String> sites, LocalDate du,
                                                                    LocalDate au) {
            return sites.stream().collect(Collectors.toMap(site -> site, site -> presences(locataire, site, du, au)));
        }
    };

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = PrevisionFabrique.site();
    private final TypeRepasId diner = new TypeRepasId(UUID.randomUUID());
    private final TypeRepasId souper = new TypeRepasId(UUID.randomUUID());
    private final TypePlatId casserole = new TypePlatId(TYPE_CASSEROLE.id());
    private final TypePlatId dessert = new TypePlatId(UUID.randomUUID());
    private final TypePlatId soupe = new TypePlatId(UUID.randomUUID());
    private final RecetteId saute = new RecetteId(UUID.randomUUID());
    private final RecetteId pouding = new RecetteId(UUID.randomUUID());
    private final RecetteId potage = new RecetteId(UUID.randomUUID());
    private final RecetteId pain = new RecetteId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-15T15:00:00Z"));
    private final ParametresPopulariteMemoire parametres = new ParametresPopulariteMemoire();
    private final PortionsServiesMemoire portions = new PortionsServiesMemoire();
    private final TypesMetsMemoire types = new TypesMetsMemoire();
    private final TypesPrevision typesPrevision = (tenant, role) -> Optional.of(role.equals(TypesPrevision.ROLE_PLATS)
            ? List.of(TYPE_CASSEROLE) : List.of());

    PopulariteApplicationTest() {
        types.typer(locataire, saute, casserole).typer(locataire, pouding, dessert).typer(locataire, potage, soupe);
        for (int jour = 1; jour <= 10; jour++) {
            servir(diner, jour, Map.of(saute, 30, pouding, 10, pain, 50));
        }
        servir(diner, 11, Map.of(saute, 20, pouding, 10, potage, 20));
        servir(diner, 12, Map.of(saute, 20, pouding, 10, potage, 20));
        servir(diner, 13, Map.of(saute, 0, pouding, 0));
        servir(souper, 5, Map.of(saute, 30));
        servir(souper, 6, Map.of(saute, 30));
        servir(souper, 7, Map.of(saute, 30, pouding, 10));
        servir(souper, 8, Map.of(saute, 30, pouding, 10));
    }

    private void servir(TypeRepasId repas, int jour, Map<RecetteId, Integer> servies) {
        servies.forEach((mets, nombre) -> portions.ajouter(locataire, camp, new PortionServieVue(LocalDate.of(2026, 11, jour), repas,
                mets, BigDecimal.valueOf(nombre))));
    }

    private EstimationsPopularite estimations() {
        return new EstimationsPopularite(new SourcesPopularite(portions, types, CEDULES, parametres, exclusions),
                new PolitiquesPopularite(List.of(new PolitiquePopulariteObservee())), horloge);
    }

    private EstimerPopulariteGestionnaire gestionnaire(PorteeUtilisateur portee) {
        return new EstimerPopulariteGestionnaire(estimations(), typesPrevision,
                new SiteLisible(portee, (tenant, site) -> tenant.equals(locataire) && site.equals(camp)));
    }

    private PopularitesRepasVue estimer(TypeRepasId repas, Optional<LocalDate> jour, Set<TypePlatId> offerts) {
        return gestionnaire(TOUT_LE_TENANT).traiter(new EstimerPopulariteRequete(locataire, camp, repas, jour, offerts));
    }

    private static Map<String, List<String>> facteurs(PopulariteVue popularite) {
        return popularite.facteurs().stream().collect(Collectors.toMap(PopulariteVue.Facteur::source, PopulariteVue.Facteur::valeurs));
    }

    @Test
    void doitEstimerLaConfigurationLaPlusObserveeQuandAucuneNEstDemandee() {
        // Act
        PopularitesRepasVue vue = estimer(diner, Optional.empty(), Set.of());

        // Assert
        assertThat(vue).extracting(PopularitesRepasVue::strategie, PopularitesRepasVue::version)
                .containsExactly("parts-observees", 0L);
        assertThat(vue.typesPlat()).contains(List.of(TYPE_CASSEROLE));
        assertThat(vue.configurations()).extracting(PopularitesRepasVue.ConfigurationObservee::observations).containsExactly(10, 2);
        PopulariteVue popularite = vue.popularite().orElseThrow();
        assertThat(popularite.jour()).isEqualTo(LocalDate.of(2026, 11, 15));
        assertThat(popularite.estimation()).extracting(PopulariteVue.Estimation::estimee, PopulariteVue.Estimation::repli,
                PopulariteVue.Estimation::observations).containsExactly(true, false, 9);
        assertThat(popularite.estimation().parts()).extracting(PopulariteVue.Part::typePlatId, PopulariteVue.Part::pourcentage)
                .containsExactly(tuple(casserole.valeur(), new BigDecimal("75.0")), tuple(dessert.valeur(), new BigDecimal("25.0")));
        assertThat(facteurs(popularite)).containsEntry("CONTINGENT", List.of("Équipe A")).containsEntry("CEDULE", List.of("14-7"))
                .containsEntry("HISTORIQUE", List.of("2025-11-15", "2026-11-14"));
    }

    @Test
    void doitEcarterLesPortionsDUnRepasExcluDesCalculsEtLeDire() {
        // Arrange
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, camp.valeur(), LocalDate.of(2026, 11, 10),
                diner.valeur()));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, camp.valeur(), LocalDate.of(2026, 11, 9),
                diner.valeur()));

        // Act
        PopularitesRepasVue vue = estimer(diner, Optional.empty(), Set.of());

        // Assert
        PopulariteVue popularite = vue.popularite().orElseThrow();
        assertThat(popularite.estimation().observations()).isEqualTo(8);
        assertThat(facteurs(popularite)).containsEntry("EXCLUSIONS", List.of("1"));
    }

    @Test
    void doitTaireLesExclusionsQuandAucunRepasNEstEcarte() {
        // Act
        PopularitesRepasVue vue = estimer(diner, Optional.empty(), Set.of());

        // Assert
        assertThat(facteurs(vue.popularite().orElseThrow())).doesNotContainKey("EXCLUSIONS");
    }

    @Test
    void doitDireNonEstimeeUneConfigurationDemandeeTropPeuObservee() {
        // Act
        PopularitesRepasVue vue = estimer(diner, Optional.of(LocalDate.of(2026, 11, 14)), Set.of(casserole, dessert, soupe));

        // Assert
        assertThat(vue.popularite().orElseThrow()).satisfies(popularite -> {
            assertThat(popularite.typesPlat()).containsExactlyInAnyOrder(casserole.valeur(), dessert.valeur(), soupe.valeur());
            assertThat(popularite.estimation()).extracting(PopulariteVue.Estimation::estimee, PopulariteVue.Estimation::observations)
                    .containsExactly(false, 2);
            assertThat(popularite.estimation().parts()).isEmpty();
        });
    }

    @Test
    void doitPresenterLaConfigurationLaPlusLargeDAbordAEgaliteDObservations() {
        // Act
        PopularitesRepasVue vue = estimer(souper, Optional.of(LocalDate.of(2026, 11, 15)), Set.of());

        // Assert
        assertThat(vue.configurations()).extracting(configuration -> configuration.typesPlat().size(),
                PopularitesRepasVue.ConfigurationObservee::observations).containsExactly(tuple(2, 2), tuple(1, 2));
        assertThat(vue.popularite().orElseThrow().typesPlat()).hasSize(2);
    }

    @Test
    void doitArreterLaFenetreDUnJourFuturHierEtLireSesContingents() {
        // Act
        PopularitesRepasVue vue = estimer(diner, Optional.of(LocalDate.of(2026, 12, 1)), Set.of(casserole, dessert));

        // Assert
        Map<String, List<String>> facteurs = facteurs(vue.popularite().orElseThrow());
        assertThat(facteurs.get("HISTORIQUE")).containsExactly("2025-11-15", "2026-11-14");
        assertThat(facteurs.get("CONTINGENT")).containsExactly("Équipe A");
    }

    @Test
    void doitNeRienEstimerPourUnRepasJamaisObserve() {
        // Act
        PopularitesRepasVue vue = estimer(new TypeRepasId(UUID.randomUUID()), Optional.empty(), Set.of());

        // Assert
        assertThat(vue.configurations()).isEmpty();
        assertThat(vue.popularite()).isEmpty();
    }

    @Test
    void doitTraiterUnSiteHorsPorteeCommeIntrouvable() {
        // Arrange
        EstimerPopulariteRequete requete = new EstimerPopulariteRequete(locataire, camp, diner, Optional.empty(), Set.of());

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> gestionnaire(AUCUN_SITE).traiter(requete));
    }

    @Test
    void doitRefuserPlusDeHuitTypesOffertsEnsemble() {
        // Arrange
        Set<TypePlatId> neuf = IntStream.range(0, 9).mapToObj(rang -> new TypePlatId(UUID.randomUUID())).collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> estimer(diner, Optional.empty(), neuf));
    }

    @Test
    void doitRefuserDeLirePlusDeMilleMetsServis() {
        // Arrange
        IntStream.rangeClosed(0, TypesMets.METS_MAX).forEach(rang -> portions.ajouter(locataire, camp, new PortionServieVue(
                LocalDate.of(2026, 11, 3), diner, new RecetteId(UUID.randomUUID()), BigDecimal.ONE)));

        // Act & Assert
        assertThatExceptionOfType(DemandePopulariteTropVaste.class).isThrownBy(() -> estimer(diner, Optional.empty(), Set.of()));
    }

    @Test
    void doitPublierUnePopulariteParRepasDemandeDansLOrdre() {
        // Arrange
        PopularitesPublieesAdaptateur publiees = new PopularitesPublieesAdaptateur(estimations());
        PopularitesPubliees.Demande demande = new PopularitesPubliees.Demande(camp.valeur(), List.of(
                new PopularitesPubliees.Repas(LocalDate.of(2026, 11, 20), souper.valeur(), Set.of(casserole.valeur())),
                new PopularitesPubliees.Repas(LocalDate.of(2026, 11, 14), diner.valeur(), Set.of(casserole.valeur(), dessert.valeur()))));

        // Act
        List<PopulariteVue> lues = publiees.popularites(locataire, demande);

        // Assert
        assertThat(lues).extracting(PopulariteVue::jour, PopulariteVue::typeRepasId, popularite -> popularite.estimation().estimee())
                .containsExactly(tuple(LocalDate.of(2026, 11, 20), souper.valeur(), false),
                        tuple(LocalDate.of(2026, 11, 14), diner.valeur(), true));
    }

    @Test
    void doitNeRetenirPourChaqueRepasPublieQueLesServicesDeSaFenetre() {
        // Arrange
        new RemplacerParametresPopulariteGestionnaire(parametres, horloge).traiter(new RemplacerParametresPopulariteCommande(locataire,
                VersionAgregat.INITIALE, new RemplacerParametresPopulariteCommande.Reglage("parts-observees", 28, 91, 1),
                PrevisionFabrique.AUTEUR));
        portions.ajouter(locataire, camp, new PortionServieVue(LocalDate.of(2026, 9, 1), diner, saute, BigDecimal.TEN));
        portions.ajouter(locataire, camp, new PortionServieVue(LocalDate.of(2026, 9, 1), diner, pouding, BigDecimal.TEN));
        Set<UUID> offerts = Set.of(casserole.valeur(), dessert.valeur());
        PopularitesPubliees.Demande demande = new PopularitesPubliees.Demande(camp.valeur(), List.of(
                new PopularitesPubliees.Repas(LocalDate.of(2026, 9, 2), diner.valeur(), offerts),
                new PopularitesPubliees.Repas(LocalDate.of(2026, 11, 14), diner.valeur(), offerts)));

        // Act
        List<PopulariteVue> lues = new PopularitesPublieesAdaptateur(estimations()).popularites(locataire, demande);

        // Assert
        assertThat(lues).extracting(popularite -> popularite.estimation().observations(),
                popularite -> popularite.estimation().parts().getFirst().pourcentage()).containsExactly(
                tuple(1, new BigDecimal("50.0")), tuple(9, new BigDecimal("75.0")));
    }

    @Test
    void doitNeCompterPourChaqueRepasPublieQueLesRepasEcartesDeSaFenetre() {
        // Arrange
        new RemplacerParametresPopulariteGestionnaire(parametres, horloge).traiter(new RemplacerParametresPopulariteCommande(locataire,
                VersionAgregat.INITIALE, new RemplacerParametresPopulariteCommande.Reglage("parts-observees", 28, 91, 1),
                PrevisionFabrique.AUTEUR));
        portions.ajouter(locataire, camp, new PortionServieVue(LocalDate.of(2026, 9, 1), diner, saute, BigDecimal.TEN));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, camp.valeur(), LocalDate.of(2026, 9, 1),
                diner.valeur()));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, camp.valeur(), LocalDate.of(2026, 11, 10),
                diner.valeur()));
        Set<UUID> offerts = Set.of(casserole.valeur(), dessert.valeur());
        PopularitesPubliees.Demande demande = new PopularitesPubliees.Demande(camp.valeur(), List.of(
                new PopularitesPubliees.Repas(LocalDate.of(2026, 9, 2), diner.valeur(), offerts),
                new PopularitesPubliees.Repas(LocalDate.of(2026, 11, 14), diner.valeur(), offerts)));

        // Act
        List<PopulariteVue> lues = new PopularitesPublieesAdaptateur(estimations()).popularites(locataire, demande);

        // Assert
        assertThat(lues).extracting(popularite -> facteurs(popularite).get("EXCLUSIONS")).containsExactly(List.of("1"), List.of("1"));
    }

    @Test
    void doitNeRienPublierSansRepasDemande() {
        // Arrange
        PopularitesPublieesAdaptateur publiees = new PopularitesPublieesAdaptateur(estimations());

        // Act
        List<PopulariteVue> lues = publiees.popularites(locataire, new PopularitesPubliees.Demande(camp.valeur(), List.of()));

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    void doitRefuserUneDemandePublieeDePlusDeCinqCentsRepas() {
        // Arrange
        List<PopularitesPubliees.Repas> repas = IntStream.rangeClosed(0, PopularitesPubliees.REPAS_MAX).mapToObj(rang ->
                new PopularitesPubliees.Repas(LocalDate.of(2026, 11, 15), diner.valeur(), Set.of(casserole.valeur()))).toList();

        // Act & Assert
        assertThatExceptionOfType(DemandePopulariteTropVaste.class).isThrownBy(() -> new PopularitesPubliees.Demande(camp.valeur(), repas));
    }

    @Test
    void doitLireLesParametresParDefautALaVersionZero() {
        // Act
        ParametresPopulariteVue vue = new LireParametresPopulariteGestionnaire(parametres)
                .traiter(new LireParametresPopulariteRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresPopulariteVue("parts-observees", 365, 45, 5, 0));
    }

    @Test
    void doitRemplacerLesParametresPuisEstimerAvecEux() {
        // Arrange
        RemplacerParametresPopulariteCommande commande = new RemplacerParametresPopulariteCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerParametresPopulariteCommande.Reglage("parts-observees", 28, 7, 11), PrevisionFabrique.AUTEUR);

        // Act
        ParametresRemplacesVue remplaces = new RemplacerParametresPopulariteGestionnaire(parametres, horloge).traiter(commande);

        // Assert
        assertThat(remplaces.version()).isEqualTo(1);
        assertThat(new LireParametresPopulariteGestionnaire(parametres).traiter(new LireParametresPopulariteRequete(locataire)))
                .isEqualTo(new ParametresPopulariteVue("parts-observees", 28, 7, 11, 1));
        assertThat(estimer(diner, Optional.empty(), Set.of(casserole, dessert)).popularite().orElseThrow().estimation())
                .extracting(PopulariteVue.Estimation::estimee, PopulariteVue.Estimation::observations).containsExactly(false, 10);
    }

    @Test
    void doitRefuserDesParametresInvalidesEnNommantChaqueChamp() {
        // Arrange
        RemplacerParametresPopulariteCommande commande = new RemplacerParametresPopulariteCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerParametresPopulariteCommande.Reglage("inconnue", 10, null, 99), PrevisionFabrique.AUTEUR);
        RemplacerParametresPopulariteGestionnaire gestionnaire = new RemplacerParametresPopulariteGestionnaire(parametres, horloge);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("strategie", "fenetreJours", "ecartSaisonJours", "minimumObservations");
    }
}
