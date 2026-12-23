package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerFacteursRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerTypesPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerFacteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerTypesPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.PrevoirPresencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EnvironnementPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PrevisionSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.FacteurVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypesPrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionContingents;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionCorrectionEcarts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.FacteursMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPrevisionMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PresencesReellesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Prévision expliquée, facteurs et types sur doublures (VF-16, CA-4 à CA-9 ; ADR 0104). */
class PrevisionRequetesTest {

    private final DonneesExcluesMemoire exclusions = new DonneesExcluesMemoire();

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final int EFFECTIF = 150;
    private static final UUID DINER = UUID.randomUUID();
    private static final UUID SOUPER_RETIRE = UUID.randomUUID();
    private static final TypePrevisionVue TYPE_DINER = new TypePrevisionVue(DINER, "DINER", Map.of("fr-CA", "Dîner"), true);
    private static final TypePrevisionVue TYPE_RETIRE = new TypePrevisionVue(SOUPER_RETIRE, "SOUPER", Map.of("fr-CA", "Souper"),
            false);
    private static final TypePrevisionVue TYPE_ARRET = new TypePrevisionVue(UUID.randomUUID(), "ARRET", Map.of("fr-CA", "Arrêt"),
            true);

    /** Un contingent de {@value #EFFECTIF} personnes présent chaque jour. */
    private static final CedulesSite CEDULES = new CedulesSite() {
        @Override
        public List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour) {
            return List.of();
        }

