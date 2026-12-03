package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirParametresSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Paramètres de session du tenant (ST-25). */
@Configuration
public class ConfigurationSession {

    @Bean
    LireParametresSessionGestionnaire lireParametresSessionGestionnaire(ParametresSessionRepository parametres) {
        return new LireParametresSessionGestionnaire(parametres);
    }

    @Bean
    DefinirParametresSessionGestionnaire definirParametresSessionGestionnaire(ParametresSessionRepository parametres) {
        return new DefinirParametresSessionGestionnaire(parametres);
    }
}
