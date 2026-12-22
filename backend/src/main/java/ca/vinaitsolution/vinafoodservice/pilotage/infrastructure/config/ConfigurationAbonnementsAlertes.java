package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.MarquerAvisLuGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerAbonnementsRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerMesAbonnementsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireAbonnementsRolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMesAbonnementsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.MesAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage des abonnements et des avis d'alertes (VF-50, ADR 0178) ; compteur des avis non lus (VF-56, ADR 0184). */
@Configuration
public class ConfigurationAbonnementsAlertes {

    @Bean
    RemplacerAbonnementsRoleGestionnaire.References referencesAbonnements(AbonnesAlertesPilotage abonnes, SitesPilotage sites) {
        return new RemplacerAbonnementsRoleGestionnaire.References(abonnes, sites);
    }

    @Bean
    LireMesAbonnementsGestionnaire lireMesAbonnementsGestionnaire(CalculAlertes calcul, AbonnementsAlertesRepository abonnements) {
        return new LireMesAbonnementsGestionnaire(calcul, abonnements);
    }

    @Bean
    RemplacerMesAbonnementsGestionnaire remplacerMesAbonnementsGestionnaire(CalculAlertes calcul, AbonnementsAlertesRepository abonnements,
                                                                            Horloge horloge) {
        return new RemplacerMesAbonnementsGestionnaire(calcul, abonnements, horloge);
    }

    @Bean
    LireAbonnementsRolesGestionnaire lireAbonnementsRolesGestionnaire(RemplacerAbonnementsRoleGestionnaire.References references,
                                                                      AbonnementsAlertesRepository abonnements) {
        return new LireAbonnementsRolesGestionnaire(references, abonnements);
    }

    @Bean
    RemplacerAbonnementsRoleGestionnaire remplacerAbonnementsRoleGestionnaire(RemplacerAbonnementsRoleGestionnaire.References references,
                                                                              AbonnementsAlertesRepository abonnements,
                                                                              PorteeUtilisateur portee, Horloge horloge) {
        return new RemplacerAbonnementsRoleGestionnaire(references, abonnements, portee, horloge);
    }

    @Bean
    MesAvisGestionnaire mesAvisGestionnaire(AvisAlertesLecture avis, SitesPilotage sites) {
        return new MesAvisGestionnaire(avis, sites);
    }

    @Bean
    AvisNonLusGestionnaire avisNonLusGestionnaire(AvisAlertesLecture avis) {
        return new AvisNonLusGestionnaire(avis);
    }

    @Bean
    MarquerAvisLuGestionnaire marquerAvisLuGestionnaire(AvisAlertesRepository avis, Horloge horloge, PublicateurEvenements publicateur) {
        return new MarquerAvisLuGestionnaire(avis, horloge, publicateur);
    }

    @Bean
    EmettreAvisAlertesGestionnaire emettreAvisAlertesGestionnaire(AbonnementsAlertesRepository abonnements, AbonnesAlertesPilotage abonnes,
                                                                  EmettreAvisAlertesGestionnaire.Calcul calcul,
                                                                  EmettreAvisAlertesGestionnaire.Emission emission) {
        return new EmettreAvisAlertesGestionnaire(abonnements, abonnes, calcul, emission);
    }

    @Bean
    EmettreAvisAlertesGestionnaire.Calcul calculAvisAlertes(CalculAlertes calcul, LectureUniquePilotage lecture) {
        return new EmettreAvisAlertesGestionnaire.Calcul(calcul, lecture);
    }

    @Bean
    EmettreAvisAlertesGestionnaire.Emission emissionAvisAlertes(AvisAlertesLecture lecture, AvisAlertesRepository avis,
                                                                 EmettreAvisAlertesGestionnaire.Services services) {
        return new EmettreAvisAlertesGestionnaire.Emission(lecture, avis, services);
    }

    @Bean
    EmettreAvisAlertesGestionnaire.Services servicesEmissionAvisAlertes(GenerateurIdentifiant identifiants, Horloge horloge,
                                                                         PublicateurEvenements publicateur) {
        return new EmettreAvisAlertesGestionnaire.Services(identifiants, horloge, publicateur);
    }
}
