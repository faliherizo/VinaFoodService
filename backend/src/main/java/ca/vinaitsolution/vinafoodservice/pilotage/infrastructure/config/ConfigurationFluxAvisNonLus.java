package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.SuivreAvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesFluxAvis;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;

/**
 * Compteur des avis non lus poussé (VF-77, ADR 0194) : flux tenus par l'instance, inscrits à la diffusion entre instances dès le
 * démarrage (l'écoute est rendue à l'arrêt), battement planifié.
 */
@Configuration
@EnableScheduling
public class ConfigurationFluxAvisNonLus {

    @Bean
    FluxAvisNonLusAdaptateur.Sources sourcesFluxAvisNonLus(AvisAlertesLecture avis, RegistreLocataires registre, Horloge horloge) {
        return new FluxAvisNonLusAdaptateur.Sources(avis, registre, horloge);
    }

    @Bean
    FluxAvisNonLusAdaptateur fluxAvisNonLus(FluxAvisNonLusAdaptateur.Sources sources, DiffusionEntreInstances diffusion,
                                            ProprietesFluxAvis proprietes) {
        return new FluxAvisNonLusAdaptateur(sources, diffusion,
                new FluxAvisNonLusAdaptateur.Limites(proprietes.parPersonne(), proprietes.parInstance()));
    }

    @Bean
    DiffusionEntreInstances.Ecoute ecouteFluxAvisNonLus(FluxAvisNonLusAdaptateur flux) {
        return flux.ecouter();
    }

    @Bean
    SchedulingConfigurer battementFluxAvisNonLus(FluxAvisNonLusAdaptateur flux, ProprietesFluxAvis proprietes) {
        return registre -> registre.addFixedDelayTask(flux::battre, proprietes.battement());
    }

    @Bean
    SuivreAvisNonLusGestionnaire suivreAvisNonLusGestionnaire(FluxAvisNonLusAdaptateur flux, Horloge horloge) {
        return new SuivreAvisNonLusGestionnaire(flux, horloge);
    }
}
