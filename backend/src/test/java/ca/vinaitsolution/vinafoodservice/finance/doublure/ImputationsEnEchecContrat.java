package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de la file de reprise des imputations (VF-41, ADR 0169), exécuté contre la doublure et contre PostgreSQL (LSP) : un fait
 * consigné une fois, remis en attente s'il était clos ; réservation des essais dus bornée, repoussée du bail ; liste filtrée et paginée ;
 * isolation des tenants.
 */
public interface ImputationsEnEchecContrat {

    Instant LE = Instant.parse("2026-12-15T14:00:00.000Z");

    ImputationsEnEchecRepository file();

    ImputationsEnEchecLecture lecture();

    LocataireId tenant();

    private static FaitBudgetaire ecritures(UUID fait) {
        return new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, fait, new FaitBudgetaire.Reference("CR-2026-0042",
                LocalDate.of(2026, 12, 14), "CAD"), List.of(new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT,
                new BigDecimal("-12.50")), new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT, new BigDecimal("3.00"))));
    }

    private static ImputationEnEchec consignee(LocataireId locataire, FaitBudgetaire fait, Instant le) {
        return ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire, fait,
                new ImputationEnEchec.Echec("PessimisticLockException", le));
    }

    @Test
    default void doitConsignerPuisRelireUnFaitDEcrituresAvecSesLignesEtUnFaitDAchat() {
        // Arrange
        LocataireId locataire = tenant();
        FaitBudgetaire directes = ecritures(UUID.randomUUID());
        FaitBudgetaire achat = new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.FACTURE, UUID.randomUUID(),
                Optional.of(new FaitBudgetaire.Piece("F-2026-0042", LocalDate.of(2026, 12, 13))));
        FaitBudgetaire commande = new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.COMMANDE, UUID.randomUUID(), Optional.empty());
        ImputationEnEchec premiere = consignee(locataire, directes, LE);
        ImputationEnEchec seconde = consignee(locataire, achat, LE.plusSeconds(1));
        ImputationEnEchec troisieme = consignee(locataire, commande, LE.plusSeconds(2));

        // Act
        List.of(premiere, seconde, troisieme).forEach(file()::consigner);

        // Assert
        assertThat(file().charger(locataire, premiere.id())).hasValueSatisfying(relue -> {
            assertThat(relue.fait()).isEqualTo(directes);
            assertThat(relue.suivi()).isEqualTo(premiere.suivi());
            assertThat(relue.consigneeLe()).isEqualTo(LE);
        });
        assertThat(file().charger(locataire, seconde.id())).hasValueSatisfying(relue -> assertThat(relue.fait()).isEqualTo(achat));
        assertThat(file().charger(locataire, troisieme.id())).hasValueSatisfying(relue -> assertThat(relue.fait()).isEqualTo(commande));
        assertThat(file().charger(tenant(), premiere.id())).isEmpty();
        assertThat(file().charger(locataire, new ImputationEnEchecId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitGarderUnSeulFaitEnAttenteEtRemettreEnAttenteUnFaitClos() {
        // Arrange
        LocataireId locataire = tenant();
        FaitBudgetaire fait = ecritures(UUID.randomUUID());
        ImputationEnEchec origine = consignee(locataire, fait, LE);
        file().consigner(origine);
        file().consigner(consignee(locataire, fait, LE.plusSeconds(30)));
        assertThat(lecture().imputations(locataire, Optional.empty(), new Pagination(1, 20)).total()).isEqualTo(1);
        ImputationEnEchec reprise = file().charger(locataire, origine.id()).orElseThrow();
        reprise.reussir(LE.plusSeconds(60));
        file().enregistrer(reprise);

        // Act
        file().consigner(ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire, fait,
                new ImputationEnEchec.Echec("QueryTimeoutException", LE.plusSeconds(120))));

        // Assert
        Page<ImputationEnEchecVue> page = lecture().imputations(locataire, Optional.empty(), new Pagination(1, 20));
        assertThat(page.total()).isEqualTo(1);
        assertThat(file().charger(locataire, origine.id())).hasValueSatisfying(relue -> {
            assertThat(relue.suivi().etat()).isEqualTo(EtatReprise.EN_ATTENTE);
            assertThat(relue.suivi().dernierCode()).isEqualTo("QueryTimeoutException");
            assertThat(relue.suivi().repriseLe()).isEmpty();
            assertThat(relue.fait()).isEqualTo(fait);
        });
    }

    @Test
    default void doitReserverLesEssaisDusBornesEtRepoussesDuBail() {
        // Arrange
        LocataireId locataire = tenant();
        ImputationEnEchec premiere = consignee(locataire, ecritures(UUID.randomUUID()), LE);
        ImputationEnEchec seconde = consignee(locataire, ecritures(UUID.randomUUID()), LE.plusSeconds(10));
        ImputationEnEchec future = consignee(locataire, ecritures(UUID.randomUUID()), LE.plusSeconds(3600));
        ImputationEnEchec abandonnee = consignee(locataire, ecritures(UUID.randomUUID()), LE);
        List.of(premiere, seconde, future, abandonnee).forEach(file()::consigner);
        IntStream.rangeClosed(2, 6).forEach(essai -> abandonnee.echouer(new ImputationEnEchec.Echec("Panne", LE)));
        file().enregistrer(abandonnee);
        Instant maintenant = LE.plus(Duration.ofMinutes(5));
        List<ImputationEnEchec> dues = file().reserverDues(locataire, maintenant, Duration.ofMinutes(5), 1);

        // Act
        List<ImputationEnEchec> suivantes = file().reserverDues(locataire, maintenant, Duration.ofMinutes(5), 10);

        // Assert
        assertThat(dues).extracting(ImputationEnEchec::id).containsExactly(premiere.id());
        assertThat(dues.getFirst().suivi().prochainEssai()).contains(maintenant.plus(Duration.ofMinutes(5)));
        assertThat(dues.getFirst().fait()).isEqualTo(premiere.fait());
        assertThat(suivantes).extracting(ImputationEnEchec::id).containsExactly(seconde.id());
        assertThat(file().reserverDues(tenant(), maintenant.plus(Duration.ofDays(1)), Duration.ofMinutes(5), 10)).isEmpty();
        assertThat(file().reserverDues(locataire, maintenant, Duration.ofMinutes(5), 10)).isEmpty();
    }

    @Test
    default void doitListerLaFileDesPlusRecentesAuxPlusAnciennesFiltreeParEtat() {
        // Arrange
        LocataireId locataire = tenant();
        ImputationEnEchec ancienne = consignee(locataire, ecritures(UUID.randomUUID()), LE);
        ImputationEnEchec recente = consignee(locataire, new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.RECEPTION,
                UUID.randomUUID(), Optional.empty()), LE.plusSeconds(60));
        file().consigner(ancienne);
        file().consigner(recente);
        ancienne.reussir(LE.plusSeconds(120));
        file().enregistrer(ancienne);

        // Act
        Page<ImputationEnEchecVue> toutes = lecture().imputations(locataire, Optional.empty(), new Pagination(1, 1));

        // Assert
        Page<ImputationEnEchecVue> reprises = lecture().imputations(locataire, Optional.of(EtatReprise.REPRISE), new Pagination(1, 20));
        assertThat(toutes.total()).isEqualTo(2);
        assertThat(toutes.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(recente.id().valeur());
            assertThat(vue.fait()).isEqualTo(new ImputationEnEchecVue.Fait("ACHAT", "RECEPTION", recente.fait().fait(), Optional.empty()));
            assertThat(vue.suivi().etat()).isEqualTo("EN_ATTENTE");
            assertThat(vue.suivi().essais()).isEqualTo(1);
            assertThat(vue.suivi().prochainEssai()).contains(LE.plusSeconds(120));
            assertThat(vue.suivi().consigneeLe()).isEqualTo(LE.plusSeconds(60));
        });
        assertThat(reprises.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.fait().reference()).contains("CR-2026-0042");
            assertThat(vue.fait().genre()).isEqualTo("ECRITURES");
            assertThat(vue.suivi().repriseLe()).contains(LE.plusSeconds(120));
            assertThat(vue.suivi().prochainEssai()).isEmpty();
        });
        assertThat(lecture().imputations(tenant(), Optional.empty(), new Pagination(1, 20)).total()).isZero();
    }
}
