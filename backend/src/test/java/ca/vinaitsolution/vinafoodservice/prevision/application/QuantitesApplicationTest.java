package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresQuantitesCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.RecommanderQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.RecommanderQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EnvironnementQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EstimationsPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PrevisionSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.RecommandationQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresQuantitesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.QuantitesRecommandeesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopulariteObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionContingents;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionCorrectionEcarts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesPartsPrevues;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.FacteursMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.MetsConnusMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.MetsOffertsMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPopulariteMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPrevisionMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresQuantitesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PortionsServiesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PresencesReellesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.SurplusUtilisablesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.TypesMetsMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.TypesPrevisionMemoire;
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
 * Quantités recommandées sur doublures (VF-18, EF-25, EF-64 ; ADR 0104, 0138).
 *
 * <p>Jeu : l'équipe A (40 personnes) est présente chaque jour au camp ; du 5 au 14 novembre 2026, au dîner, 40 présents réels, le
 * sauté (casserole) 33 portions servies et le pouding (dessert) 11 — 75 % et 25 % des portions, 1,1 portion par convive. Le menu
 * approuvé du dîner du 16 sert le sauté et le pouding ; le chef demande aussi le poulet à la crème (casserole) et un mets inconnu.
 * Il reste au camp 5 portions de sauté laissées par le dîner du 15.
 */
class QuantitesApplicationTest {

    private final DonneesExcluesMemoire exclusions = new DonneesExcluesMemoire();

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final UUID EQUIPE = UUID.randomUUID();
    private static final LocalDate JOUR = LocalDate.of(2026, 11, 16);

    private static final CedulesSite CEDULES = new CedulesSite() {
        @Override
        public List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour) {
            return List.of(new RotationVue(EQUIPE, "Équipe A", 40, 14, 7));
        }

