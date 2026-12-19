package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot.OperationSynchroniseeDepot;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa.OperationSynchroniseeJpa;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Journal d'idempotence et paramètres de la synchronisation sur PostgreSQL réel, sous la RLS du tenant. */
class SynchronisationInfrastructureTest extends IntegrationPostgres implements OperationsSynchroniseesRepositoryContrat {

    @Autowired
    private OperationsSynchroniseesRepository journal;

    @Autowired
    private ParametresSynchronisationLecture parametres;

    @Autowired
    private OperationSynchroniseeDepot depot;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private ReceptionsHorsLigne receptions;

    @Autowired
    private ComptesHorsLigne comptes;

    @Override
    public OperationsSynchroniseesRepository journal() {
        return journal;
    }

    @Test
    void doitRendreLaDureeDuTenantSeulement() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures, version, modifie_le) VALUES (:t, 12, 1, now())")
                .param("t", locataire).update();

        // Act
        Optional<DureeHorsLigne> duree = parametres.duree(new LocataireId(locataire));

        // Assert
        assertThat(duree).contains(new DureeHorsLigne(12));
        assertThat(parametres.duree(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitConserverLeTypeLAuteurEtLesInstantsDeLaCleReservee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OperationRecue recue = new OperationRecue(new OperationId(UUID.randomUUID()), TypeOperation.COMPTE_INVENTAIRE,
                new Acteur("chef-nord"), Instant.parse("2026-12-05T11:00:00Z"), Instant.parse("2026-12-05T12:00:00Z"));
        journal.reserver(locataire, recue);

        // Act
        Optional<OperationSynchroniseeJpa> lue = transactions.execute(statut -> {
            portee.appliquer(locataire);
            return depot.findByLocataireIdAndId(locataire.valeur(), recue.id().valeur());
        });

        // Assert
        assertThat(lue).hasValueSatisfying(ligne -> assertThat(List.of(ligne.locataireId(), ligne.id(), ligne.type(), ligne.auteur(),
                ligne.saisieLe(), ligne.recueLe())).containsExactly(locataire.valeur(), recue.id().valeur(), "COMPTE_INVENTAIRE",
                "chef-nord", recue.saisieLe(), recue.recueLe()));
    }

    @Test
    void doitIgnorerUnIdentifiantDeSiteMalForme() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        List<Object> lus = List.of(receptions.enCours(locataire, "pas-un-uuid"), comptes.priseEnCours(locataire, "pas-un-uuid"));

        // Assert
        assertThat(lus).containsExactly((Object) List.of(), Optional.empty());
    }
}
