package ca.vinaitsolution.vinafoodservice.notification.infrastructure.redaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Courriel bilingue (fr-CA puis en-CA, langues de la plateforme) tiré de {@code messages*.properties} : texte générique du type et lien
 * vers la vue de l'application, où l'authentification et les permissions s'appliquent (MT-08 a, règle 3).
 */
@Component
public class RedactionNotificationMessagesAdaptateur implements RedactionNotification {

    private static final Locale FRANCAIS = Locale.CANADA_FRENCH;
    private static final Locale ANGLAIS = Locale.CANADA;
    private static final String SEPARATEUR = "\n\n----\n\n";

    private final MessageSource messages;
    private final ProprietesNotification proprietes;

    public RedactionNotificationMessagesAdaptateur(MessageSource messages, ProprietesNotification proprietes) {
        this.messages = messages;
        this.proprietes = proprietes;
    }

    @Override
    public CourrielVue rediger(String type, String chemin, String destinataire) {
        String lien = proprietes.adresseApplication() + chemin;
        String cle = "notification.courriel." + type;
        String sujet = texte(cle + ".sujet", FRANCAIS, lien) + " / " + texte(cle + ".sujet", ANGLAIS, lien);
        String corps = texte(cle + ".corps", FRANCAIS, lien) + SEPARATEUR + texte(cle + ".corps", ANGLAIS, lien);
        return new CourrielVue(destinataire, sujet, corps);
    }

    private String texte(String cle, Locale langue, String lien) {
        return messages.getMessage(cle, new Object[] {lien}, langue);
    }
}
