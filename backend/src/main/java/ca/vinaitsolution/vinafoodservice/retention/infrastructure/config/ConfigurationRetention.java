package ca.vinaitsolution.vinafoodservice.retention.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DefinirDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import ca.vinaitsolution.vinafoodservice.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.LireDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerPurgesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.ApprouverDispositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DemanderDispositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import ca.vinaitsolution.vinafoodservice.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ConsulterArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerArchivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerDispositionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DispositionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationRetention {

    @Bean
    DefinirDureesGestionnaire definirPolitiqueGestionnaire(DureesRetentionRepository politiques) {
        return new DefinirDureesGestionnaire(politiques);
    }

    @Bean
    PurgerGestionnaire.Services servicesPurge(Horloge horloge, GenerateurIdentifiant generateur) {
        return new PurgerGestionnaire.Services(horloge, generateur);
    }

    @Bean
    PurgerGestionnaire.Operations operationsConservation(Destruction destruction, Archivage archivage) {
        return new PurgerGestionnaire.Operations(destruction, archivage);
    }

    @Bean
    PurgerGestionnaire purgerGestionnaire(DureesRetentionRepository politiques, PurgerGestionnaire.Operations operations,
                                          RegistrePurgesRepository registre, PurgerGestionnaire.Services services) {
        return new PurgerGestionnaire(politiques, operations, registre, services);
    }

    @Bean
    DemanderDispositionGestionnaire demanderDispositionGestionnaire(DispositionRepository dispositions, GenerateurIdentifiant generateur,
                                                                    Horloge horloge) {
        return new DemanderDispositionGestionnaire(dispositions, generateur, horloge);
    }

    @Bean
    ApprouverDispositionGestionnaire.Services servicesDisposition(Horloge horloge, GenerateurIdentifiant generateur,
                                                                  RegistrePurgesRepository registre) {
        return new ApprouverDispositionGestionnaire.Services(horloge, generateur, registre);
    }

    @Bean
    ApprouverDispositionGestionnaire approuverDispositionGestionnaire(DispositionRepository dispositions, DureesRetentionRepository politiques,
                                                                      Archivage archivage, ApprouverDispositionGestionnaire.Services services) {
        return new ApprouverDispositionGestionnaire(dispositions, politiques, archivage, services);
    }

    @Bean
    ListerDispositionsGestionnaire listerDispositionsGestionnaire(DispositionLecture lecture) {
        return new ListerDispositionsGestionnaire(lecture);
    }

    @Bean
    ListerArchivesGestionnaire listerArchivesGestionnaire(ArchiveLecture lecture) {
        return new ListerArchivesGestionnaire(lecture);
    }

    @Bean
    ConsulterArchiveGestionnaire consulterArchiveGestionnaire(ArchiveLecture lecture) {
        return new ConsulterArchiveGestionnaire(lecture);
    }

    @Bean
    LireDureesGestionnaire lirePolitiqueGestionnaire(DureesRetentionRepository politiques) {
        return new LireDureesGestionnaire(politiques);
    }

    @Bean
    ListerPurgesGestionnaire listerPurgesGestionnaire(PurgeLecture lecture) {
        return new ListerPurgesGestionnaire(lecture);
    }
}