        @Override
        public List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au) {
            return du.datesUntil(au.plusDays(1)).map(jour -> new JourPresenceVue(jour, List.of(new ContingentPresentVue(EQUIPE,
                    "Équipe A", 40)))).toList();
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
    private final TypePlatId casserole = new TypePlatId(UUID.randomUUID());
    private final TypePlatId dessert = new TypePlatId(UUID.randomUUID());
    private final RecetteId saute = new RecetteId(UUID.randomUUID());
    private final RecetteId pouding = new RecetteId(UUID.randomUUID());
    private final RecetteId pouletCreme = new RecetteId(UUID.randomUUID());
    private final RecetteId inconnu = new RecetteId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-15T15:00:00Z"));
    private final ParametresQuantitesMemoire parametres = new ParametresQuantitesMemoire();
    private final PortionsServiesMemoire portions = new PortionsServiesMemoire();
    private final TypesMetsMemoire types = new TypesMetsMemoire();
    private final MetsConnusMemoire mets = new MetsConnusMemoire();
    private final MetsOffertsMemoire menus = new MetsOffertsMemoire();
    private final SurplusUtilisablesMemoire surplus = new SurplusUtilisablesMemoire();
    private final PresencesReellesMemoire reelles = new PresencesReellesMemoire();
    private final TypesPrevisionMemoire typesPrevision = new TypesPrevisionMemoire();

    QuantitesApplicationTest() {
        connaitre(saute, "Sauté", casserole);
        connaitre(pouding, "Pouding", dessert);
        connaitre(pouletCreme, "Poulet à la crème", casserole);
        for (int jour = 5; jour <= 14; jour++) {
            LocalDate date = LocalDate.of(2026, 11, jour);
            portions.ajouter(locataire, camp, new PortionServieVue(date, diner, saute, BigDecimal.valueOf(33)))
                    .ajouter(locataire, camp, new PortionServieVue(date, diner, pouding, BigDecimal.valueOf(11)));
            reelles.enregistrer(PrevisionFabrique.presence(locataire, new PresenceReelle.Repas(camp, date, diner), 40));
        }
        typesPrevision.designer(locataire, TypesPrevision.ROLE_REPAS, List.of(new TypePrevisionVue(diner.valeur(), "DINER",
                Map.of("fr-CA", "Dîner"), true)));
        menus.servir(locataire, new MetsOfferts.Repas(camp.valeur(), JOUR, diner.valeur()), List.of(saute.valeur(), pouding.valeur()));
        surplus.inscrire(new SurplusUtilisablesMemoire.Inscrit(locataire, camp, new SurplusUtilisablesMemoire.Laisse(JOUR.minusDays(1),
                diner), saute, BigDecimal.valueOf(5), JOUR.plusDays(1)));
    }

    private void connaitre(RecetteId recette, String nom, TypePlatId type) {
        mets.connaitre(locataire, recette, nom, type);
        types.typer(locataire, recette, type);
    }

    private RecommanderQuantitesGestionnaire gestionnaire(PorteeUtilisateur portee) {
        EstimationsPopularite popularite = new EstimationsPopularite(new SourcesPopularite(portions, types, CEDULES,
                new ParametresPopulariteMemoire(), exclusions), new PolitiquesPopularite(List.of(new PolitiquePopulariteObservee())), horloge);
        PrevisionSite presences = new PrevisionSite(new SourcesPrevision(CEDULES, reelles, new FacteursMemoire(),
                new ParametresPrevisionMemoire(), exclusions), typesPrevision, new PolitiquesPrevision(List.of(new PolitiquePrevisionContingents(),
                new PolitiquePrevisionCorrectionEcarts())), horloge);
        EnvironnementQuantites environnement = new EnvironnementQuantites(new PolitiquesQuantites(List.of(
                new PolitiqueQuantitesPartsPrevues(), new PolitiqueQuantitesConsommationObservee())), presences, reelles);
        return new RecommanderQuantitesGestionnaire(new RecommandationQuantites(new SourcesQuantites(menus, mets, surplus, parametres),
                popularite, environnement), new SiteLisible(portee, (tenant, site) -> tenant.equals(locataire) && site.equals(camp)));
    }

    private QuantitesRecommandeesVue recommander(Optional<LocalDate> jour, List<RecetteId> demandes) {
        return gestionnaire(TOUT_LE_TENANT).traiter(new RecommanderQuantitesRequete(locataire, camp, diner, jour, demandes));
    }

    private void parametrer(String strategie, boolean deduireSurplus) {
        new RemplacerParametresQuantitesGestionnaire(parametres, horloge).traiter(new RemplacerParametresQuantitesCommande(locataire,
                VersionAgregat.INITIALE, new RemplacerParametresQuantitesCommande.Reglage(strategie, 56, 5, deduireSurplus),
                PrevisionFabrique.AUTEUR));
    }

    private static Optional<Integer> portions(QuantitesRecommandeesVue.MetsRecommande mets) {
        return mets.quantite().map(QuantitesRecommandeesVue.Quantite::portions);
    }

    @Test
    void doitRecommanderLesMetsDuMenuPuisCeuxDemandes() {
        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of(pouletCreme, inconnu, saute));

        // Assert
        assertThat(vue.repas()).isEqualTo(new QuantitesRecommandeesVue.Repas(JOUR, diner.valeur(), true));
        assertThat(vue.parametres()).isEqualTo(new QuantitesRecommandeesVue.Parametres("consommation-observee", 0, false));
        assertThat(vue.frequentation()).hasValueSatisfying(prevision -> assertThat(prevision.valeur()).isEqualTo(40));
        assertThat(vue.mets()).extracting(QuantitesRecommandeesVue.MetsRecommande::recetteId, QuantitesRecommandeesVue.MetsRecommande::nom,
                QuantitesRecommandeesVue.MetsRecommande::auMenu, QuantitesApplicationTest::portions).containsExactly(
                tuple(saute.valeur(), Optional.of("Sauté"), true, Optional.of(17)),
                tuple(pouding.valeur(), Optional.of("Pouding"), true, Optional.of(11)),
                tuple(pouletCreme.valeur(), Optional.of("Poulet à la crème"), false, Optional.of(17)),
                tuple(inconnu.valeur(), Optional.empty(), false, Optional.empty()));
    }

    @Test
    void doitExpliquerChaqueQuantiteParSesFacteurs() {
        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        QuantitesRecommandeesVue.Quantite saute = vue.mets().get(0).quantite().orElseThrow();
        assertThat(saute.part()).isEqualByComparingTo("75.00");
        assertThat(saute.repli()).isFalse();
        assertThat(saute.facteurs()).extracting(QuantitesRecommandeesVue.Facteur::source, QuantitesRecommandeesVue.Facteur::retenu,
                QuantitesRecommandeesVue.Facteur::effet, QuantitesRecommandeesVue.Facteur::observations).containsExactly(
                tuple("FREQUENTATION", true, 40, 0), tuple("POPULARITE", true, -10, 0), tuple("CONSOMMATION", true, 3, 10),
                tuple("SURPLUS", false, 0, 0));
        assertThat(saute.facteurs().get(3).valeur()).isEqualByComparingTo("5");
        assertThat(vue.popularite()).hasValueSatisfying(popularite -> assertThat(popularite.estimation().estimee()).isTrue());
    }

    @Test
    void doitIgnorerLesJoursSansPresenceReelleDuRepas() {
        // Arrange
        LocalDate ferme = LocalDate.of(2026, 11, 4);
        portions.ajouter(locataire, camp, new PortionServieVue(ferme, diner, saute, BigDecimal.valueOf(80)));
        reelles.enregistrer(PrevisionFabrique.presence(locataire, new PresenceReelle.Repas(camp, ferme, diner), 0));
        reelles.enregistrer(PrevisionFabrique.presence(locataire, new PresenceReelle.Repas(camp, ferme,
                new TypeRepasId(UUID.randomUUID())), 40));

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        QuantitesRecommandeesVue.Facteur consommation = vue.mets().get(0).quantite().orElseThrow().facteurs().get(2);
        assertThat(consommation.observations()).isEqualTo(10);
        assertThat(consommation.valeur()).isEqualByComparingTo("1.10");
    }

    @Test
    void doitEcarterDeLaConsommationLesRepasExclusDesCalculsEtLeDire() {
        // Arrange
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, camp.valeur(), LocalDate.of(2026, 11, 13),
                diner.valeur()));
        exclusions.exclure(locataire, new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, camp.valeur(), LocalDate.of(2026, 11, 14),
                diner.valeur()));

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        List<QuantitesRecommandeesVue.Facteur> facteurs = vue.mets().get(0).quantite().orElseThrow().facteurs();
        assertThat(facteurs.get(2).observations()).isEqualTo(8);
        assertThat(facteurs.getLast()).extracting(QuantitesRecommandeesVue.Facteur::source, QuantitesRecommandeesVue.Facteur::retenu,
                QuantitesRecommandeesVue.Facteur::effet, QuantitesRecommandeesVue.Facteur::observations)
                .containsExactly("EXCLUSIONS", false, 0, 2);
        assertThat(facteurs.getLast().valeur()).isEqualByComparingTo("2");
    }

    @Test
    void doitPartagerLaPartDUnTypeEntreSesMets() {
        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of(pouletCreme));

        // Assert
        assertThat(vue.mets()).extracting(mets -> mets.quantite().orElseThrow().part().toPlainString())
                .containsExactly("37.50", "25.00", "37.50");
    }

    @Test
    void doitDeduireLesSurplusQuandLeTenantLeVeut() {
        // Arrange
        parametrer("consommation-observee", true);

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        assertThat(portions(vue.mets().get(0))).contains(28);
        assertThat(vue.mets().get(0).quantite().orElseThrow().facteurs().get(3).effet()).isEqualTo(-5);
        assertThat(vue.parametres().deduireSurplus()).isTrue();
    }

    @Test
    void doitAppliquerLaStrategieChoisieParLeTenant() {
        // Arrange
        parametrer("parts-prevues", false);

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        assertThat(vue.mets()).extracting(QuantitesApplicationTest::portions).containsExactly(Optional.of(30), Optional.of(10));
        assertThat(vue.parametres().strategie()).isEqualTo("parts-prevues");
    }

    @Test
    void doitSeReplierSurDesPartsEgalesSansHistorique() {
        // Arrange
        menus.servir(locataire, new MetsOfferts.Repas(camp.valeur(), LocalDate.of(2026, 10, 1), diner.valeur()),
                List.of(saute.valeur(), pouding.valeur()));

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(LocalDate.of(2026, 10, 1)), List.of());

        // Assert
        assertThat(vue.popularite()).hasValueSatisfying(popularite -> assertThat(popularite.estimation().estimee()).isFalse());
        assertThat(vue.mets()).extracting(mets -> mets.quantite().orElseThrow()).allSatisfy(quantite -> {
            assertThat(quantite.part()).isEqualByComparingTo("50.00");
            assertThat(quantite.repli()).isTrue();
            assertThat(quantite.portions()).isEqualTo(20);
        });
    }

    @Test
    void doitSeReplierSurDesPartsEgalesAuDelaDeHuitTypesOfferts() {
        // Arrange
        List<RecetteId> neuf = IntStream.range(0, 9).mapToObj(rang -> new RecetteId(UUID.randomUUID())).toList();
        neuf.forEach(recette -> mets.connaitre(locataire, recette, "Mets", new TypePlatId(UUID.randomUUID())));

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), neuf);

        // Assert
        assertThat(vue.popularite()).isEmpty();
        assertThat(vue.mets()).hasSize(11).extracting(mets -> mets.quantite().orElseThrow().part().toPlainString())
                .containsOnly("9.09");
    }

    @Test
    void doitRendreLesMetsSansQuantiteSansTypesDeRepasDesignes() {
        // Arrange
        typesPrevision.designer(locataire, TypesPrevision.ROLE_REPAS, List.of());

        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.of(JOUR), List.of());

        // Assert
        assertThat(vue.frequentation()).isEmpty();
        assertThat(vue.mets()).hasSize(2).allSatisfy(mets -> assertThat(mets.quantite()).isEmpty());
    }

    @Test
    void doitNeRienRecommanderAUnRepasSansMenuNiMetsDemande() {
        // Act
        QuantitesRecommandeesVue vue = recommander(Optional.empty(), List.of());

        // Assert
        assertThat(vue.repas()).isEqualTo(new QuantitesRecommandeesVue.Repas(LocalDate.of(2026, 11, 15), diner.valeur(), false));
        assertThat(vue.mets()).isEmpty();
        assertThat(vue.popularite()).isEmpty();
    }

    @Test
    void doitRefuserPlusDeTrenteMetsDemandes() {
        // Arrange
        List<RecetteId> trop = IntStream.range(0, 31).mapToObj(rang -> new RecetteId(UUID.randomUUID())).toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> recommander(Optional.of(JOUR), trop))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recettes", "prevision.quantites.mets-trop-nombreux"));
    }

    @Test
    void doitTaireUnSiteHorsDeLaPortee() {
        // Arrange
        RecommanderQuantitesRequete requete = new RecommanderQuantitesRequete(locataire, camp, diner, Optional.of(JOUR), List.of());

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> gestionnaire(AUCUN_SITE).traiter(requete));
    }

    @Test
    void doitLireLesParametresParDefaut() {
        // Act
        ParametresQuantitesVue vue = new LireParametresQuantitesGestionnaire(parametres).traiter(
                new LireParametresQuantitesRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresQuantitesVue("consommation-observee", 56, 5, false, 0));
    }

    @Test
    void doitLireLesParametresEnregistres() {
        // Arrange
        parametrer("parts-prevues", true);

        // Act
        ParametresQuantitesVue vue = new LireParametresQuantitesGestionnaire(parametres).traiter(
                new LireParametresQuantitesRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresQuantitesVue("parts-prevues", 56, 5, true, 1));
    }

    @Test
    void doitRefuserToutesLesErreursDuReglageEnUneFois() {
        // Arrange
        RemplacerParametresQuantitesCommande commande = new RemplacerParametresQuantitesCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerParametresQuantitesCommande.Reglage("moyenne", 3, 99, null), PrevisionFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new RemplacerParametresQuantitesGestionnaire(parametres, horloge).traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("strategie", "fenetreJours", "minimumObservations", "deduireSurplus");
    }
}
