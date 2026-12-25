package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AccuserAlerteCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DemandeMesure;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FacteursAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ResultatAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertesIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlertesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Alertes calculées à la lecture (VF-14, EF-47) : chaque type, ses seuils, la portée, les accusés, l'indicateur du tableau de bord. */
class AlertesPilotageTest {

    private BancAlertes banc;

    @BeforeEach
    void preparer() {
        banc = new BancAlertes().toutLeTenant();
    }

    @Test
    void doitSignalerLesLotsAUtiliserEnPrioriteDansLeDelaiDuTenant() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Farine tout usage", AUJOURDHUI.plusDays(3), "10", Optional.of(banc.kg)));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Riz", AUJOURDHUI.plusDays(4), "5", Optional.of(banc.kg)));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.UTILISER_EN_PRIORITE);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.INFORMATION);
            assertThat(alerte.objet().nature()).isEqualTo(NatureObjetAlerte.LOT);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::code, Alerte.Facteur::valeur).containsExactly(
                    tuple(FacteursAlerte.PEREMPTION, "2026-12-08"),
                    tuple(FacteursAlerte.JOURS_RESTANTS, "3"),
                    tuple(FacteursAlerte.QUANTITE_RESTANTE, "10"),
                    tuple(FacteursAlerte.UNITE, "KG"),
                    tuple(FacteursAlerte.SEUIL_JOURS, "3"),
                    tuple(FacteursAlerte.NUMERO_LOT, "L-2026-12-08"));
        });
    }

    @Test
    void doitSignalerCritiqueUnLotPerimeEncoreEnStock() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait 2 %", AUJOURDHUI.minusDays(1), "4", Optional.of(UUID.randomUUID())));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.DATE_LIMITE);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::code).doesNotContain(FacteursAlerte.UNITE);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::valeur).contains("-1");
        });
    }

    @Test
    void doitSignalerLesProduitsCongelesASaDateLimite() {
        // Arrange
        banc.ajouter(banc.inventaire.congelations, banc.camp, new EcheanceAlerteVue(UUID.randomUUID(), "Pâté chinois", Optional.empty(), AUJOURDHUI.plusDays(1), new BigDecimal("12"),
                Optional.empty()));
        banc.ajouter(banc.inventaire.congelations, banc.camp, banc.echeance("Bœuf haché", AUJOURDHUI.plusDays(2), "3", Optional.empty()));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.DATE_LIMITE);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.objet().nature()).isEqualTo(NatureObjetAlerte.CONGELATION);
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::code).containsExactly(FacteursAlerte.DATE_LIMITE,
                    FacteursAlerte.JOURS_RESTANTS, FacteursAlerte.QUANTITE_RESTANTE, FacteursAlerte.SEUIL_JOURS);
        });
    }

    @Test
    void doitSignalerLesSurplusDAuMoinsLeSeuilDePortions() {
        // Arrange
        banc.parametres.enregistrer(parametres(TypeAlerte.SURPLUS, true, 5), VersionAgregat.INITIALE);
        banc.ajouter(banc.surplus, banc.camp, banc.echeance("Poulet à la crème", AUJOURDHUI, "6", Optional.empty()));
        banc.ajouter(banc.surplus, banc.camp, banc.echeance("Soupe", AUJOURDHUI.plusDays(2), "4", Optional.empty()));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.SURPLUS);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.objet().nom()).isEqualTo("Poulet à la crème");
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::valeur).containsExactly("2026-12-05", "0", "6", "5");
        });
    }

    @Test
    void doitSignalerUnStockAuNiveauCritiqueOuDansSaMarge() {
        // Arrange
        UUID sucre = UUID.randomUUID();
        UUID sel = UUID.randomUUID();
        banc.parametres.enregistrer(niveaux(Map.of(banc.farine, "20", sucre, "10", sel, "5", UUID.randomUUID(), "1")),
                VersionAgregat.INITIALE);
        banc.inventaire.positions.put(banc.camp, List.of(banc.position(banc.farine, "19", Optional.empty()),
                banc.position(sucre, "11.5", Optional.empty()), banc.position(sel, "9", Optional.empty())));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.INVENTAIRE_CRITIQUE);

        // Assert
        assertThat(alertes).extracting(alerte -> alerte.objet().id(), Alerte::gravite).containsExactly(
                tuple(banc.farine, GraviteAlerte.CRITIQUE),
                tuple(sucre, GraviteAlerte.AVERTISSEMENT));
        assertThat(alertes.getFirst().facteurs()).extracting(Alerte.Facteur::valeur).containsExactly("19", "20", "20", "KG");
    }

    @Test
    void doitIgnorerLeStockCritiqueSansNiveauFixe() {
        // Arrange
        banc.inventaire.positions.put(banc.camp, List.of(banc.position(banc.farine, "0", Optional.empty())));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.INVENTAIRE_CRITIQUE);

        // Assert
        assertThat(alertes).isEmpty();
    }

    @Test
    void doitSignalerLesEcartsDInventaireDAuMoinsLeSeuil() {
        // Arrange
        UUID sucre = UUID.randomUUID();
        UUID sel = UUID.randomUUID();
        banc.inventaire.positions.put(banc.camp, List.of(banc.position(banc.farine, "20", Optional.of("-12.5")),
                banc.position(sucre, "20", Optional.of("25")), banc.position(sel, "20", Optional.of("3")),
                banc.position(UUID.randomUUID(), "20", Optional.empty()),
                new PositionAlerteVue(UUID.randomUUID(), "Œufs", banc.kg,
                        BigDecimal.TEN, Optional.of(new PositionAlerteVue.Compte(BigDecimal.ONE, Instant.EPOCH, Optional.empty())))));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.ECART);

        // Assert
        assertThat(alertes).extracting(alerte -> alerte.objet().id(), Alerte::gravite).containsExactly(
                tuple(sucre, GraviteAlerte.CRITIQUE),
                tuple(banc.farine, GraviteAlerte.AVERTISSEMENT));
        assertThat(alertes.getLast().facteurs()).extracting(Alerte.Facteur::valeur)
                .containsExactly("-12.5", "10", "18", "2026-12-01", "20", "KG");
    }

    @Test
    void doitDaterLeCompteDuSoirAuJourCivilDeLaPlateforme() {
        // Arrange
        banc.inventaire.positions.put(banc.camp, List.of(new PositionAlerteVue(banc.farine, "Farine tout usage", banc.kg,
                new BigDecimal("20"), Optional.of(new PositionAlerteVue.Compte(new BigDecimal("18"),
                Instant.parse("2026-12-02T02:00:00Z"), Optional.of(new BigDecimal("-12.5")))))));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.ECART);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> assertThat(alerte.facteurs())
                .filteredOn(facteur -> facteur.code().equals("COMPTE_LE")).extracting(Alerte.Facteur::valeur)
                .containsExactly("2026-12-01"));
    }

    @Test
    void doitSignalerUnePartDePertesSignificativeSurLaSemaine() {
        // Arrange
        servir(banc.camp, "80");
        perdre(banc.camp, "20");
        servir(banc.cafeteria, "95");
        perdre(banc.cafeteria, "5");

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.ECART);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.objet().nature()).isEqualTo(NatureObjetAlerte.PERTES);
            assertThat(alerte.siteId()).isEqualTo(banc.camp);
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::valeur)
                    .containsExactly("20", "80", "20", "10", "2026-11-29", "2026-12-05");
        });
    }

    @Test
    void doitTaireUnTypeDesactiveParLeTenant() {
        // Arrange
        banc.parametres.enregistrer(parametres(TypeAlerte.DATE_LIMITE, false, 1),
                VersionAgregat.INITIALE);
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait 2 %", AUJOURDHUI.minusDays(1), "4", Optional.empty()));

        // Act
        List<Alerte> alertes = alertes(TypeAlerte.DATE_LIMITE);

        // Assert
        assertThat(alertes).isEmpty();
    }

    @Test
    void doitNeCalculerChaqueSourceQueSurLesSitesOuElleEstLisible() {
        // Arrange
        banc.permissions.clear();
        banc.limiter(SourceAlertes.LECTURE_INVENTAIRE, banc.camp);
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(1), "4", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.cafeteria, banc.echeance("Lait", AUJOURDHUI.minusDays(1), "4", Optional.empty()));
        banc.ajouter(banc.surplus, banc.camp, banc.echeance("Soupe", AUJOURDHUI, "6", Optional.empty()));

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.empty());

        // Assert
        assertThat(resultat.sites()).extracting(site -> site.id()).containsExactly(banc.camp);
        assertThat(resultat.alertes()).extracting(vue -> vue.alerte().siteId(), vue -> vue.alerte().type())
                .containsExactly(tuple(banc.camp, TypeAlerte.DATE_LIMITE));
    }

    @Test
    void doitRefuserUnSiteSansAlerteLisible() {
        // Arrange
        banc.permissions.clear();
        banc.limiter(SourceAlertes.LECTURE_PRODUCTION, banc.camp);

        // Act & Assert
        assertThatThrownBy(() -> banc.calcul().alertes(banc.locataire, Optional.of(banc.cafeteria)))
                .isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitAnnoncerUneSourceEnPanneSansEteindreLesAutres() {
        // Arrange
        banc.surplusEnPanne = true;
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(1), "4", Optional.empty()));

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.of(banc.camp));

        // Assert
        assertThat(resultat.indisponibles()).containsExactly("SURPLUS");
        assertThat(resultat.alertes()).hasSize(1);
    }

    @Test
    void doitNommerChaqueSourceInventaireEnPanne() {
        // Arrange
        banc.parametres.enregistrer(niveaux(Map.of(banc.farine, "20")), VersionAgregat.INITIALE);
        banc.inventaire.enPanne = true;

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.of(banc.camp));

        // Assert
        assertThat(resultat.indisponibles()).containsExactlyInAnyOrder("LOTS_PRIORITAIRES", "LOTS_PERIMES", "CONGELATIONS",
                "STOCKS_CRITIQUES", "ECARTS_INVENTAIRE");
    }

    @Test
    void doitFiltrerSurLaGraviteParmiLesAlertesDuType() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.plusDays(1), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Riz", AUJOURDHUI.plusDays(3), "1", Optional.empty()));

        // Act
        AlertesPilotageVue page = lister(new AlertesRequete.Filtres(Optional.empty(), Optional.of("UTILISER_EN_PRIORITE"),
                Optional.of("AVERTISSEMENT"), Optional.empty()), new Pagination(1, 20));

        // Assert
        assertThat(page.page().elements()).extracting(vue -> vue.alerte().objet().nom()).containsExactly("Lait");
    }

    @Test
    void doitOrdonnerDeLaPlusGraveALaMoinsGravePuisParEcheance() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Riz", AUJOURDHUI.plusDays(3), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.cafeteria, banc.echeance("Pain", AUJOURDHUI.plusDays(2), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(2), "1", Optional.empty()));
        banc.ajouter(banc.surplus, banc.camp, banc.echeance("Soupe", AUJOURDHUI, "6", Optional.empty()));

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.empty());

        // Assert
        assertThat(resultat.alertes()).extracting(vue -> vue.alerte().objet().nom()).containsExactly("Lait", "Soupe", "Pain", "Riz");
    }

    @Test
    void doitFiltrerEtPaginerLesAlertesActives() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(2), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Pain", AUJOURDHUI.minusDays(1), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Riz", AUJOURDHUI.plusDays(3), "1", Optional.empty()));
        String cleLait = banc.calcul().alertes(banc.locataire, Optional.empty()).alertes().getFirst().alerte().cle();
        banc.accuser().traiter(accuse(cleLait, banc.camp, "TRAITEE", Optional.of("Jeté")));

        // Act
        AlertesPilotageVue page = lister(new AlertesRequete.Filtres(Optional.of(banc.camp), Optional.of("DATE_LIMITE"),
                Optional.of("CRITIQUE"), Optional.empty()), new Pagination(1, 20));

        // Assert
        assertThat(page.page().elements()).extracting(vue -> vue.alerte().objet().nom()).containsExactly("Pain");
        assertThat(lister(filtres(Optional.of("TRAITEE")), new Pagination(1, 20)).page().elements())
                .extracting(AlerteVue::etat).containsExactly(EtatAlerte.TRAITEE);
        assertThat(lister(filtres(Optional.empty()), new Pagination(2, 1)).page().elements())
                .extracting(vue -> vue.alerte().objet().nom()).containsExactly("Riz");
        assertThat(lister(filtres(Optional.empty()), new Pagination(9, 20)).page().elements()).isEmpty();
    }

    @Test
    void doitRefuserDesFiltresInconnus() {
        // Act & Assert
        assertThatThrownBy(() -> lister(new AlertesRequete.Filtres(Optional.empty(), Optional.of("METEO"), Optional.of("GRAVE"),
                Optional.empty()), new Pagination(1, 20))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneGraviteInconnue() {
        // Arrange
        AlertesRequete.Filtres gravite = new AlertesRequete.Filtres(Optional.empty(), Optional.empty(), Optional.of("GRAVE"), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> lister(gravite, new Pagination(1, 20))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnEtatInconnu() {
        // Act & Assert
        assertThatThrownBy(() -> lister(filtres(Optional.of("OUBLIEE")), new Pagination(1, 20))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAccuserUneAlerteLisibleCommeVue() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(2), "1", Optional.empty()));
        String cle = banc.calcul().alertes(banc.locataire, Optional.empty()).alertes().getFirst().alerte().cle();

        // Act
        banc.accuser().traiter(accuse(cle, banc.camp, "VUE", Optional.empty()));

        // Assert
        assertThat(banc.accuses.ajoutes).singleElement().satisfies(accuse -> {
            assertThat(accuse.auteur()).isEqualTo(BancAlertes.CHEF);
            assertThat(accuse.le()).isEqualTo(banc.horloge.maintenant());
        });
        assertThat(banc.calcul().alertes(banc.locataire, Optional.empty()).alertes().getFirst().etat()).isEqualTo(EtatAlerte.VUE);
    }

    @Test
    void doitGarderAuDonneurDOrdreSonAlerteDeBudgetQuandLePrestataireAccuseSaPart() {
        // Arrange
        banc.limiter("finance.budget.lire", banc.camp);
        UUID budget = UUID.randomUUID();
        UUID prestataire = UUID.randomUUID();
        banc.budgets.add(depassement(budget, Optional.of(prestataire)));
        String cleDeLaPart = banc.calculDesBudgets().alertes(banc.locataire, Optional.empty()).alertes().getFirst().alerte().cle();
        banc.accuserDesBudgets().traiter(accuse(cleDeLaPart, banc.camp, "VUE", Optional.empty()));
        banc.budgets.clear();
        banc.budgets.add(depassement(budget, Optional.empty()));

        // Act
        AlerteVue duSiteEntier = banc.calculDesBudgets().alertes(banc.locataire, Optional.empty()).alertes().getFirst();

        // Assert
        assertThat(cleDeLaPart).endsWith("/" + prestataire);
        assertThat(duSiteEntier.alerte().cle()).isNotEqualTo(cleDeLaPart);
        assertThat(duSiteEntier.etat()).isEqualTo(EtatAlerte.NOUVELLE);
    }

    /** Budget annuel du camp déjà dépassé (critique), mesuré sur la part de ce prestataire ou sur le site entier. */
    private BudgetSitePilotageVue depassement(UUID budget, Optional<UUID> partDe) {
        return new BudgetSitePilotageVue(banc.camp, budget, 2026, new BudgetSitePilotageVue.Montants(new BigDecimal("1200.00"),
                new BigDecimal("1100.00"), new BigDecimal("1300.00"), BigDecimal.ZERO, new BigDecimal("-100.00")),
                Optional.of(new BigDecimal("18.2")), partDe);
    }

    @Test
    void doitRefuserDAccuserUneAlerteIntrouvable() {
        // Act & Assert
        assertThatThrownBy(() -> banc.accuser().traiter(accuse("DATE_LIMITE:LOT:x:y", banc.camp, "VUE", Optional.empty())))
                .isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    void doitRefuserUnAccuseIncompletSurChaqueChamp() {
        // Arrange
        AccuserAlerteCommande commande = new AccuserAlerteCommande(banc.locataire, new AccuserAlerteCommande.Accuse(Optional.of(" "),
                Optional.empty(), Optional.empty(), Optional.empty()), BancAlertes.CHEF);

        // Act & Assert
        assertThatThrownBy(() -> banc.accuser().traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().stream().map(erreur -> erreur.champ()).toList())
                .isEqualTo(List.of("cle", "siteId", "etat"));
    }

    @Test
    void doitCompterLesAlertesActivesDansLIndicateurDuTableauDeBord() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(2), "1", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Riz", AUJOURDHUI.plusDays(3), "1", Optional.empty()));
        banc.surplusEnPanne = true;

        // Act
        MesureIndicateur mesure = new SourceAlertesIndicateur(banc.calcul()).mesurer(new DemandeMesure(banc.locataire,
                Set.of(banc.camp, banc.cafeteria), ProfilTableau.GESTIONNAIRE, AUJOURDHUI));

        // Assert
        assertThat(mesure.valeurs().valeur()).contains(BigDecimal.valueOf(2));
        assertThat(mesure.valeurs().estPartiel()).isTrue();
        assertThat(mesure.facteurs()).extracting(MesureIndicateur.Facteur::valeur).containsExactly(BigDecimal.ONE, BigDecimal.ZERO,
                BigDecimal.ONE);
        assertThat(mesure.parSite()).containsEntry(banc.cafeteria, BigDecimal.ZERO);
    }

    @Test
    void doitLireChaqueSourceDInventaireUneFoisPourTousLesSitesDansUneSeuleLecture() {
        // Arrange
        banc.ajouter(banc.inventaire.lots, banc.camp, banc.echeance("Lait", AUJOURDHUI.minusDays(1), "4", Optional.empty()));
        banc.ajouter(banc.inventaire.lots, banc.cafeteria, banc.echeance("Crème", AUJOURDHUI.minusDays(1), "2", Optional.empty()));

        // Act
        AlertesPilotageVue page = lister(filtres(Optional.empty()), new Pagination(1, 20));

        // Assert
        assertThat(page.page().elements()).extracting(vue -> vue.alerte().siteId()).contains(banc.camp, banc.cafeteria);
        assertThat(banc.inventaire.lectures).isEqualTo(4);
        assertThat(banc.lecture.lectures()).isEqualTo(1);
    }

    @Test
    void doitAnnoncerLesPertesIndisponiblesAuDelaDesServicesLisiblesEnUneLecture() {
        // Arrange
        repeterAuDelaDesFaits(() -> servir(banc.camp, "1"));

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.empty());

        // Assert
        assertThat(resultat.indisponibles()).containsExactly("PERTES");
    }

    @Test
    void doitAnnoncerLesPertesIndisponiblesAuDelaDesPertesLisiblesEnUneLecture() {
        // Arrange
        repeterAuDelaDesFaits(() -> perdre(banc.cafeteria, "1"));

        // Act
        ResultatAlertes resultat = banc.calcul().alertes(banc.locataire, Optional.empty());

        // Assert
        assertThat(resultat.indisponibles()).containsExactly("PERTES");
    }

    private List<Alerte> alertes(TypeAlerte type) {
        return banc.calcul().alertes(banc.locataire, Optional.empty()).alertes().stream().map(AlerteVue::alerte)
                .filter(alerte -> alerte.type() == type).toList();
    }

    private AlertesPilotageVue lister(AlertesRequete.Filtres filtres, Pagination pagination) {
        return banc.alertes().traiter(new AlertesRequete(banc.locataire, filtres, pagination));
    }

    private static AlertesRequete.Filtres filtres(Optional<String> etat) {
        return new AlertesRequete.Filtres(Optional.empty(), Optional.empty(), Optional.empty(), etat);
    }

    private AccuserAlerteCommande accuse(String cle, UUID site, String etat, Optional<String> motif) {
        return new AccuserAlerteCommande(banc.locataire, new AccuserAlerteCommande.Accuse(Optional.of(cle), Optional.of(site),
                Optional.of(etat), motif), BancAlertes.CHEF);
    }

    private ParametresAlertes parametres(TypeAlerte type, boolean actif,
                                                                                                  int seuil) {
        return ParametresFixes.avec(banc.locataire, List.of(new ReglageAlerte(type,
                actif, seuil)), Map.of());
    }

    private ParametresAlertes niveaux(Map<UUID, String> niveaux) {
        return ParametresFixes.avec(banc.locataire, List.of(), niveaux);
    }

    /** Un fait de plus que la borne des agrégats lus en une fois. */
    private static void repeterAuDelaDesFaits(Runnable fait) {
        IntStream.rangeClosed(0, ProductionPilotage.FAITS_MAX).forEach(rang -> fait.run());
    }

    private void servir(UUID site, String portions) {
        banc.production.servir(banc.locataire, new ProductionPilotageContrat.Servi(site, AUJOURDHUI.minusDays(2), UUID.randomUUID(),
                UUID.randomUUID(), "Poulet", new BigDecimal(portions)));
    }

    private void perdre(UUID site, String portions) {
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(site, AUJOURDHUI.minusDays(1), Optional.empty(),
                UUID.randomUUID(), new ProductionPilotageContrat.Perdu.Detail(true, "Poulet", new BigDecimal(portions), Optional.empty(),
                false), ProductionPilotageContrat.Perdu.COMMUN));
    }
}
