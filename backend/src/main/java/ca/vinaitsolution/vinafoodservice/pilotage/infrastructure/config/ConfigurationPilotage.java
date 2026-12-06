package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.EvolutionCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RapportCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ReferencesPilotageGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteePilotage;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du module pilotage (VF-24) : rapports composés à la lecture à partir des ports publiés des autres modules. */
@Configuration
public class ConfigurationPilotage {

    @Bean
    PorteePilotage porteePilotage(PorteeUtilisateur portee, SitesPilotage sites) {
        return new PorteePilotage(portee, sites);
    }

    @Bean
    CalculRapport calculRapport(ProductionPilotage production, CoutsPilotage couts) {
        return new CalculRapport(production, couts);
    }

    @Bean
    AssemblageRapport.Sources sourcesPilotage(PrestatairesPilotage prestataires, TypesRepasPilotage typesRepas) {
        return new AssemblageRapport.Sources(prestataires, typesRepas);
    }

    @Bean
    AssemblageRapport assemblageRapport(PorteePilotage portee, CalculRapport calcul, AssemblageRapport.Sources sources, Horloge horloge) {
        return new AssemblageRapport(portee, calcul, sources, horloge);
    }

    @Bean
    ReferencesPilotageGestionnaire referencesPilotageGestionnaire(PorteePilotage portee) {
        return new ReferencesPilotageGestionnaire(portee);
    }

    @Bean
    RapportCoutsGestionnaire rapportCoutsGestionnaire(AssemblageRapport assemblage) {
        return new RapportCoutsGestionnaire(assemblage);
    }

    @Bean
    ExporterRapportGestionnaire exporterRapportGestionnaire(AssemblageRapport assemblage, RenduRapport rendu) {
        return new ExporterRapportGestionnaire(assemblage, rendu);
    }

    @Bean
    EvolutionCoutsGestionnaire evolutionCoutsGestionnaire(PorteePilotage portee, CalculRapport calcul, Horloge horloge) {
        return new EvolutionCoutsGestionnaire(portee, calcul, horloge);
    }
}
