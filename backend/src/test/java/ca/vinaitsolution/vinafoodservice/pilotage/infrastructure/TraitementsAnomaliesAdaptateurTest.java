package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.TraitementsAnomaliesContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.TraitementAnomalieJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TraitementsAnomaliesAdaptateurTest extends IntegrationPostgres implements TraitementsAnomaliesContrat {

    @Autowired
    private TraitementsAnomaliesRepository ecriture;
    @Autowired
    private TraitementsAnomaliesLecture lecture;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public TraitementsAnomaliesRepository ecriture() {
        return ecriture;
    }

    @Override
    public TraitementsAnomaliesLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Test
    void doitIdentifierUnTraitementParSonTenantEtSonIdentifiantEtToujoursLInserer() {
        // Arrange
        UUID id = UUID.randomUUID();
        TraitementAnomalieJpa traitement = new TraitementAnomalieJpa(new TraitementAnomalieJpa.Cle(locataire.valeur(), id),
                new TraitementAnomalieJpa.Decision("cle", UUID.randomUUID(), "EXCLUE", "motif"), new TraitementAnomalieJpa.Trace("chef",
                Instant.EPOCH));

        // Act
        TraitementAnomalieJpa.Cle cle = traitement.getId();

        // Assert
        assertThat(cle).isEqualTo(new TraitementAnomalieJpa.Cle(locataire.valeur(), id));
        assertThat(traitement.isNew()).isTrue();
    }
}
