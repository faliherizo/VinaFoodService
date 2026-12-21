package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AviserParCourrielGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.ChoisirCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.FixerPlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMonCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LirePlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage du canal courriel des avis d'alertes (VF-59, ADR 0186). */
@Configuration
public class ConfigurationCanalAvis {

    @Bean
    LireMonCanalAvisGestionnaire lireMonCanalAvisGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels) {
        return new LireMonCanalAvisGestionnaire(canaux, courriels);
    }

    @Bean
    ChoisirCanalAvisGestionnaire choisirCanalAvisGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels,
                                                              GenerateurIdentifiant identifiants, Horloge horloge) {
        return new ChoisirCanalAvisGestionnaire(canaux, courriels, identifiants, horloge);
    }

    @Bean
    AviserParCourrielGestionnaire aviserParCourrielGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels,
                                                                Horloge horloge, PublicateurEvenements publicateur) {
        return new AviserParCourrielGestionnaire(canaux, courriels, horloge, publicateur);
    }

    @Bean
    LirePlafondCourrielsGestionnaire lirePlafondCourrielsGestionnaire(CanauxCourrielAvisRepository canaux) {
        return new LirePlafondCourrielsGestionnaire(canaux);
    }

    @Bean
    FixerPlafondCourrielsGestionnaire fixerPlafondCourrielsGestionnaire(CanauxCourrielAvisRepository canaux, PorteeUtilisateur portee,
                                                                        Horloge horloge) {
        return new FixerPlafondCourrielsGestionnaire(canaux, portee, horloge);
    }
}
