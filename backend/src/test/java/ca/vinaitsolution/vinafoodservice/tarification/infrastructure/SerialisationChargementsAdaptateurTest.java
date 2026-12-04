package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.SerialisationChargementsContrat;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.SerialisationChargementsAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Verrou consultatif de transaction contre PostgreSQL (VF-03c) : contrat du port, puis ce que seule la base garantit — les
 * écritures du premier chargement sont visibles du second, celles d'un traitement en échec sont annulées, et le délai
 * d'attente ne reste pas appliqué au reste de la transaction.
 */
class SerialisationChargementsAdaptateurTest extends IntegrationPostgres implements SerialisationChargementsContrat {

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private ParametresTarificationRepository parametres;

    @Override
    public SerialisationChargements serialisation(Duration attente) {
        return new SerialisationChargementsAdaptateur(transaction, jdbc, portee, attente);
    }

    @Override
    public LocataireId locataire() {
        return TarificationFabrique.locataire();
    }

    @Test
    void doitMontrerAuSecondChargementLesEcrituresDuPremier() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(Duration.ofSeconds(DELAI_SECONDES));
        LocataireId locataire = locataire();
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        CountDownLatch premierEntre = new CountDownLatch(1);
        CountDownLatch premierLibere = new CountDownLatch(1);
        CompletableFuture<Boolean> premier = CompletableFuture.supplyAsync(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            premierEntre.countDown();
            parametres.enregistrer(TarificationFabrique.parametres(locataire, 40), VersionAgregat.INITIALE);
            return attendre(premierLibere);
        }));
        premierEntre.await(DELAI_SECONDES, TimeUnit.SECONDS);
        CompletableFuture<Optional<ParametresTarification>> second = CompletableFuture.supplyAsync(
                () -> verrou.sousVerrou(locataire, fournisseur, () -> parametres.charger(locataire)));

        // Act
        premierLibere.countDown();

        // Assert
        assertThat(premier.get(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
        assertThat(second.get(DELAI_SECONDES, TimeUnit.SECONDS)).get().extracting(p -> p.seuil().pourcentage()).isEqualTo(40);
    }

    @Test
    void doitAnnulerLesEcrituresDUnTraitementEnEchec() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        catchThrowable(() -> verrou.sousVerrou(locataire, new FournisseurId(UUID.randomUUID()), () -> {
            parametres.enregistrer(TarificationFabrique.parametres(locataire, 40), VersionAgregat.INITIALE);
            throw new IllegalStateException("contrôle interrompu");
        }));

        // Act
        Optional<ParametresTarification> relus = parametres.charger(locataire);

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    void doitRetablirLeDelaiDAttenteApresLaPriseDuVerrou() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);

        // Act
        String delai = verrou.sousVerrou(locataire(), new FournisseurId(UUID.randomUUID()),
                () -> jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single());

        // Assert
        assertThat(delai).isEqualTo("0");
    }

    private static boolean attendre(CountDownLatch liberation) {
        try {
            return liberation.await(DELAI_SECONDES, TimeUnit.SECONDS);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
