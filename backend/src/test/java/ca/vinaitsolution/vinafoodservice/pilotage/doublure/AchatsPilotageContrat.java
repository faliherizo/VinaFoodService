package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port {@link AchatsPilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP, VF-51). */
public interface AchatsPilotageContrat {

    Periode NOVEMBRE = new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

    /** Article reçu et gardé d'une réception attestée : site, fournisseur, denrée, jour de livraison, quantité gardée, prix. */
    record Recu(UUID site, UUID fournisseur, UUID denree, LocalDate livreeLe, BigDecimal gardee, BigDecimal prix) {
    }

    AchatsPilotage achats();

    LocataireId tenant();

    void recevoir(LocataireId locataire, Recu recu);

    /** La denrée est classée dans cette famille d'aliments au catalogue. */
    void classer(LocataireId locataire, UUID denree, UUID famille);

    @Test
    default void doitAgregerLesMontantsRecusParSiteFournisseurEtDenreeDansLaPeriode() {
        // Arrange
        LocataireId locataire = tenant();
        UUID site = UUID.randomUUID();
        UUID autreSite = UUID.randomUUID();
        UUID fournisseur = UUID.randomUUID();
        UUID farine = UUID.randomUUID();
        UUID famille = UUID.randomUUID();
        classer(locataire, farine, famille);
        recevoir(locataire, new Recu(site, fournisseur, farine, LocalDate.of(2026, 11, 3), new BigDecimal("2"), new BigDecimal("10.50")));
        recevoir(locataire, new Recu(site, fournisseur, farine, LocalDate.of(2026, 11, 30), new BigDecimal("1"), new BigDecimal("4")));
        recevoir(locataire, new Recu(site, fournisseur, farine, LocalDate.of(2026, 12, 1), new BigDecimal("9"), new BigDecimal("9")));
        recevoir(locataire, new Recu(autreSite, fournisseur, farine, LocalDate.of(2026, 11, 3), new BigDecimal("5"), new BigDecimal("5")));
        recevoir(tenant(), new Recu(site, fournisseur, farine, LocalDate.of(2026, 11, 3), new BigDecimal("7"), new BigDecimal("7")));

        // Act
        List<AchatPilotageVue> achats = achats().achats(locataire, new CriteresFenetre(Set.of(site), NOVEMBRE));

        // Assert
        assertThat(achats).singleElement().satisfies(achat -> {
            assertThat(achat.siteId()).isEqualTo(site);
            assertThat(achat.provenance().fournisseurId()).isEqualTo(fournisseur);
            assertThat(achat.provenance().familleId()).contains(famille);
            assertThat(achat.denree().id()).isEqualTo(farine);
            assertThat(achat.denree().nom()).isNotBlank();
            assertThat(achat.montant()).isEqualByComparingTo("25");
        });
    }

    @Test
    default void doitRendreUneDenreeSansFamilleConnue() {
        // Arrange
        LocataireId locataire = tenant();
        UUID site = UUID.randomUUID();
        recevoir(locataire, new Recu(site, UUID.randomUUID(), UUID.randomUUID(), LocalDate.of(2026, 11, 3), BigDecimal.ONE,
                new BigDecimal("3")));

        // Act
        List<AchatPilotageVue> achats = achats().achats(locataire, new CriteresFenetre(Set.of(site), NOVEMBRE));

        // Assert
        assertThat(achats).singleElement().satisfies(achat -> assertThat(achat.provenance().familleId()).isEqualTo(Optional.empty()));
    }

    @Test
    default void doitNeRienRendreSansSite() {
        // Arrange
        LocataireId locataire = tenant();
        recevoir(locataire, new Recu(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), LocalDate.of(2026, 11, 3),
                BigDecimal.ONE, new BigDecimal("3")));

        // Act
        List<AchatPilotageVue> aucun = achats().achats(locataire, new CriteresFenetre(Set.of(), NOVEMBRE));

        // Assert
        assertThat(aucun).isEmpty();
    }
}
