package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.SuivreAvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesFluxAvis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Compteur des avis non lus poussé (VF-77, ADR 0194) : flux tenus par l'instance, inscrits à la diffusion entre instances dès le
 * démarrage (l'écoute est rendue à l'arrêt), battement sur un fil dédié : une écriture SSE lente ne retarde pas le planificateur
 * partagé des autres tâches, et un battement en échec n'empêche pas le suivant.
 */
@Configuration
public class ConfigurationFluxAvisNonLus {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ConfigurationFluxAvisNonLus.class);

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

    /** Fil dédié au battement, arrêté avec le contexte (fermeture du bean). */
    @Bean
    AutoCloseable battementFluxAvisNonLus(FluxAvisNonLusAdaptateur flux, ProprietesFluxAvis proprietes) {
        ScheduledExecutorService fil = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().name("vinafood-battement-avis").daemon().factory());
        long cadence = proprietes.battement().toMillis();
        fil.scheduleWithFixedDelay(() -> battre(flux), cadence, cadence, TimeUnit.MILLISECONDS);
        return fil::shutdownNow;
    }

    static void battre(FluxAvisNonLusAdaptateur flux) {
        try {
            flux.battre();
        } catch (RuntimeException echec) {
            JOURNAL.warn("Battement des flux du compteur des avis en échec ({})", echec.getClass().getSimpleName());
        }
    }

    @Bean
    SuivreAvisNonLusGestionnaire suivreAvisNonLusGestionnaire(FluxAvisNonLusAdaptateur flux, Horloge horloge) {
        return new SuivreAvisNonLusGestionnaire(flux, horloge);
    }
}
