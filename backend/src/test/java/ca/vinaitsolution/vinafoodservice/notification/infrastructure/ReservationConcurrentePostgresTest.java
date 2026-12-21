package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Capacités écrites en HQL plutôt qu'en SQL natif (ADR 0189), éprouvées par deux transactions simultanées : réservation d'un lot de
 * file qui saute les lignes tenues, première insertion « sans conflit ».
 */
class ReservationConcurrentePostgresTest extends IntegrationPostgres {

    private static final int DELAI_SECONDES = 20;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private NotificationRepository notifications;

    @Autowired
    private DestinatairesRepository destinataires;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitSauterLesNotificationsQuUneAutreInstanceTient() {
        // Arrange
        IntStream.range(0, 5).forEach(rang -> notifications.ajouter(NotificationFabrique.preparee(locataire, "n" + rang + "@exemple.ca",
                NotificationFabrique.MAINTENANT.plusSeconds(rang))));

        // Act
        List<String> autreInstance = transaction.execute(statut -> {
            notifications.enAttente(locataire, 2);
            return ailleurs(() -> adresses(notifications.enAttente(locataire, 2)));
        });

        // Assert
        assertThat(autreInstance).containsExactly("n2@exemple.ca", "n3@exemple.ca");
    }

    @Test
    void doitFaireAttendreLaSecondePremiereDesignationPuisLEnregistrerSansConflit() {
        // Arrange
        Destinataires vides = Destinataires.aucun(locataire);
        CompletableFuture<Void> seconde = transaction.execute(statut -> {
            destinataires.enregistrer(vides);
            CompletableFuture<Void> autreInstance = CompletableFuture.runAsync(() -> destinataires.enregistrer(vides));
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> autreInstance.get(500, TimeUnit.MILLISECONDS));
            return autreInstance;
        });

        // Act
        seconde.orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join();

        // Assert
        assertThat(proprietaire().sql("SELECT count(*) FROM notification.destinataires WHERE locataire_id = ?").param(locataire.valeur())
                .query(Long.class).single()).isOne();
    }

    private static List<String> adresses(List<Notification> lot) {
        return lot.stream().map(notification -> notification.identite().destinataire().valeur()).toList();
    }

    private static <T> T ailleurs(Supplier<T> lecture) {
        return CompletableFuture.supplyAsync(lecture).orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join();
    }
}
