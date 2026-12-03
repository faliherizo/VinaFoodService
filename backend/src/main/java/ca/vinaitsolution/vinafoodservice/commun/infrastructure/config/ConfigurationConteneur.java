package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.web.ProblemeConteneurValve;
import org.apache.catalina.core.StandardHost;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tomcat rend ses propres erreurs (requête trop longue, mal formée) au format RFC 9457 (écart E-19). La valve est posée sur l'hôte
 * avant son démarrage, sous le nom de classe attendu : Tomcat la reconnaît et n'ajoute pas sa page HTML.
 */
@Configuration
public class ConfigurationConteneur {

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> erreursDuConteneur(MessageSource messages, LocaleResolver langues,
                                                                               JsonMapper json) {
        return fabrique -> fabrique.addContextCustomizers(contexte -> {
            StandardHost hote = (StandardHost) contexte.getParent();
            hote.setErrorReportValveClass(ProblemeConteneurValve.class.getName());
            hote.getPipeline().addValve(new ProblemeConteneurValve(messages, langues, json));
        });
    }
}
