package ca.vinaitsolution.vinafoodservice.notification.infrastructure.courriel.adaptateur;

import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Canal SMTP (MT-08 a, règle 4) : actif seulement si l'exploitation a fourni {@code spring.mail.host} et un expéditeur ; sinon chaque
 * notification échoue « canal non configuré », sans nouvelle tentative. Une erreur SMTP est un échec passager, retenté.
 */
@Component
public class ExpediteurCourrielSmtpAdaptateur implements ExpediteurCourriel {

    private final ObjectProvider<JavaMailSender> serveur;
    private final ProprietesNotification proprietes;

    public ExpediteurCourrielSmtpAdaptateur(ObjectProvider<JavaMailSender> serveur, ProprietesNotification proprietes) {
        this.serveur = serveur;
        this.proprietes = proprietes;
    }

    @Override
    public Resultat expedier(CourrielVue courriel) {
        JavaMailSender smtp = serveur.getIfAvailable();
        if (smtp == null || proprietes.expediteur().isEmpty()) {
            return Resultat.CANAL_NON_CONFIGURE;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(proprietes.expediteur());
        message.setTo(courriel.destinataire());
        message.setSubject(courriel.sujet());
        message.setText(courriel.corps());
        try {
            smtp.send(message);
            return Resultat.ENVOYE;
        } catch (MailException echec) {
            return Resultat.ECHEC_PASSAGER;
        }
    }
}
