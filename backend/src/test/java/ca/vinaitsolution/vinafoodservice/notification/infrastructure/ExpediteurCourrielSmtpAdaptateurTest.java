package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.courriel.adaptateur.ExpediteurCourrielSmtpAdaptateur;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Canal SMTP (MT-08 a, règle 4) : envoi, panne passagère (CA-4), canal non configuré (aucun hôte ou aucun expéditeur). */
class ExpediteurCourrielSmtpAdaptateurTest {

    private static final CourrielVue COURRIEL = new CourrielVue("vinafood@exemple.ca", "Sujet", "Corps");
    private static final ProprietesNotification PROPRIETES = new ProprietesNotification("", "vinafood-noreply@exemple.ca", false, Duration.ZERO);

    /** Serveur SMTP simulé : retient les messages, ou échoue. */
    private static final class ServeurSimule extends JavaMailSenderImpl {

        private final List<SimpleMailMessage> recus = new ArrayList<>();
        private final boolean estEnPanne;

        private ServeurSimule(boolean estEnPanne) {
            this.estEnPanne = estEnPanne;
        }

        @Override
        public void send(SimpleMailMessage... messages) {
            if (estEnPanne) {
                throw new MailSendException("serveur indisponible");
            }
            recus.addAll(List.of(messages));
        }
    }

    @Test
    void doitExpedierParLeServeurConfigureDepuisLExpediteurDeLaPlateforme() {
        // Arrange
        ServeurSimule serveur = new ServeurSimule(false);

        // Act
        ExpediteurCourriel.Resultat resultat = adaptateur(serveur, PROPRIETES).expedier(COURRIEL);

        // Assert
        assertThat(resultat).isEqualTo(ExpediteurCourriel.Resultat.ENVOYE);
        assertThat(serveur.recus).singleElement().satisfies(message -> {
            assertThat(message.getFrom()).isEqualTo("vinafood-noreply@exemple.ca");
            assertThat(message.getTo()).containsExactly("vinafood@exemple.ca");
            assertThat(message.getSubject()).isEqualTo("Sujet");
            assertThat(message.getText()).isEqualTo("Corps");
        });
    }

    @Test
    void doitSignalerUnEchecPassagerQuandLeServeurEstEnPanne() {
        // Act
        ExpediteurCourriel.Resultat resultat = adaptateur(new ServeurSimule(true), PROPRIETES).expedier(COURRIEL);

        // Assert
        assertThat(resultat).isEqualTo(ExpediteurCourriel.Resultat.ECHEC_PASSAGER);
    }

    @Test
    void doitSignalerUnCanalNonConfigureSansServeur() {
        // Arrange
        ExpediteurCourrielSmtpAdaptateur adaptateur = new ExpediteurCourrielSmtpAdaptateur(new StaticListableBeanFactory()
                .getBeanProvider(JavaMailSender.class), PROPRIETES);

        // Act
        ExpediteurCourriel.Resultat resultat = adaptateur.expedier(COURRIEL);

        // Assert
        assertThat(resultat).isEqualTo(ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE);
    }

    @Test
    void doitSignalerUnCanalNonConfigureSansExpediteur() {
        // Arrange
        ServeurSimule serveur = new ServeurSimule(false);

        // Act
        ExpediteurCourriel.Resultat resultat = adaptateur(serveur, new ProprietesNotification(null, null, false, null)).expedier(COURRIEL);

        // Assert
        assertThat(resultat).isEqualTo(ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE);
        assertThat(serveur.recus).isEmpty();
    }

    private static ExpediteurCourrielSmtpAdaptateur adaptateur(JavaMailSender serveur, ProprietesNotification proprietes) {
        return new ExpediteurCourrielSmtpAdaptateur(new StaticListableBeanFactory(Map.of("smtp", serveur)).getBeanProvider(JavaMailSender.class),
                proprietes);
    }
}
