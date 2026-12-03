package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SessionsDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerProfilsDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.developpement.adaptateur.SessionsDemonstrationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionDemonstration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Connexion de démonstration (ADR 0018) : profils local et test seulement ; ailleurs, ni émetteur ni route. */
@Configuration
@Profile({"local", "test"})
public class ConfigurationConnexionDemonstration {

    @Bean
    SessionsDemonstration sessionsDemonstration(ProprietesConnexionDemonstration proprietes,
                                                @Value("${vinafood.securite.jeton.secret-developpement}") String secret, Horloge horloge) {
        return new SessionsDemonstrationAdaptateur(proprietes, secret, horloge);
    }

    @Bean
    ListerProfilsDemonstrationGestionnaire listerProfilsDemonstrationGestionnaire(SessionsDemonstration sessions) {
        return new ListerProfilsDemonstrationGestionnaire(sessions);
    }

    @Bean
    OuvrirSessionDemonstrationGestionnaire ouvrirSessionDemonstrationGestionnaire(SessionsDemonstration sessions) {
        return new OuvrirSessionDemonstrationGestionnaire(sessions);
    }
}
