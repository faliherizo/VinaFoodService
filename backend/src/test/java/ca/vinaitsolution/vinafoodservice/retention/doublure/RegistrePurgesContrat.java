package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.retention.doublure.RetentionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du registre des purges (CA-T), exécuté contre la doublure et contre Spring Data JPA. */
public interface RegistrePurgesContrat {

    RegistrePurgesRepository registre();

    PurgeLecture lecture();

    @Test
    default void doitListerLesPurgesDuTenantDeLaPlusRecenteALaPlusAncienne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        registre().consigner(RetentionFabrique.purge(locataire, CategorieRetention.NOTIFICATIONS, MAINTENANT.minusSeconds(3600)));
        registre().consigner(RetentionFabrique.purge(locataire, CategorieRetention.TRACES_MESSAGES, MAINTENANT));
        registre().consigner(RetentionFabrique.purge(new LocataireId(UUID.randomUUID()), CategorieRetention.TRACES_MESSAGES, MAINTENANT));

        // Act
        Page<PurgeVue> page = lecture().lister(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.cible()).isEqualTo(new PurgeVue.Cible("TRACES_MESSAGES", "ADMINISTRATIVE", "DESTRUCTION"));
            assertThat(vue.acteur()).isEqualTo("tache-planifiee");
            assertThat(vue.detruites()).isEqualTo(12);
            assertThat(vue.executeeLe()).isEqualTo(MAINTENANT);
            assertThat(vue.avant()).isEqualTo(MAINTENANT.minusSeconds(86_400L * 30));
        });
    }
}
