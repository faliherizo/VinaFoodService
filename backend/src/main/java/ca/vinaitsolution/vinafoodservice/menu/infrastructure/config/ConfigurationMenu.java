package ca.vinaitsolution.vinafoodservice.menu.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.PrevoirJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RetirerJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CalendrierCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerCyclesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerJourneesThematiquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ProposerCalageGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalageSemaineComplete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationMenu {

    @Bean
    PolitiqueCalage politiqueCalage() {
        return new PolitiqueCalageSemaineComplete();
    }

    @Bean
    CreerCycleGestionnaire.Services servicesCycle(CycleMenusRepository cycles, GenerateurIdentifiant generateur,
                                                 PolitiqueCalage calage) {
        return new CreerCycleGestionnaire.Services(cycles, generateur, calage);
    }

    @Bean
    CreerCycleGestionnaire creerCycleGestionnaire(CreerCycleGestionnaire.Services services, SitesMenu sites, RotationsSite rotations,
                                                  PorteeUtilisateur portee) {
        return new CreerCycleGestionnaire(services, sites, rotations, portee);
    }

    @Bean
    PrevoirJourneeExceptionGestionnaire prevoirJourneeExceptionGestionnaire(CycleMenusRepository cycles,
                                                                            JourneesThematiques journees,
                                                                            PorteeUtilisateur portee) {
        return new PrevoirJourneeExceptionGestionnaire(cycles, journees, portee);
    }

    @Bean
    RetirerJourneeExceptionGestionnaire retirerJourneeExceptionGestionnaire(CycleMenusRepository cycles, PorteeUtilisateur portee) {
        return new RetirerJourneeExceptionGestionnaire(cycles, portee);
    }

    @Bean
    ListerCyclesGestionnaire listerCyclesGestionnaire(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        return new ListerCyclesGestionnaire(lecture, portee);
    }

    @Bean
    LireCycleGestionnaire lireCycleGestionnaire(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        return new LireCycleGestionnaire(lecture, portee);
    }

    @Bean
    CalendrierCycleGestionnaire calendrierCycleGestionnaire(CycleMenusLecture lecture, RotationsSite rotations,
                                                            PorteeUtilisateur portee) {
        return new CalendrierCycleGestionnaire(lecture, rotations, portee);
    }

    @Bean
    ProposerCalageGestionnaire proposerCalageGestionnaire(SitesMenu sites, RotationsSite rotations, PorteeUtilisateur portee,
                                                          PolitiqueCalage calage) {
        return new ProposerCalageGestionnaire(sites, rotations, portee, calage);
    }

    @Bean
    ListerJourneesThematiquesGestionnaire listerJourneesThematiquesGestionnaire(JourneesThematiques journees) {
        return new ListerJourneesThematiquesGestionnaire(journees);
    }
}
