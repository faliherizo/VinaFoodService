package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ExporterTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ProduireArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ArchiveTenant;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.gestionnaire.ListerExportsGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.dialecte.postgresql.adaptateur.ArchiveTenantZipPostgresqlAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class ConfigurationPortabilite {

    @Bean
    ArchiveTenantZipPostgresqlAdaptateur.Dependances dependancesArchive(PorteeLocataire portee, Horloge horloge, JsonMapper json) {
        return new ArchiveTenantZipPostgresqlAdaptateur.Dependances(portee, horloge, json);
    }

    @Bean
    ExporterTenantGestionnaire exporterTenantGestionnaire(RegistreExportsRepository registre, GenerateurIdentifiant generateur, Horloge horloge) {
        return new ExporterTenantGestionnaire(registre, generateur, horloge);
    }

    @Bean
    ProduireArchiveGestionnaire produireArchiveGestionnaire(ArchiveTenant archive) {
        return new ProduireArchiveGestionnaire(archive);
    }

    @Bean
    ListerExportsGestionnaire listerExportsGestionnaire(ExportLecture lecture) {
        return new ListerExportsGestionnaire(lecture);
    }
}
