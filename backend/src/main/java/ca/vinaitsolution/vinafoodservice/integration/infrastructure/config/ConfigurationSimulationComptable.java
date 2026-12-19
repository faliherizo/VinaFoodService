package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurComptableSimuleAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesSimulationComptable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Serveur comptable simulé des tirs de mesure (VF-41, ADR 0169) : stratégie {@code simulation} offerte au registre des stratégies
 * sous le profil {@code perf} seulement ; aucun autre profil, production comprise, ne l'assemble.
 */
@Configuration
@Profile("perf")
public class ConfigurationSimulationComptable {

    @Bean
    PasserelleComptable passerelleComptableSimulee(Horloge horloge, ProprietesSimulationComptable proprietes) {
        return new ConnecteurComptableSimuleAdaptateur(horloge, proprietes);
    }
}
