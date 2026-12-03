package ca.vinaitsolution.vinafoodservice.portabilite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.entite.DemandeExport;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.ExportId;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.MotifExport;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du registre des exports (CA-4, CA-T), exécuté contre la doublure et contre Spring Data JPA. */
public interface RegistreExportsContrat {

    Instant MAINTENANT = Instant.parse("2026-11-12T15:00:00Z");

    RegistreExportsRepository registre();

    ExportLecture lecture();

    @Test
    default void doitListerLesExportsDuTenantDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        registre().consigner(demande(locataire, "Réversibilité annuelle", MAINTENANT.minusSeconds(60)));
        registre().consigner(demande(locataire, "Fin de contrat", MAINTENANT));
        registre().consigner(demande(new LocataireId(UUID.randomUUID()), "Autre tenant", MAINTENANT));

        // Act
        Page<ExportVue> page = lecture().lister(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.motif()).isEqualTo("Fin de contrat");
            assertThat(vue.acteur()).isEqualTo("admin-1");
            assertThat(vue.demandeeLe()).isEqualTo(MAINTENANT);
        });
    }

    private static DemandeExport demande(LocataireId locataire, String motif, Instant le) {
        return new DemandeExport(new ExportId(UUID.randomUUID()), locataire, new Acteur("admin-1"), new MotifExport(motif), le);
    }
}
