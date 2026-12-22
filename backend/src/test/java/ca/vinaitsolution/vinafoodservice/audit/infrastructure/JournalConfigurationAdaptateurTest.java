package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinafoodservice.audit.doublure.JournalConfigurationContrat;
import ca.vinaitsolution.vinafoodservice.audit.doublure.JournalFabrique;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du journal contre Spring Data JPA et PostgreSQL réel (ADR 0009) ; écriture seulement dans une transaction existante ;
 * rôle applicatif sans UPDATE ni DELETE sur les entrées (MT-05, règle 3).
 */
class JournalConfigurationAdaptateurTest extends IntegrationPostgres implements JournalConfigurationContrat {

    @Autowired
    private JournalConfigurationRepository journal;

    @Autowired
    private JournalConfigurationLecture lecture;

    @Autowired
    private TransactionTemplate transaction;

    @Override
    public JournalConfigurationRepository journal() {
        return journal;
    }

    @Override
    public JournalConfigurationLecture lecture() {
        return lecture;
    }

    @Override
    public void ecrire(Runnable ecriture) {
        transaction.executeWithoutResult(etat -> ecriture.run());
    }

    @Test
    void doitRefuserUneEcritureHorsDeLaTransactionDUneCommande() {
        // Act & Assert
        assertThatExceptionOfType(IllegalTransactionStateException.class).isThrownBy(() -> journal.verrouillerTete(
                new LocataireId(UUID.randomUUID())));
    }

    /**
     * Un domaine valide ne contient ni `_`, ni `%`, ni `!` : écrits dans le filtre, ces caractères doivent rester littéraux. Sans
     * échappement, `re_erentiel`, `referentie_`, `re%` et `%` rendraient l'entrée (famille `referentiel.catalogue`), et
     * `referentiel!` deviendrait `referentiel` suivi d'un point littéral.
     */
    @ParameterizedTest
    @CsvSource({"referentiel, 1", "referentiel.catalogue, 1", "referentiel-ancien, 0", "re_erentiel, 0", "re%, 0", "%, 0",
        "referentiel!, 0", "referentie_, 0"})
    void doitLireLaFamilleDuFiltreSansJokers(String famille, int attendues) {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        transaction.executeWithoutResult(etat -> journal.ajouter(JournalFabrique.entree(locataire, journal.verrouillerTete(locataire),
                JournalFabrique.modification("referentiel.catalogue.creer", "c-1", Map.of("code", "c1")), 1)));

        // Act
        Page<EntreeJournalVue> page = lecture.lister(locataire, new CriteresJournal(Optional.of(famille), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty()), new Pagination(1, 10));

        // Assert
        assertThat(page.total()).isEqualTo(attendues);
    }

    @Test
    void doitLimiterLeRoleApplicatifALAjoutEtALaLecture() {
        // Act
        List<String> droits = proprietaire().sql("SELECT privilege_type FROM information_schema.role_table_grants WHERE grantee = :role "
                + "AND table_schema = 'audit' AND table_name = 'entree_journal_configuration' ORDER BY privilege_type")
                .param("role", ROLE_APPLICATION).query(String.class).list();

        // Assert
        assertThat(droits).containsExactly("INSERT", "SELECT");
    }
}
