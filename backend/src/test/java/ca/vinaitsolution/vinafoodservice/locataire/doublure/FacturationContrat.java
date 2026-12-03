package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeTaxeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des taxes et des préfactures, exécuté contre la doublure et contre PostgreSQL (LSP, ADR 0021). */
public interface FacturationContrat {

    TaxeRepository taxes();

    TaxeLecture lectureTaxes();

    PrefactureRepository prefactures();

    PrefactureLecture lecturePrefactures();

    /** Code de taxe propre à l'appel (la table est partagée par les tests d'intégration). */
    default String codeTaxe() {
        return "T" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    default void doitRelireEtModifierUneTaxe() {
        // Arrange
        Taxe taxe = FacturationFabrique.taxe(codeTaxe(), "5", 1);
        taxes().ajouter(taxe);
        taxe.modifier(new DefinitionTaxe("TPS révisée", new Taux(new BigDecimal("5.5")), 2, false));

        // Act
        taxes().mettreAJour(taxe);

        // Assert
        assertThat(taxes().charger(taxe.id())).get().usingRecursiveComparison().isEqualTo(taxe);
        assertThat(lectureTaxes().toutes()).filteredOn(vue -> vue.id().equals(taxe.id().valeur())).containsExactly(new TaxeVue(
                taxe.id().valeur(), taxe.code().valeur(), "TPS révisée", new BigDecimal("5.500"), 2, false));
    }

    @Test
    default void doitRefuserUnCodeDeTaxeDejaUtilise() {
        // Arrange
        String code = codeTaxe();
        taxes().ajouter(FacturationFabrique.taxe(code, "5", 1));
        Taxe doublon = FacturationFabrique.taxe(code, "9.975", 2);

        // Act & Assert
        assertThatExceptionOfType(CodeTaxeDejaUtilise.class).isThrownBy(() -> taxes().ajouter(doublon));
    }

    @Test
    default void doitRelireUnePreFactureValideeEtLaRetrouverParTenantEtPeriode() {
        // Arrange
        UUID tenant = UUID.randomUUID();
        Prefacture prefacture = FacturationFabrique.brouillon(tenant, FacturationFabrique.NOVEMBRE);
        prefactures().enregistrer(prefacture);
        prefacture.valider("operatrice", Instant.parse("2026-12-01T15:00:00Z"));

        // Act
        prefactures().enregistrer(prefacture);

        // Assert
        assertThat(prefactures().charger(prefacture.id())).get().usingRecursiveComparison().isEqualTo(prefacture);
        assertThat(prefactures().chargerPour(new LocataireId(tenant), FacturationFabrique.NOVEMBRE)).get()
                .extracting(Prefacture::id).isEqualTo(prefacture.id());
        assertThat(prefactures().chargerPour(new LocataireId(tenant), Periode.saisie("2026-12"))).isEmpty();
    }

    @Test
    default void doitListerLesPrefacturesDeLaPeriodeAvecLeursMontants() {
        // Arrange
        Periode periode = Periode.saisie("2031-07");
        Prefacture prefacture = FacturationFabrique.brouillon(UUID.randomUUID(), periode);
        prefactures().enregistrer(prefacture);

        // Act
        List<PrefactureVue> vues = lecturePrefactures().parPeriode(periode);

        // Assert
        assertThat(vues).filteredOn(vue -> vue.id().equals(prefacture.id().valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.lignes()).containsExactly(new PrefactureVue.LigneVue("ABONNEMENT", "essentielle", 1,
                    new BigDecimal("1000.00"), new BigDecimal("1000.00")));
            assertThat(vue.taxes()).containsExactly(new PrefactureVue.TaxeLigneVue("TPS", "TPS", new BigDecimal("5.000"),
                    new BigDecimal("50.00")));
            assertThat(vue.totaux()).isEqualTo(new PrefactureVue.Totaux(new BigDecimal("1000.00"), new BigDecimal("1050.00")));
            assertThat(vue.validation()).isEqualTo(Optional.empty());
        });
    }
}
