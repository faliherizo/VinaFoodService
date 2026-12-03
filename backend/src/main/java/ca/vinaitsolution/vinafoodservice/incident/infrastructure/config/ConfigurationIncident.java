package ca.vinaitsolution.vinafoodservice.incident.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ActiviteConsultations;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CloreEvenementGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CompleterRubriquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DefinirSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireEvenementSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.ListerEvenementsSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.proprietes.ProprietesDetection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationIncident {

    @Bean
    DetecterAccesAnormalGestionnaire.Registres registresIncident(EvenementSecuriteRepository evenements, SeuilsDetectionRepository seuils) {
        return new DetecterAccesAnormalGestionnaire.Registres(evenements, seuils);
    }

    @Bean
    DetecterAccesAnormalGestionnaire.Services servicesIncident(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur,
                                                               ProprietesDetection detection) {
        return new DetecterAccesAnormalGestionnaire.Services(horloge, generateur, publicateur, detection.seuils());
    }

    @Bean
    DetecterAccesAnormalGestionnaire detecterAccesAnormalGestionnaire(DetecterAccesAnormalGestionnaire.Registres registres,
                                                                      ActiviteConsultations activite, DetecterAccesAnormalGestionnaire.Services services) {
        return new DetecterAccesAnormalGestionnaire(registres, activite, services);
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
    DefinirSeuilsGestionnaire definirSeuilsGestionnaire(SeuilsDetectionRepository seuils) {
        return new DefinirSeuilsGestionnaire(seuils);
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
    LireSeuilsGestionnaire lireSeuilsGestionnaire(SeuilsDetectionRepository seuils, ProprietesDetection detection) {
        return new LireSeuilsGestionnaire(seuils, detection.seuils());
    }
}