        @Override
        public List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au) {
            return du.datesUntil(au.plusDays(1)).map(jour -> new JourPresenceVue(jour,
                    List.of(new ContingentPresentVue(UUID.randomUUID(), "Équipe A", EFFECTIF)))).toList();
        }

        @Override
        public Map<String, List<JourPresenceVue>> presencesDesSites(LocataireId locataire, Set<String> sites, LocalDate du,
                                                                    LocalDate au) {
            return sites.stream().collect(Collectors.toMap(site -> site, site -> presences(locataire, site, du, au)));
        }
    };

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = PrevisionFabrique.site();
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-15T15:00:00Z"));
    private final PresencesReellesMemoire presences = new PresencesReellesMemoire();
    private final FacteursMemoire facteurs = new FacteursMemoire();
    private final ParametresPrevisionMemoire parametres = new ParametresPrevisionMemoire();
    private TypesPrevision types = (tenant, role) -> Optional.of(role.equals(TypesPrevision.ROLE_REPAS)
            ? List.of(TYPE_DINER, TYPE_RETIRE) : List.of(TYPE_ARRET));

    private SiteLisible lisible(PorteeUtilisateur portee) {
        return new SiteLisible(portee, (tenant, site) -> tenant.equals(locataire) && site.equals(camp));
    }

    private PrevisionPresencesVue prevoir(PorteeUtilisateur portee, String du, String au) {
        PrevoirPresencesGestionnaire gestionnaire = new PrevoirPresencesGestionnaire(
                new SourcesPrevision(CEDULES, presences, facteurs, parametres, exclusions), types,
                new PolitiquesPrevision(List.of(new PolitiquePrevisionContingents(), new PolitiquePrevisionCorrectionEcarts())),
                new EnvironnementPrevision(lisible(portee), horloge));
        return gestionnaire.traiter(new PrevoirPresencesRequete(locataire, camp, LocalDate.parse(du), LocalDate.parse(au)));
    }

    private void strategie(CodeStrategie code) {
        ParametresPrevision choisis = ParametresPrevision.parDefaut(locataire);
        choisis.remplacer(new ParametresPrevision.Reglage(code, new FenetreHistorique(28), new MinimumObservations(5)),
                new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR, horloge.maintenant()));
        parametres.enregistrer(choisis, VersionAgregat.INITIALE);
    }

    private void reels(String premier, int jours, int nombre) {
        LocalDate debut = LocalDate.parse(premier);
        debut.datesUntil(debut.plusDays(jours)).forEach(jour -> presences.enregistrer(PrevisionFabrique.presence(locataire,
                new PresenceReelle.Repas(camp, jour, new TypeRepasId(DINER)), nombre)));
    }

    private PrevisionSite prevision() {
        return new PrevisionSite(new SourcesPrevision(CEDULES, presences, facteurs, parametres, exclusions), types,
                new PolitiquesPrevision(List.of(new PolitiquePrevisionContingents(), new PolitiquePrevisionCorrectionEcarts())), horloge);
    }

    @Test
    void doitPrevoirPlusieursSitesEnUneFoisCommeChacunSeul() {
        // Arrange
        SiteId chantier = PrevisionFabrique.site();
        reels("2026-11-05", 10, 120);
        facteurs.ajouter(PrevisionFabrique.facteur(locataire, chantier, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-20", "2026-11-20", -40)));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, camp.valeur(), LocalDate.parse("2026-11-06"),
                DINER));
        LocalDate jour = LocalDate.parse("2026-11-20");

        // Act
        Map<SiteId, PrevisionPresencesVue> ensemble = prevision().prevoirSites(new PrevisionSite.Sites(locataire, Set.of(camp, chantier),
                jour, jour));

        // Assert
        assertThat(ensemble).containsOnlyKeys(camp, chantier);
        assertThat(ensemble.get(camp)).isEqualTo(prevision().prevoir(new PrevoirPresencesRequete(locataire, camp, jour, jour)));
        assertThat(ensemble.get(chantier)).isEqualTo(prevision().prevoir(new PrevoirPresencesRequete(locataire, chantier, jour, jour)));
        assertThat(ensemble.get(camp).lignes()).singleElement().satisfies(ligne -> assertThat(ligne.prevision().valeur()).isEqualTo(120));
        assertThat(ensemble.get(chantier).lignes()).singleElement()
                .satisfies(ligne -> assertThat(ligne.prevision().valeur()).isNotEqualTo(120));
    }

    @Test
    void doitSignalerAChaqueSiteQuAucunTypeDeRepasNEstDesigne() {
        // Arrange
        types = (tenant, role) -> Optional.empty();
        SiteId chantier = PrevisionFabrique.site();

        // Act
        Map<SiteId, PrevisionPresencesVue> ensemble = prevision().prevoirSites(new PrevisionSite.Sites(locataire, Set.of(camp, chantier),
                LocalDate.parse("2026-11-16"), LocalDate.parse("2026-11-16")));

        // Assert
        assertThat(ensemble).containsOnlyKeys(camp, chantier)
                .allSatisfy((site, prevue) -> assertThat(prevue.typesRepasDesignes()).isFalse());
    }

    @Test
    void doitRefuserDePrevoirPlusDeDeuxCentsSitesEnUneFois() {
        // Arrange
        Set<SiteId> deuxCentUn = Stream.generate(PrevisionFabrique::site).limit(PrevisionSite.Sites.SITES_MAX + 1L)
                .collect(Collectors.toSet());
        LocalDate jour = LocalDate.parse("2026-11-16");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PrevisionSite.Sites(locataire, deuxCentUn, jour, jour));
    }

    @Test
    void doitTraiterUnSiteHorsPorteeCommeIntrouvable() {
        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> prevoir(AUCUN_SITE, "2026-11-16", "2026-11-16"));
    }

    @Test
    void doitRefuserUnePeriodeDePlusDeTrenteEtUnJours() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> prevoir(TOUT_LE_TENANT, "2026-11-01", "2026-12-02"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "prevision.periode-invalide"));
    }

    @Test
    void doitAccepterTrenteEtUnJoursEtUnePrevisionParRepasEnVigueur() {
        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-01", "2026-12-01");

        // Assert
        assertThat(prevision.lignes()).hasSize(31).allSatisfy(ligne -> assertThat(ligne.typeRepasId()).isEqualTo(DINER));
    }

    @Test
    void doitSignalerQuAucunTypeDeRepasNEstDesigne() {
        // Arrange
        types = (tenant, role) -> Optional.empty();

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-16", "2026-11-16");

        // Assert
        assertThat(prevision.typesRepasDesignes()).isFalse();
        assertThat(prevision.lignes()).isEmpty();
        assertThat(prevision.strategie()).isEqualTo("correction-ecarts");
    }

    @Test
    void doitPrevoirLEffectifDesContingentsAvecLaStrategieContingents() {
        // Arrange
        strategie(CodeStrategie.CONTINGENTS);

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-16", "2026-11-16");

        // Assert
        assertThat(prevision.version()).isEqualTo(1);
        assertThat(prevision.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.prevu()).isEqualTo(EFFECTIF);
            assertThat(ligne.prevision().valeur()).isEqualTo(EFFECTIF);
            assertThat(ligne.prevision().minimum()).isEqualTo(EFFECTIF);
            assertThat(ligne.prevision().maximum()).isEqualTo(EFFECTIF);
            assertThat(ligne.prevision().facteurs()).extracting(PrevisionPresencesVue.Facteur::source).containsExactly("CEDULES");
            assertThat(ligne.constat()).isEqualTo(new PrevisionPresencesVue.Constat(OptionalInt.empty(), OptionalInt.empty()));
        });
    }

    @Test
    void doitCorrigerLeJourFuturParLEcartObserveDansLaFenetreQuiSAcheveAujourdhui() {
        // Arrange
        reels("2026-11-05", 10, 120);

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-20", "2026-11-20");

        // Assert
        assertThat(prevision.lignes()).singleElement().extracting(PrevisionPresencesVue.Ligne::prevision).satisfies(calcul -> {
            assertThat(calcul.valeur()).isEqualTo(120);
            assertThat(calcul.strategie()).isEqualTo("correction-ecarts");
            assertThat(calcul.repli()).isFalse();
            assertThat(calcul.facteurs()).extracting(PrevisionPresencesVue.Facteur::source).contains("HISTORIQUE");
        });
    }

    @Test
    void doitEcarterDeLHistoriqueLesPresencesExcluesDesCalculsEtLeDire() {
        // Arrange
        reels("2026-11-05", 9, 120);
        reels("2026-11-14", 1, 1_200);
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, camp.valeur(), LocalDate.parse("2026-11-14"),
                DINER));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, camp.valeur(), LocalDate.parse("2026-11-13"),
                SOUPER_RETIRE));

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-20", "2026-11-20");

        // Assert
        assertThat(prevision.lignes()).singleElement().extracting(PrevisionPresencesVue.Ligne::prevision).satisfies(calcul -> {
            assertThat(calcul.valeur()).isEqualTo(120);
            assertThat(calcul.facteurs()).filteredOn(facteur -> facteur.source().equals("EXCLUSIONS")).singleElement()
                    .satisfies(facteur -> {
                        assertThat(facteur.valeur()).isEqualByComparingTo("1");
                        assertThat(facteur.effet()).isZero();
                    });
        });
        assertThat(exclusions.demandes).singleElement().satisfies(demande -> {
            assertThat(demande.sites()).containsExactly(camp.valeur());
            assertThat(demande.au()).isEqualTo(LocalDate.parse("2026-11-15"));
        });
    }

    @Test
    void doitTaireLesExclusionsQuandAucunePresenceNEstEcartee() {
        // Arrange
        reels("2026-11-05", 10, 120);

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-20", "2026-11-20");

        // Assert
        assertThat(prevision.lignes().getFirst().prevision().facteurs()).extracting(PrevisionPresencesVue.Facteur::source)
                .doesNotContain("EXCLUSIONS");
    }

    @Test
    void doitReplierSurLesContingentsFauteDObservationsSuffisantes() {
        // Arrange
        reels("2026-11-13", 2, 120);

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-16", "2026-11-16");

        // Assert
        assertThat(prevision.lignes()).singleElement().extracting(PrevisionPresencesVue.Ligne::prevision).satisfies(calcul -> {
            assertThat(calcul.valeur()).isEqualTo(EFFECTIF);
            assertThat(calcul.repli()).isTrue();
            assertThat(calcul.strategie()).isEqualTo("contingents");
        });
    }

    @Test
    void doitAppliquerLesSeulsFacteursQuiCouvrentLeJour() {
        // Arrange
        strategie(CodeStrategie.CONTINGENTS);
        facteurs.ajouter(PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-17", -40)));

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-16", "2026-11-17");

        // Assert
        assertThat(prevision.lignes()).extracting(ligne -> ligne.prevision().valeur()).containsExactly(EFFECTIF, 90);
        assertThat(prevision.lignes().getLast().prevision().facteurs()).extracting(PrevisionPresencesVue.Facteur::source,
                PrevisionPresencesVue.Facteur::effet).contains(tuple("TRAVAUX", -60));
    }

    @Test
    void doitRendreLeReelEtLEcartDUnJourPasse() {
        // Arrange
        strategie(CodeStrategie.CONTINGENTS);
        reels("2026-11-14", 1, 140);

        // Act
        PrevisionPresencesVue prevision = prevoir(TOUT_LE_TENANT, "2026-11-14", "2026-11-14");

        // Assert
        assertThat(prevision.lignes()).singleElement().extracting(PrevisionPresencesVue.Ligne::constat)
                .isEqualTo(new PrevisionPresencesVue.Constat(OptionalInt.of(140), OptionalInt.of(-10)));
    }

    @Test
    void doitListerLesFacteursDuSiteQuiChevauchentLaPeriode() {
        // Arrange
        FacteurPrevision arret = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-19", -40));
        facteurs.ajouter(arret);
        facteurs.ajouter(PrevisionFabrique.facteur(locataire, camp, NatureFacteur.EVENEMENT,
                new PrevisionFabrique.Periode("2026-12-17", "2026-12-19", 10)));

        // Act
        List<FacteurVue> listes = new ListerFacteursGestionnaire(facteurs, lisible(TOUT_LE_TENANT)).traiter(new ListerFacteursRequete(locataire,
                camp, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30")));

        // Assert
        assertThat(listes).containsExactly(new FacteurVue(arret.id().valeur(), camp.valeur(), "TRAVAUX",
                arret.nature().type().valeur(), new FacteurVue.Periode(LocalDate.parse("2026-11-17"), LocalDate.parse("2026-11-19")),
                -40, "Facteur d'essai"));
    }

    @Test
    void doitRefuserLaListeDesFacteursDUnSiteHorsPortee() {
        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> new ListerFacteursGestionnaire(facteurs, lisible(AUCUN_SITE))
                .traiter(new ListerFacteursRequete(locataire, camp, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"))));
    }

    @Test
    void doitRefuserLaListeDesFacteursDUnSiteInconnuDuTenant() {
        // Arrange
        ListerFacteursRequete ailleurs = new ListerFacteursRequete(locataire, PrevisionFabrique.site(), LocalDate.parse("2026-11-01"),
                LocalDate.parse("2026-11-30"));

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> new ListerFacteursGestionnaire(facteurs,
                lisible(TOUT_LE_TENANT)).traiter(ailleurs));
    }

    @Test
    void doitRefuserLaPrevisionDUnSiteInconnuDuTenant() {
        // Arrange
        PrevoirPresencesGestionnaire gestionnaire = new PrevoirPresencesGestionnaire(
                new SourcesPrevision(CEDULES, presences, facteurs, parametres, exclusions), types,
                new PolitiquesPrevision(List.of(new PolitiquePrevisionContingents(), new PolitiquePrevisionCorrectionEcarts())),
                new EnvironnementPrevision(lisible(TOUT_LE_TENANT), horloge));
        PrevoirPresencesRequete ailleurs = new PrevoirPresencesRequete(new LocataireId(UUID.randomUUID()), camp,
                LocalDate.parse("2026-11-16"), LocalDate.parse("2026-11-16"));

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(ailleurs));
    }

    @Test
    void doitRefuserUnePeriodeQuiFinitAvantDeCommencer() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> prevoir(TOUT_LE_TENANT, "2026-11-16", "2026-11-15"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "prevision.periode-invalide"));
    }

    @Test
    void doitRefuserUnePeriodeDeFacteursDePlusDUnAn() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ListerFacteursGestionnaire(facteurs,
                        lisible(TOUT_LE_TENANT)).traiter(new ListerFacteursRequete(locataire, camp, LocalDate.parse("2026-01-01"),
                        LocalDate.parse("2027-01-02"))))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "prevision.facteur.periode-invalide"));
    }

    @Test
    void doitListerLesTypesDesTroisRolesEtRienSansDesignation() {
        // Arrange
        TypesPrevision seulementRepas = (tenant, role) -> role.equals(TypesPrevision.ROLE_REPAS)
                ? Optional.of(List.of(TYPE_DINER)) : Optional.empty();

        // Act
        TypesPrevisionVue vue = new ListerTypesPrevisionGestionnaire(seulementRepas).traiter(new ListerTypesPrevisionRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new TypesPrevisionVue(List.of(TYPE_DINER), List.of(), List.of()));
    }
}
