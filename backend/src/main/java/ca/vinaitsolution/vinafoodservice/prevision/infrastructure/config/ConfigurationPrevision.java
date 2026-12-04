package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.CreerContingentGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DefinirCeduleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.ContingentLecture;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerContingentsGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationPrevision {

    @Bean
    CreerContingentGestionnaire creerContingentGestionnaire(ContingentRepository contingents, GenerateurIdentifiant generateur) {
        return new CreerContingentGestionnaire(contingents, generateur);
    }

    @Bean
    DefinirCeduleGestionnaire.Depots depotsCedule(ContingentRepository contingents, CeduleRepository cedules) {
        return new DefinirCeduleGestionnaire.Depots(contingents, cedules);
    }

    @Bean
    DefinirCeduleGestionnaire definirCeduleGestionnaire(DefinirCeduleGestionnaire.Depots depots, SitesPrevision sites,
                                                        PorteeUtilisateur portee, GenerateurIdentifiant generateur) {
        return new DefinirCeduleGestionnaire(depots, sites, portee, generateur);
    }

    @Bean
    ListerContingentsGestionnaire listerContingentsGestionnaire(ContingentLecture lecture, PorteeUtilisateur portee) {
        return new ListerContingentsGestionnaire(lecture, portee);
    }
}
