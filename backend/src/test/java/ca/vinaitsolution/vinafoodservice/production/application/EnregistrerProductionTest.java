package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.ProductionEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Saisie de la production d'un repas (VF-13, CA-1 à CA-3 ; EF-27, EF-63). */
class EnregistrerProductionTest {

    private static final String P = "production.production.";

    private final BancProduction banc = new BancProduction();

    @Test
    void doitEnregistrerLaProductionDUnRepasEtPublierLeProduit() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/62/50", null),
                ligne(banc.pouding.valeur(), "40/-/-", null)));

        // Act
        banc.production().traiter(commande);

        // Assert
        assertThat(banc.registres.duJour(banc.locataire, banc.camp, JOUR)).extracting(production -> production.mets().nom())
                .containsExactlyInAnyOrder("Poulet à la crème", "Pouding aux biscuits");
        assertThat(banc.publies).singleElement().isInstanceOfSatisfying(ProductionEnregistree.class, evenement -> {
            assertThat(evenement.recetteId()).isEqualTo(banc.poulet.valeur());
            assertThat(evenement.portions()).isEqualByComparingTo("62");
            assertThat(evenement.portionsPrecedentes()).isEmpty();
            assertThat(evenement.repas()).isEqualTo(new ProductionEnregistree.Repas(banc.camp.valeur(), JOUR, banc.diner));
        });
    }

    @Test
    void doitCorrigerLaSaisiePrecedenteEtPublierLaDifference() {
        // Arrange
        banc.production().traiter(commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/62/-", null))));
        banc.publies.clear();

        // Act
        banc.production().traiter(commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/64/60", null))));

        // Assert
        assertThat(banc.registres.duJour(banc.locataire, banc.camp, JOUR)).singleElement()
                .extracting(production -> production.quantites().servie().orElseThrow().valeur()).isEqualTo(new BigDecimal("60"));
        assertThat(banc.publies).singleElement().isInstanceOfSatisfying(ProductionEnregistree.class,
                evenement -> assertThat(evenement.portionsPrecedentes()).contains(new BigDecimal("62")));
    }

    @Test
    void doitNeRienPublierSiLeProduitNeChangePas() {
        // Arrange
        banc.production().traiter(commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/62/-", null))));
        banc.publies.clear();

        // Act
        banc.production().traiter(commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/62/55", null))));

        // Assert
        assertThat(banc.publies).isEmpty();
    }

    @Test
    void doitRapporterLesErreursDuRepasEnUneFois() {
        // Arrange
        EnregistrerProductionCommande commande = new EnregistrerProductionCommande(banc.locataire,
                new EnregistrerProductionCommande.Repas(Optional.of(UUID.randomUUID()), Optional.empty(), Optional.of(UUID.randomUUID())),
                List.of(), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", P + "site-inconnu"), new ErreurChamp("jour", P + "jour-requis"),
                        new ErreurChamp("typeRepasId", P + "type-repas-inconnu"), new ErreurChamp("lignes", P + "lignes-invalides"));
    }

    @Test
    void doitRefuserUnSiteFermeOuHorsDeLaPortee() {
        // Arrange
        banc.restrictions.put(PermissionProduction.ENREGISTRER.code(), Set.of());
        EnregistrerProductionCommande commande = commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/-/-", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", P + "site-inconnu"));
    }

    @Test
    void doitRefuserUnJourTropAncienEtTropDeLignes() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR.minusDays(91),
                Collections.nCopies(31, ligne(banc.poulet.valeur(), "60/-/-", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", P + "jour-hors-bornes"), new ErreurChamp("lignes", P + "lignes-invalides"));
    }

    @Test
    void doitNommerChaqueLigneInvalide() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR, List.of(
                ligne(banc.poulet.valeur(), "-1/1.0001/100001", null),
                ligne(banc.poulet.valeur(), "10/-/-", null),
                new EnregistrerProductionCommande.Ligne(Optional.empty(), BigDecimal.ONE, null, null, null),
                ligne(UUID.randomUUID(), "10/-/-", null),
                ligne(banc.pouding.valeur(), "10/8/9", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("lignes[0].planifiee", P + "planifiee-invalide"),
                        new ErreurChamp("lignes[0].produite", P + "produite-invalide"),
                        new ErreurChamp("lignes[0].servie", P + "servie-invalide"),
                        new ErreurChamp("lignes[1].recetteId", P + "mets-en-double"),
                        new ErreurChamp("lignes[2].recetteId", P + "mets-inconnu"),
                        new ErreurChamp("lignes[3].recetteId", P + "mets-inconnu"),
                        new ErreurChamp("lignes[4].servie", P + "servie-superieure"));
    }

    @Test
    void doitExigerUnMotifAuDelaDuSeuilEtRefuserUnMotifInvalide() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/80/-", "  "),
                ligne(banc.pouding.valeur(), "40/40/-", "x")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("lignes[0].motifEcart", P + "motif-requis"),
                        new ErreurChamp("lignes[1].motifEcart", P + "motif-invalide"));
    }

    @Test
    void doitRetenirLeMotifDUnEcartAuDelaDuSeuil() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/80/-",
                " Arrivée d'une équipe ")));

        // Act
        banc.production().traiter(commande);

        // Assert
        assertThat(banc.registres.duJour(banc.locataire, banc.camp, JOUR)).singleElement()
                .extracting(production -> production.motifEcart().orElseThrow().valeur()).isEqualTo("Arrivée d'une équipe");
    }

    @Test
    void doitAppliquerLeSeuilDuTenant() {
        // Arrange
        ParametresProduction parametres = ParametresProduction.parDefaut(banc.locataire);
        parametres.remplacer(new ParametresProduction.Reglage(new SeuilEcart(50), new DureeConservation(2)),
                new Modification(VersionAgregat.INITIALE, CHEF, ProductionFabrique.INSTANT));
        banc.registres.enregistrer(parametres, VersionAgregat.INITIALE);
        EnregistrerProductionCommande commande = commande(JOUR, List.of(ligne(banc.poulet.valeur(), "60/80/-", null)));

        // Act
        banc.production().traiter(commande);

        // Assert
        assertThat(banc.registres.duJour(banc.locataire, banc.camp, JOUR)).singleElement().extracting(Production::motifEcart)
                .isEqualTo(Optional.empty());
    }

    @Test
    void doitRefuserLeProduitEtLeServiDUnJourAVenir() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR.plusDays(1), List.of(ligne(banc.poulet.valeur(), "60/60/-", null),
                ligne(banc.pouding.valeur(), "40/-/-", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("lignes[0].produite", P + "realisation-future"));
    }

    @Test
    void doitPlanifierUnJourAVenirSansRienPublier() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR.plusDays(7), List.of(ligne(banc.poulet.valeur(), "60/-/-", null)));

        // Act
        banc.production().traiter(commande);

        // Assert
        assertThat(banc.registres.duJour(banc.locataire, banc.camp, JOUR.plusDays(7))).hasSize(1);
        assertThat(banc.publies).isEmpty();
    }

    @Test
    void doitRefuserUnServiAvenirSansProduit() {
        // Arrange
        EnregistrerProductionCommande commande = commande(JOUR.plusDays(1), List.of(ligne(banc.poulet.valeur(), "60/-/10", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.production().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("lignes[0].produite", P + "realisation-future"));
    }

    private EnregistrerProductionCommande commande(LocalDate jour, List<EnregistrerProductionCommande.Ligne> lignes) {
        return new EnregistrerProductionCommande(banc.locataire, new EnregistrerProductionCommande.Repas(Optional.of(banc.camp.valeur()),
                Optional.of(jour), Optional.of(banc.diner)), lignes, CHEF);
    }

    /** Quantités « planifiée/produite/servie », « - » pour une quantité non saisie. */
    private static EnregistrerProductionCommande.Ligne ligne(UUID recette, String quantites, String motif) {
        String[] valeurs = quantites.split("/");
        return new EnregistrerProductionCommande.Ligne(Optional.of(recette), new BigDecimal(valeurs[0]), quantite(valeurs[1]),
                quantite(valeurs[2]), motif);
    }

    private static BigDecimal quantite(String valeur) {
        return "-".equals(valeur) ? null : new BigDecimal(valeur);
    }
}
