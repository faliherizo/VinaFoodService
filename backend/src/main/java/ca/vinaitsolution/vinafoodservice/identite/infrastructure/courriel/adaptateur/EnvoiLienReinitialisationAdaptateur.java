package ca.vinaitsolution.vinafoodservice.identite.infrastructure.courriel.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionLocale;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.Executor;

/**
 * Courriel du lien de réinitialisation, par le canal SMTP du module notification, envoyé hors de la requête (anti-énumération par le
 * temps de réponse). Le jeton est placé dans le <b>fragment</b> de l'adresse : il n'atteint ni les journaux du serveur Web ni l'en-tête
 * {@code Referer}. Il ne transite pas par la boîte d'envoi persistée (ADR 0014), qui le conserverait en clair.
 */
public class EnvoiLienReinitialisationAdaptateur implements EnvoiLienReinitialisation {

    static final String SUJET = "identite.reinitialisation.courriel.sujet";
    static final String CORPS = "identite.reinitialisation.courriel.corps";
    static final String CHEMIN = "/connexion/reinitialisation?organisation=";
    private static final Logger JOURNAL = LoggerFactory.getLogger(EnvoiLienReinitialisationAdaptateur.class);

    private final ExpediteurCourriel expediteur;
    private final MessageSource messages;
    private final ProprietesConnexionLocale proprietes;
    private final Executor executeur;

    public EnvoiLienReinitialisationAdaptateur(ExpediteurCourriel expediteur, MessageSource messages, ProprietesConnexionLocale proprietes,
                                               Executor executeur) {
        this.expediteur = expediteur;
        this.messages = messages;
        this.proprietes = proprietes;
        this.executeur = executeur;
    }

    @Override
    public void envoyer(CourrielCompte courriel, CodeOrganisation organisation, JetonReinitialisation jeton, Duration validite) {
        Locale langue = LocaleContextHolder.getLocale();
        String lien = proprietes.adresseApplication() + CHEMIN + organisation.valeur() + "#jeton=" + jeton.reveler();
        CourrielVue message = new CourrielVue(courriel.reveler(), messages.getMessage(SUJET, null, langue),
                messages.getMessage(CORPS, new Object[] {lien, String.valueOf(validite.toMinutes())}, langue));
        executeur.execute(() -> signalerEchec(expediteur.expedier(message)));
    }

    /** Hors requête, un échec ne remonte à personne : il est consigné, sans adresse ni jeton (normes §3.4). */
    static void signalerEchec(ExpediteurCourriel.Resultat resultat) {
        if (resultat != ExpediteurCourriel.Resultat.ENVOYE) {
            JOURNAL.warn("Lien de réinitialisation non envoyé : {}", resultat);
        }
    }
}
