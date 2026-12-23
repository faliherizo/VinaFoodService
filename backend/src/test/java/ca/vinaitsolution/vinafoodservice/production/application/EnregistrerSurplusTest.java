package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerSurplusCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.RemplacerParametresProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.RemplacerParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.VersionParametresVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.SurplusDisponible;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Registre des surplus (VF-13, CA-4 ; EF-45) et paramètres de production du tenant (CA-8). */
class EnregistrerSurplusTest {

    private static final String S = "production.surplus.";

    private final BancProduction banc = new BancProduction();

    @Test
    void doitInscrireUnSurplusRattacheALaProductionEtPublierSaDisponibilite() {
        // Arrange
        banc.production().traiter(new EnregistrerProductionCommande(banc.locataire, new EnregistrerProductionCommande.Repas(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(banc.diner)),
                List.of(new EnregistrerProductionCommande.Ligne(Optional.of(banc.poulet.valeur()), new BigDecimal("60"),
                        new BigDecimal("62"), new BigDecimal("50"), null)), CHEF));
        banc.publies.clear();

        // Act
        SurplusId id = banc.surplus().traiter(commande(JOUR, banc.poulet.valeur(), "12", Optional.empty()));

        // Assert
        SurplusVue inscrit = banc.registres.surplus(banc.locataire, banc.camp, JOUR, new Pagination(1, 20)).elements().getFirst();
        assertThat(inscrit.id()).isEqualTo(id.valeur());
        assertThat(inscrit.productionId()).isPresent();
        assertThat(inscrit.conservation().utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(2));
        assertThat(inscrit.conservation().nomLieu()).isEqualTo("Chambre froide");
        assertThat(banc.publies).singleElement().isEqualTo(new SurplusDisponible(banc.locataire, id.valeur(), banc.camp.valeur(),
                banc.poulet.valeur(), new BigDecimal("12"), JOUR.plusDays(2)));
    }

    @Test
    void doitRetenirLaDateLimiteSaisieSansProductionARattacher() {
        // Arrange
        EnregistrerSurplusCommande commande = commande(JOUR.minusDays(7), banc.pouding.valeur(), "4.5", Optional.of(JOUR));

        // Act
        banc.surplus().traiter(commande);

        // Assert
        assertThat(banc.registres.surplus(banc.locataire, banc.camp, JOUR, new Pagination(1, 20)).elements()).singleElement()
                .satisfies(surplus -> {
                    assertThat(surplus.productionId()).isEmpty();
                    assertThat(surplus.conservation().utiliserAuPlusTard()).isEqualTo(JOUR);
                });
    }

    @Test
    void doitNeRattacherAucuneProductionDUnAutreMetsDuMemeRepas() {
        // Arrange
        produire(banc.diner);

        // Act
        banc.surplus().traiter(commande(JOUR, banc.pouding.valeur(), "4", Optional.empty()));

        // Assert
        assertThat(banc.registres.surplus(banc.locataire, banc.camp, JOUR, new Pagination(1, 20)).elements()).singleElement()
                .satisfies(surplus -> assertThat(surplus.productionId()).isEmpty());
    }

    @Test
    void doitNeRattacherAucuneProductionDuMemeMetsAUnAutreRepas() {
        // Arrange
        produire(banc.sources.designer(ReferencesProduction.ROLE_REPAS, "SOUPER", true));

        // Act
        banc.surplus().traiter(commande(JOUR, banc.poulet.valeur(), "4", Optional.empty()));

        // Assert
        assertThat(banc.registres.surplus(banc.locataire, banc.camp, JOUR, new Pagination(1, 20)).elements()).singleElement()
                .satisfies(surplus -> assertThat(surplus.productionId()).isEmpty());
    }

    @Test
    void doitAppliquerLaDureeDeConservationDuTenant() {
        // Arrange
        new RemplacerParametresProductionGestionnaire(banc.registres, banc.horloge).traiter(new RemplacerParametresProductionCommande(
                banc.locataire, VersionAgregat.INITIALE, new RemplacerParametresProductionCommande.Reglage(10, 5), CHEF));

        // Act
        banc.surplus().traiter(commande(JOUR, banc.poulet.valeur(), "3", Optional.empty()));

        // Assert
        assertThat(banc.publies).singleElement().isInstanceOfSatisfying(SurplusDisponible.class,
                surplus -> assertThat(surplus.utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(5)));
    }

