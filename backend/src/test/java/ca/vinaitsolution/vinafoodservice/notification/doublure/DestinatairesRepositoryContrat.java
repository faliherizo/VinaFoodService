package ca.vinaitsolution.vinafoodservice.notification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du dépôt des destinataires, exécuté contre la doublure et contre Spring Data JPA (LSP, ADR 0009). */
public interface DestinatairesRepositoryContrat {

    DestinatairesRepository destinataires();

    @Test
    default void doitRemplacerLaDesignationDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        destinataires().enregistrer(new Destinataires(locataire, Map.of(TypeNotification.ALERTE_PORTEUR,
                Set.of(new AdresseCourriel("ancienne@exemple.ca")))));

        // Act
        destinataires().enregistrer(new Destinataires(locataire, Map.of(TypeNotification.MESSAGE_EN_EXCEPTION,
                Set.of(new AdresseCourriel("integration@exemple.ca"), new AdresseCourriel("pilote@exemple.ca")))));

        // Assert
        assertThat(destinataires().charger(locataire).pour(TypeNotification.ALERTE_PORTEUR)).isEmpty();
        assertThat(destinataires().charger(locataire).pour(TypeNotification.MESSAGE_EN_EXCEPTION)).extracting(AdresseCourriel::valeur)
                .containsExactlyInAnyOrder("integration@exemple.ca", "pilote@exemple.ca");
        assertThat(destinataires().charger(new LocataireId(UUID.randomUUID())).parType()).isEmpty();
    }
}
