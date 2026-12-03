package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ChaineDecodage;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurSessionLocale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Sessions par compte local (ADR 0039) : clé RSA de la plateforme et fin commune de la chaîne de décodage, dans tous les profils.
 * Une paire éphémère n'est admise qu'en développement local et en essai ; ailleurs, la clé du coffre est exigée au démarrage.
 */
@Configuration
public class ConfigurationSessionLocale {

    @Bean
    CleSessionLocale cleSessionLocale(ProprietesSessionLocale proprietes, Environment environnement) {
        return environnement.matchesProfiles("local", "test") ? CleSessionLocale.depuis(proprietes) : CleSessionLocale.exigee(proprietes);
    }

    @Bean
    ChaineDecodage chaineDecodage(RegistreLocataires registre, CleSessionLocale cle, SessionsLocales sessions, Horloge horloge) {
        return new ChaineDecodage(registre, new DecodeurSessionLocale(cle, sessions, horloge));
    }
}