    @Test
    void doitRapporterLesErreursDuSurplusEnUneFois() {
        // Arrange
        EnregistrerSurplusCommande commande = new EnregistrerSurplusCommande(banc.locataire, new EnregistrerSurplusCommande.Mets(
                Optional.empty(), Optional.of(JOUR.plusDays(1)), Optional.empty(), Optional.of(UUID.randomUUID()), BigDecimal.ZERO),
                new EnregistrerSurplusCommande.Conservation(Optional.of(banc.chambreFroide), Optional.empty()), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.surplus().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", S + "site-inconnu"), new ErreurChamp("jour", S + "jour-hors-bornes"),
                        new ErreurChamp("typeRepasId", S + "type-repas-inconnu"), new ErreurChamp("recetteId", S + "mets-inconnu"),
                        new ErreurChamp("portions", S + "portions-invalides"), new ErreurChamp("lieuId", S + "lieu-inconnu"));
    }

    @Test
    void doitRefuserUnLieuDUnAutreSiteEtUnMetsAbsent() {
        // Arrange
        UUID autreLieu = banc.sources.ranger(banc.sources.ouvrir(), "Garde-manger");
        EnregistrerSurplusCommande commande = new EnregistrerSurplusCommande(banc.locataire, new EnregistrerSurplusCommande.Mets(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(banc.diner), Optional.empty(), new BigDecimal("2")),
                new EnregistrerSurplusCommande.Conservation(Optional.of(autreLieu), Optional.empty()), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.surplus().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recetteId", S + "mets-inconnu"), new ErreurChamp("lieuId", S + "lieu-inconnu"));
    }

    @Test
    void doitRefuserUneDateLimiteAuDelaDeTrenteJours() {
        // Arrange
        EnregistrerSurplusCommande commande = commande(JOUR, banc.poulet.valeur(), "3", Optional.of(JOUR.plusDays(31)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.surplus().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("utiliserAuPlusTard", S + "limite-invalide"));
    }

    @Test
    void doitRemplacerLesParametresEtRendreLaNouvelleVersion() {
        // Arrange
        RemplacerParametresProductionGestionnaire remplacement = new RemplacerParametresProductionGestionnaire(banc.registres,
                banc.horloge);
        remplacement.traiter(new RemplacerParametresProductionCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresProductionCommande.Reglage(15, 3), CHEF));

        // Act
        VersionParametresVue version = remplacement.traiter(new RemplacerParametresProductionCommande(banc.locataire,
                new VersionAgregat(1), new RemplacerParametresProductionCommande.Reglage(20, 4), CHEF));

        // Assert
        assertThat(version).isEqualTo(new VersionParametresVue(2));
        assertThat(banc.registres.parametres(banc.locataire)).hasValueSatisfying(vue -> {
            assertThat(vue.seuilEcartPourcentage()).isEqualTo(20);
            assertThat(vue.dureeConservationSurplusJours()).isEqualTo(4);
        });
    }

    @Test
    void doitRapporterLesDeuxReglagesInvalides() {
        // Arrange
        RemplacerParametresProductionCommande commande = new RemplacerParametresProductionCommande(banc.locataire,
                VersionAgregat.INITIALE, new RemplacerParametresProductionCommande.Reglage(101, null), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new RemplacerParametresProductionGestionnaire(banc.registres, banc.horloge).traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("seuilEcartPourcentage", "dureeConservationSurplusJours");
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        RemplacerParametresProductionCommande commande = new RemplacerParametresProductionCommande(banc.locataire,
                new VersionAgregat(4), new RemplacerParametresProductionCommande.Reglage(15, 3), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> new RemplacerParametresProductionGestionnaire(banc.registres, banc.horloge).traiter(commande));
    }

    private void produire(UUID typeRepas) {
        banc.production().traiter(new EnregistrerProductionCommande(banc.locataire, new EnregistrerProductionCommande.Repas(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(typeRepas)),
                List.of(new EnregistrerProductionCommande.Ligne(Optional.of(banc.poulet.valeur()), new BigDecimal("60"),
                        new BigDecimal("62"), new BigDecimal("50"), null)), CHEF));
    }

    private EnregistrerSurplusCommande commande(LocalDate jour, UUID recette, String portions, Optional<LocalDate> limite) {
        return new EnregistrerSurplusCommande(banc.locataire, new EnregistrerSurplusCommande.Mets(Optional.of(banc.camp.valeur()),
                Optional.of(jour), Optional.of(banc.diner), Optional.of(recette), new BigDecimal(portions)),
                new EnregistrerSurplusCommande.Conservation(Optional.of(banc.chambreFroide), limite), CHEF);
    }
}
