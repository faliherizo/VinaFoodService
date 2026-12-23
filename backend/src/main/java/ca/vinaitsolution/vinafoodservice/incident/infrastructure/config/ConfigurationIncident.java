package ca.vinaitsolution.vinafoodservice.incident.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CloreEvenementGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CompleterRubriquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.RemplacerSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireEvenementSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.ListerEvenementsSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.proprietes.ProprietesDetection;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.transaction.adaptateur.DetectionDiffereeAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class ConfigurationIncident {

    /** File de la détection différée (ADR 0196) : au-delà, un signal est abandonné et journalisé plutôt que d'épuiser la mémoire. */
    static final int FILE_DETECTION = 10_000;

    @Bean
    DetecterAccesAnormalGestionnaire.Registres registresIncident(EvenementSecuriteRepository evenements, ParametresDetectionRepository parametres) {
        return new DetecterAccesAnormalGestionnaire.Registres(evenements, parametres);
    }

    @Bean
    DetecterAccesAnormalGestionnaire.Services servicesIncident(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur,
                                                               ProprietesDetection detection) {
        return new DetecterAccesAnormalGestionnaire.Services(horloge, generateur, publicateur, detection.reglages());
    }

    @Bean
    DetecterAccesAnormalGestionnaire detecterAccesAnormalGestionnaire(DetecterAccesAnormalGestionnaire.Registres registres,
                                                                      ActiviteAcces activite, DetecterAccesAnormalGestionnaire.Services services) {
        return new DetecterAccesAnormalGestionnaire(registres, activite, services);
    }

    /**
     * Un seul fil de détection par instance, file bornée : la détection ne prend jamais plus d'une connexion du pool, et une rafale de
     * refus ne retarde aucune requête. Arrêté par l'adaptateur avec le contexte : les signaux en file sont abandonnés, sans reprise.
     */
    @Bean(destroyMethod = "")
    ExecutorService executeurDetection() {
        return new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(FILE_DETECTION),
                Thread.ofVirtual().name("detection-acces-", 0).factory(), new ThreadPoolExecutor.AbortPolicy());
    }

    @Bean(destroyMethod = "arreter")
    DetectionDiffereeAdaptateur detectionDiffereeAdaptateur(PlatformTransactionManager transactions, VerrouTransactionnel verrou,
                                                            DetecterAccesAnormalGestionnaire detection) {
        return new DetectionDiffereeAdaptateur(executeurDetection(), transactions, verrou, detection);
    }

    @Bean
    CompleterRubriquesGestionnaire completerRubriquesGestionnaire(EvenementSecuriteRepository evenements) {
        return new CompleterRubriquesGestionnaire(evenements);
    }

    @Bean
    CloreEvenementGestionnaire cloreEvenementGestionnaire(EvenementSecuriteRepository evenements, Horloge horloge) {
        return new CloreEvenementGestionnaire(evenements, horloge);
    }

    @Bean
    RemplacerSeuilsGestionnaire remplacerSeuilsGestionnaire(ParametresDetectionRepository parametres, Horloge horloge,
                                                            ProprietesDetection detection) {
        return new RemplacerSeuilsGestionnaire(parametres, horloge, detection.reglages());
    }

    @Bean
    ListerEvenementsSecuriteGestionnaire listerEvenementsSecuriteGestionnaire(EvenementSecuriteLecture lecture) {
        return new ListerEvenementsSecuriteGestionnaire(lecture);
    }

    @Bean
    LireEvenementSecuriteGestionnaire lireEvenementSecuriteGestionnaire(EvenementSecuriteLecture lecture) {
        return new LireEvenementSecuriteGestionnaire(lecture);
    }

    @Bean
    LireSeuilsGestionnaire lireSeuilsGestionnaire(ParametresDetectionRepository parametres, ProprietesDetection detection) {
        return new LireSeuilsGestionnaire(parametres, detection.reglages());
    }
}
