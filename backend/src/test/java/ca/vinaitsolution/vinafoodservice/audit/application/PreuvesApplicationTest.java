package ca.vinaitsolution.vinafoodservice.audit.application;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.AttesterIsolementRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerConsultationsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.AttesterIsolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerConsultationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.AttestationIsolementVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TableIsolementVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Journal des consultations (période, CA-4) et verdict de l'attestation d'isolement (CA-2), sur doublures. */
class PreuvesApplicationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-12T21:00:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final TableIsolementVue ISOLEE = new TableIsolementVue("patient.patient", true, true, true, false);
    private final Horloge horloge = new Horloge() {
        @Override
        public Instant maintenant() {
            return MAINTENANT;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.of(2026, 11, 12);
        }
    };

    /** Inspection simulée : tables et contournement fixés par le test. */
    private record InspectionFixe(List<TableIsolementVue> tables, boolean roleContourneLaRls) implements InspectionIsolement {
    }

    @Test
    void doitRefuserUnePeriodeDePlusDe366Jours() {
        // Arrange
        ListerConsultationsGestionnaire liste = new ListerConsultationsGestionnaire((locataire, criteres, pagination) -> new Page<>(List.of(), 1, 20, 0));
        CriteresConsultations criteres = new CriteresConsultations(Optional.empty(), Optional.of(LocalDate.of(2025, 1, 1)),
                Optional.of(LocalDate.of(2026, 1, 2)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> liste.traiter(new ListerConsultationsRequete(LOCATAIRE, criteres,
                new Pagination(1, 20))));
    }

    @Test
    void doitRendreLesConsultationsDuPort() {
        // Arrange
        ConsultationVue vue = new ConsultationVue(UUID.randomUUID(), "admin-1", "DEMASQUAGE_IDENTIFIANT", UUID.randomUUID(), UUID.randomUUID(),
                Optional.of("Vérification"), MAINTENANT);
        ListerConsultationsGestionnaire liste = new ListerConsultationsGestionnaire((locataire, criteres, pagination) -> new Page<>(List.of(vue),
                1, 20, 1));

        // Act
        Page<ConsultationVue> page = liste.traiter(new ListerConsultationsRequete(LOCATAIRE, new CriteresConsultations(Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).containsExactly(vue);
    }

    @Test
    void doitAttesterUnIsolementConforme() {
        // Act
        Optional<AttestationIsolementVue> attestation = attester(new InspectionFixe(List.of(ISOLEE), false));

        // Assert
        assertThat(attestation).contains(new AttestationIsolementVue(true, true, List.of(ISOLEE), MAINTENANT));
    }

    @Test
    void doitDeclarerNonConformeUneTableSansRlsForcee() {
        // Arrange
        TableIsolementVue nonForcee = new TableIsolementVue("alerte.alerte", true, false, true, false);

        // Act
        Optional<AttestationIsolementVue> attestation = attester(new InspectionFixe(List.of(ISOLEE, nonForcee), false));

        // Assert
        assertThat(attestation).get().extracting(AttestationIsolementVue::estConforme).isEqualTo(false);
        assertThat(nonForcee.estIsolee()).isFalse();
        assertThat(new TableIsolementVue("t", false, true, true, false).estIsolee()).isFalse();
        assertThat(new TableIsolementVue("t", true, true, false, false).estIsolee()).isFalse();
    }

    @Test
    void doitDeclarerNonConformeUnRoleQuiContourneLaRls() {
        // Act
        Optional<AttestationIsolementVue> attestation = attester(new InspectionFixe(List.of(ISOLEE), true));

        // Assert
        assertThat(attestation).get().satisfies(vue -> {
            assertThat(vue.estConforme()).isFalse();
            assertThat(vue.roleSansContournement()).isFalse();
        });
    }

    @Test
    void doitDeclarerNonConformeUnCatalogueVide() {
        // Act
        Optional<AttestationIsolementVue> attestation = attester(new InspectionFixe(List.of(), false));

        // Assert
        assertThat(attestation).get().extracting(AttestationIsolementVue::estConforme).isEqualTo(false);
    }

    private Optional<AttestationIsolementVue> attester(InspectionIsolement inspection) {
        return new AttesterIsolementGestionnaire(inspection, horloge).traiter(new AttesterIsolementRequete(LOCATAIRE));
    }
}
