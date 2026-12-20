package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.AppliquerLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ValiderLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.RenduReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ExporterRapportLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLignesLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLotsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerTypesRepriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.transaction.adaptateur.UniteDeTravailRepriseAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Assemblage de la reprise des données (VF-29) : les cibles de reprise sont les implémentations que les modules publient (catalogue,
 * tarification, recette) ; integration n'en nomme aucune (ADR 0136).
 */
@Configuration
public class ConfigurationIntegration {

    @Bean
    CiblesReprise ciblesReprise(List<CibleReprise> cibles) {
        return new CiblesReprise(cibles);
    }

    @Bean
    PorteeReprise porteeReprise(PorteeUtilisateur portee) {
        return new PorteeReprise(portee);
    }

    @Bean
    UniteDeTravailReprise uniteDeTravailReprise(TransactionTemplate transaction) {
        return new UniteDeTravailRepriseAdaptateur(transaction);
    }

    @Bean
    ValiderLotGestionnaire.Outils outilsValidationReprise(LotRepriseRepository lots, GenerateurIdentifiant generateur, Horloge horloge,
                                                         UniteDeTravailReprise transaction) {
        return new ValiderLotGestionnaire.Outils(lots, generateur, horloge, transaction);
    }

    @Bean
    ValiderLotGestionnaire validerLotGestionnaire(CiblesReprise cibles, PorteeReprise portee, ValiderLotGestionnaire.Outils outils) {
        return new ValiderLotGestionnaire(cibles, portee, outils);
    }

    @Bean
    AppliquerLotGestionnaire.Services servicesApplicationReprise(LotRepriseRepository lots, UniteDeTravailReprise transaction,
                                                                 Horloge horloge) {
        return new AppliquerLotGestionnaire.Services(lots, transaction, horloge);
    }

    @Bean
    AppliquerLotGestionnaire appliquerLotGestionnaire(CiblesReprise cibles, PorteeReprise portee, AppliquerLotGestionnaire.Services services) {
        return new AppliquerLotGestionnaire(cibles, portee, services);
    }

    @Bean
    ListerTypesRepriseGestionnaire listerTypesRepriseGestionnaire(CiblesReprise cibles, PorteeReprise portee) {
        return new ListerTypesRepriseGestionnaire(cibles, portee);
    }

    @Bean
    LireGabaritGestionnaire lireGabaritGestionnaire(CiblesReprise cibles, RenduReprise rendu, PorteeReprise portee) {
        return new LireGabaritGestionnaire(cibles, rendu, portee);
    }

    @Bean
    ListerLotsGestionnaire listerLotsGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        return new ListerLotsGestionnaire(lecture, portee);
    }

    @Bean
    LireLotGestionnaire lireLotGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        return new LireLotGestionnaire(lecture, portee);
    }

    @Bean
    ListerLignesLotGestionnaire listerLignesLotGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        return new ListerLignesLotGestionnaire(lecture, portee);
    }

    @Bean
    ExporterRapportLotGestionnaire exporterRapportLotGestionnaire(LotRepriseLecture lecture, RenduReprise rendu, CiblesReprise cibles,
                                                                  PorteeReprise portee) {
        return new ExporterRapportLotGestionnaire(lecture, rendu, cibles, portee);
    }
}
