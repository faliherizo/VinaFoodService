package ca.vinaitsolution.vinafoodservice.portabilite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.ExporterTenantCommande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.ProduireArchiveCommande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ExporterTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ProduireArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.ListerExportsRequete;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.gestionnaire.ListerExportsGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportAutoriseVue;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.portabilite.doublure.RegistreExportsMemoire;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Autorisation et consignation de l'export (CA-3, CA-4), production déléguée au port d'archive. */
class CommandesPortabiliteTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-12T15:04:05Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final RegistreExportsMemoire registre = new RegistreExportsMemoire();
    private final UUID identifiant = UUID.randomUUID();
    private final ExporterTenantGestionnaire autorisation = new ExporterTenantGestionnaire(registre, () -> identifiant, new Horloge() {
        @Override
        public Instant maintenant() {
            return MAINTENANT;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.of(2026, 11, 12);
        }
    });

    @Test
    void doitConsignerLaDemandeEtNommerLArchive() {
        // Act
        ExportAutoriseVue autorise = autorisation.traiter(new ExporterTenantCommande(locataire, " Fin de contrat ", new Acteur("admin-1")));

        // Assert
        assertThat(autorise).isEqualTo(new ExportAutoriseVue(identifiant.toString(), "export-vinafood-20261112T150405Z.zip"));
        assertThat(lister()).containsExactly(new ExportVue(identifiant, "admin-1", "Fin de contrat", MAINTENANT));
    }

    @Test
    void doitRefuserSansMotifEtNeRienConsigner() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> autorisation.traiter(new ExporterTenantCommande(locataire, null,
                new Acteur("admin-1")))).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("motif", "portabilite.motif-invalide")));
    }

    @Test
    void doitNeRienConsignerQuandLeMotifEstRefuse() {
        // Arrange
        ExporterTenantCommande commande = new ExporterTenantCommande(locataire, "abc", new Acteur("admin-1"));

        // Act
        Throwable refus = org.assertj.core.api.Assertions.catchThrowable(() -> autorisation.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class);
        assertThat(lister()).isEmpty();
    }

    @Test
    void doitEcrireLArchiveDuTenantParLePort() {
        // Arrange
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        List<Object> recus = new java.util.ArrayList<>();
        ProduireArchiveGestionnaire production = new ProduireArchiveGestionnaire((tenant, flux) -> recus.addAll(List.of(tenant, flux)));

        // Act
        production.traiter(new ProduireArchiveCommande(locataire, sortie));

        // Assert
        assertThat(recus).containsExactly(locataire, sortie);
    }

    private List<ExportVue> lister() {
        return new ListerExportsGestionnaire(registre).traiter(new ListerExportsRequete(locataire, new Pagination(1, 20))).elements();
    }
}
