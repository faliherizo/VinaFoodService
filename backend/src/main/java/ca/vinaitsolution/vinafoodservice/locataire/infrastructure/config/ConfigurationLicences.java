package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesPlateformeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relevés des licences (ENF-16, ADR 0114) : relevé quotidien, lectures du tenant et de la console de la plateforme. */
@Configuration
public class ConfigurationLicences {

    @Bean
    ReleverLicencesGestionnaire.Mesures mesuresLicences(LicencesActives licences, DenombrementSites sites) {
        return new ReleverLicencesGestionnaire.Mesures(licences, sites);
    }

    @Bean
    ReleverLicencesGestionnaire releverLicencesGestionnaire(LocataireLecture registre, ReleverLicencesGestionnaire.Mesures mesures,
                                                            ReleveLicencesRepository releves, Horloge horloge) {
        return new ReleverLicencesGestionnaire(registre, mesures, releves, horloge);
    }

    @Bean
    ListerRelevesLicencesGestionnaire listerRelevesLicencesGestionnaire(ReleveLicencesLecture lecture) {
        return new ListerRelevesLicencesGestionnaire(lecture);
    }

    @Bean
    ListerRelevesLicencesPlateformeGestionnaire listerRelevesLicencesPlateformeGestionnaire(LocataireLecture registre,
                                                                                            ReleveLicencesLecture lecture) {
        return new ListerRelevesLicencesPlateformeGestionnaire(registre, lecture);
    }
}
