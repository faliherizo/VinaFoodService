package ca.vinaitsolution.vinafoodservice.notification.infrastructure.redaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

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

    /** Langue choisie par le destinataire (VF-59) : sujet et corps dans cette seule langue ; une langue inconnue reste bilingue. */
    @Override
    public CourrielVue rediger(String type, String chemin, String destinataire, Optional<String> langue) {
        Optional<Locale> choisie = langue.map(Locale::forLanguageTag).filter(locale -> locale.equals(FRANCAIS) || locale.equals(ANGLAIS));
        if (choisie.isEmpty()) {
            return rediger(type, chemin, destinataire);
        }
        String lien = proprietes.adresseApplication() + chemin;
        String cle = "notification.courriel." + type;
        return new CourrielVue(destinataire, texte(cle + ".sujet", choisie.get(), lien), texte(cle + ".corps", choisie.get(), lien));
    }

    private String texte(String cle, Locale langue, String lien) {
        return messages.getMessage(cle, new Object[] {lien}, langue);
    }
}
