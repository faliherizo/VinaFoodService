package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.PurgerJournalClesCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ReglageHorsLigneLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.ParametresSynchronisationRepositoryContrat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Paramètres versionnés de la synchronisation et purge du journal des clés sur PostgreSQL réel, sous la RLS du tenant (VF-40) : la
 * ligne écrite avant le suivi des versions se lit sans auteur ; la purge n'efface que les clés du tenant reçues avant sa fenêtre.
 */
class ParametresSynchronisationInfrastructureTest extends IntegrationPostgres implements ParametresSynchronisationRepositoryContrat {

    @Autowired
    private ParametresSynchronisationRepository parametres;

    @Autowired
    private ReglageHorsLigneLecture reglages;

    @Autowired
    private OperationsSynchroniseesRepository journal;

    @Autowired
    private PurgerJournalClesGestionnaire purge;

    @Override
    public ParametresSynchronisationRepository parametres() {
        return parametres;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Test
    void doitLireUneLigneAnterieureAuSuiviDesVersionsSansAuteur() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures, version, modifie_le) "
                + "VALUES (:t, 48, 1, now())").param("t", locataire).update();

        // Act
        Optional<ParametresSynchronisation> lus = parametres.charger(new LocataireId(locataire));

        // Assert
        assertThat(lus).hasValueSatisfying(lu -> {
            assertThat(lu.duree().heures()).isEqualTo(48);
            assertThat(lu.revision().auteur()).isEmpty();
        });
        assertThat(reglages.reglage(new LocataireId(locataire))).contains(new ParametresSynchronisationVue(48, 1));
        assertThat(reglages.reglage(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitPurgerLesClesDuTenantAuDelaDeSaFenetreSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId autre = new LocataireId(UUID.randomUUID());
        proprietaire().sql("INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures, version, modifie_le) "
                + "VALUES (:t, 1, 1, now())").param("t", locataire.valeur()).update();
        Instant maintenant = Instant.now();
        OperationId ancienne = new OperationId(UUID.randomUUID());
        OperationId recente = new OperationId(UUID.randomUUID());
        journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.recueLe(ancienne, maintenant.minus(Duration.ofHours(2))));
        journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.recueLe(recente, maintenant.minus(Duration.ofMinutes(30))));
        journal.reserver(autre, OperationsSynchroniseesRepositoryContrat.recueLe(ancienne, maintenant.minus(Duration.ofHours(2))));

        // Act
        int purgees = purge.traiter(new PurgerJournalClesCommande(locataire));

        // Assert
        assertThat(purgees).isEqualTo(1);
        assertThat(journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.recueLe(ancienne, maintenant))).isTrue();
        assertThat(journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.recueLe(recente, maintenant))).isFalse();
        assertThat(journal.reserver(autre, OperationsSynchroniseesRepositoryContrat.recueLe(ancienne, maintenant))).isFalse();
    }
}
