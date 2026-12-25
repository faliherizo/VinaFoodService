package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.PerteEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.ProductionEnregistree;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Abonnés de l'inventaire aux événements des autres modules, sur PostgreSQL réel (VF-10, ADR 0130 et 0131) : réception attestée →
 * {@code ENTREE} ; production → {@code SORTIE_PRODUCTION} des ingrédients à l'échelle des portions ; perte de denrée → {@code PERTE} ;
 * correction de perte → mouvement correctif. Chaque événement rejoué n'écrit rien.
 */
class ConsignationEvenementsTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 7);
    private static final Instant ATTESTEE = Instant.parse("2026-12-07T09:00:00Z");

    @Autowired
    private ApplicationEventPublisher publication;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitMettreEnInventaireLesEntreesDUneReceptionAttesteeUneSeuleFois() {
        // Arrange
        UUID reception = UUID.randomUUID();
        ReceptionAttestee attestee = new ReceptionAttestee(locataire, new ReceptionAttestee.Origine(reception, UUID.randomUUID(), jeu.site),
                new ReceptionAttestee.Attestation(new Acteur("chef-essai"), ATTESTEE),
                List.of(new ReceptionAttestee.Entree(jeu.poulet, new BigDecimal("18"), jeu.kg, new BigDecimal("4.972222"),
                        Optional.of(JOUR.plusDays(5)), Optional.empty(), Optional.empty())));
        publication.publishEvent(attestee);

        // Act
        publication.publishEvent(attestee);

        // Assert
        assertThat(mouvements()).singleElement().satisfies(mouvement -> {
            assertThat(mouvement).containsEntry("nature", "ENTREE").containsEntry("origine_type", "RECEPTION")
                    .containsEntry("origine_id", reception).containsEntry("auteur", "chef-essai");
            assertThat((BigDecimal) mouvement.get("quantite")).isEqualByComparingTo("18");
            assertThat((BigDecimal) mouvement.get("cout_unitaire")).isEqualByComparingTo("4.972222");
        });
    }

    @Test
    void doitCreerALEntreeLeLotDeChaqueLigneRecueAvecUnePeremptionOuUnNumeroDeLot() {
        // Arrange
        ReceptionAttestee attestee = new ReceptionAttestee(locataire, new ReceptionAttestee.Origine(UUID.randomUUID(), UUID.randomUUID(), jeu.site),
                new ReceptionAttestee.Attestation(new Acteur("chef-essai"), ATTESTEE),
                List.of(new ReceptionAttestee.Entree(jeu.poulet, new BigDecimal("18"), jeu.kg, new BigDecimal("4.972222"),
                        Optional.of(JOUR.plusDays(5)), Optional.empty(), Optional.empty()),
                        new ReceptionAttestee.Entree(jeu.lait, new BigDecimal("4"), jeu.litre, new BigDecimal("1.5"), Optional.empty(),
                                Optional.of("LOT-LAIT-12"), Optional.empty())));

        // Act
        publication.publishEvent(attestee);

        // Assert
        assertThat(lots()).hasSize(2).anySatisfy(lot -> assertThat(lot).containsEntry("denree_id", jeu.poulet)
                .containsEntry("site_id", jeu.site).containsEntry("peremption", JOUR.plusDays(5).toString()).containsEntry("numero", null))
                .anySatisfy(lot -> assertThat(lot).containsEntry("denree_id", jeu.lait).containsEntry("numero", "LOT-LAIT-12")
                        .containsEntry("peremption", null));
        assertThat(mouvements()).hasSize(2);
    }

    @Test
    void doitSortirLesIngredientsALEchelleDesPortionsProduites() {
        // Arrange
        UUID production = UUID.randomUUID();
        ProductionEnregistree produite = production(production, "20", Optional.empty());
        publication.publishEvent(produite);

        // Act
        publication.publishEvent(produite);

        // Assert
        assertThat(mouvements()).hasSize(2).allSatisfy(mouvement -> assertThat(mouvement).containsEntry("nature", "SORTIE_PRODUCTION")
                .containsEntry("origine_type", "PRODUCTION").containsEntry("auteur", "registre-production"));
        assertThat(quantite(jeu.poulet)).isEqualByComparingTo("-3");
        assertThat(quantite(jeu.lait)).isEqualByComparingTo("-0.6");
    }

    @Test
    void doitRentrerLaDifferenceDUneProductionCorrigeeALaBaisse() {
        // Arrange
        UUID production = UUID.randomUUID();
        publication.publishEvent(production(production, "20", Optional.empty()));

        // Act
        publication.publishEvent(production(production, "10", Optional.of(new BigDecimal("20"))));

        // Assert
        assertThat(quantite(jeu.poulet)).isEqualByComparingTo("-1.5");
        assertThat(mouvements()).filteredOn(mouvement -> "AJUSTEMENT".equals(mouvement.get("nature"))).hasSize(2);
    }

    @Test
    void doitNeRienSortirSansDifferenceNiPourUneRecetteInconnue() {
        // Arrange
        UUID production = UUID.randomUUID();
        publication.publishEvent(production(production, "10", Optional.of(BigDecimal.TEN)));

        // Act
        publication.publishEvent(new ProductionEnregistree(locataire, production, new ProductionEnregistree.Repas(jeu.site, JOUR,
                UUID.randomUUID()), UUID.randomUUID(), BigDecimal.TEN, Optional.empty()));

        // Assert
        assertThat(mouvements()).isEmpty();
    }

    @Test
    void doitConsignerLaPerteDUneDenreeUneSeuleFois() {
        // Arrange
        UUID perte = UUID.randomUUID();
        PerteEnregistree perdue = perte(perte, "DENREE", "2", Optional.empty());
        publication.publishEvent(perdue);

        // Act
        publication.publishEvent(perdue);

        // Assert
        assertThat(mouvements()).singleElement().satisfies(mouvement -> {
            assertThat(mouvement).containsEntry("nature", "PERTE").containsEntry("origine_type", "PERTE").containsEntry("origine_id", perte);
            assertThat((BigDecimal) mouvement.get("quantite")).isEqualByComparingTo("-2");
        });
    }

    @Test
    void doitCorrigerUnePerteParSaSeuleDifference() {
        // Arrange
        UUID perte = UUID.randomUUID();
        UUID correction = UUID.randomUUID();
        UUID seconde = UUID.randomUUID();
        publication.publishEvent(perte(perte, "DENREE", "2", Optional.empty()));
        publication.publishEvent(perte(correction, "DENREE", "0.5", Optional.of(perte)));

        // Act
        publication.publishEvent(perte(seconde, "DENREE", "3", Optional.of(correction)));

        // Assert
        assertThat(quantite(jeu.poulet)).isEqualByComparingTo("-3");
        assertThat(mouvements()).extracting(mouvement -> mouvement.get("nature")).containsExactlyInAnyOrder("PERTE", "PERTE", "AJUSTEMENT",
                "PERTE", "AJUSTEMENT");
    }

    @Test
    void doitIgnorerLaPerteDUnMets() {
        // Act
        publication.publishEvent(perte(UUID.randomUUID(), "METS", "4", Optional.empty()));

        // Assert
        assertThat(mouvements()).isEmpty();
    }

    @Test
    void doitLaisserDeCoteUnIngredientQueLInventaireRefuse() {
        // Arrange
        ProductionEnregistree pouding = new ProductionEnregistree(locataire, UUID.randomUUID(), new ProductionEnregistree.Repas(jeu.site, JOUR,
                UUID.randomUUID()), jeu.pouding, BigDecimal.TEN, Optional.empty());

        // Act
        publication.publishEvent(pouding);

        // Assert
        assertThat(mouvements()).isEmpty();
    }

    @Test
    void doitNeRienEcrireDUneDifferenceOuDUnePerteArrondieAZero() {
        // Arrange
        UUID production = UUID.randomUUID();
        publication.publishEvent(production(production, "10.001", Optional.of(BigDecimal.TEN)));

        // Act
        publication.publishEvent(perte(UUID.randomUUID(), "DENREE", "0", Optional.empty()));

        // Assert
        assertThat(mouvements()).isEmpty();
    }

    private ProductionEnregistree production(UUID production, String portions, Optional<BigDecimal> precedentes) {
        return new ProductionEnregistree(locataire, production, new ProductionEnregistree.Repas(jeu.site, JOUR, UUID.randomUUID()), jeu.saute,
                new BigDecimal(portions), precedentes);
    }

    private PerteEnregistree perte(UUID perte, String nature, String quantite, Optional<UUID> corrige) {
        return new PerteEnregistree(locataire, perte, new PerteEnregistree.Lieu(jeu.site, JOUR), new PerteEnregistree.Objet(nature, jeu.poulet,
                new BigDecimal(quantite), Optional.of(jeu.kg)), new PerteEnregistree.Classement(UUID.randomUUID(), UUID.randomUUID(),
                Optional.empty()), corrige);
    }

    private List<Map<String, Object>> mouvements() {
        return proprietaire().sql("SELECT denree_id, nature, quantite, cout_unitaire, origine_type, origine_id, auteur FROM inventaire.mouvement "
                + "WHERE locataire_id = :t").param("t", jeu.locataire).query().listOfRows();
    }

    private List<Map<String, Object>> lots() {
        return proprietaire().sql("SELECT denree_id, site_id, numero, peremption::text AS peremption FROM inventaire.lot WHERE locataire_id = :t")
                .param("t", jeu.locataire).query().listOfRows();
    }

    private BigDecimal quantite(UUID denree) {
        return proprietaire().sql("SELECT coalesce(sum(quantite), 0) FROM inventaire.mouvement WHERE locataire_id = :t AND denree_id = :d")
                .param("t", jeu.locataire).param("d", denree).query(BigDecimal.class).single();
    }
}
