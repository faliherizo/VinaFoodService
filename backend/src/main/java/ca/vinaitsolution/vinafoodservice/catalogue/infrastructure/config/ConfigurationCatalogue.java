package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.AjouterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.CreerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirConversionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirValeursNutritivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.EditionDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.ModifierDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.FournisseursCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireReferencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.ListerDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennes;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennesSanteCanada;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.integration.adaptateur.RepriseDenreesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationCatalogue {

    /** Norme des valeurs quotidiennes (ADR 0104) : la canadienne, base nord-américaine de l'exigence EF-30. */
    @Bean
    PolitiqueValeursQuotidiennes politiqueValeursQuotidiennes() {
        return new PolitiqueValeursQuotidiennesSanteCanada();
    }

    @Bean
    EditionDenreeGestionnaire.Services servicesEditionDenree(DenreeRepository denrees, ReferencesCatalogue references,
                                                            PorteeCatalogue portee, Horloge horloge) {
        return new EditionDenreeGestionnaire.Services(denrees, references, portee, horloge);
    }

    /** Cible de la reprise des denrées (VF-29, ADR 0136), publiée au module integration. */
    @Bean
    CibleReprise repriseDenrees(ReferencesCatalogue references, RepertoireDenrees repertoire, CreerDenreeGestionnaire creation) {
        return new RepriseDenreesAdaptateur(references, repertoire, creation);
    }

    @Bean
    CreerDenreeGestionnaire creerDenreeGestionnaire(EditionDenreeGestionnaire.Services services, GenerateurIdentifiant generateur) {
        return new CreerDenreeGestionnaire(services, generateur);
    }

    @Bean
    ModifierDenreeGestionnaire modifierDenreeGestionnaire(EditionDenreeGestionnaire.Services services) {
        return new ModifierDenreeGestionnaire(services);
    }

    @Bean
    DefinirValeursNutritivesGestionnaire definirValeursNutritivesGestionnaire(EditionDenreeGestionnaire.Services services) {
        return new DefinirValeursNutritivesGestionnaire(services);
    }

    @Bean
    DefinirConversionsGestionnaire definirConversionsGestionnaire(EditionDenreeGestionnaire.Services services) {
        return new DefinirConversionsGestionnaire(services);
    }

    @Bean
    AjouterArticleGestionnaire ajouterArticleGestionnaire(EditionDenreeGestionnaire.Services services, GenerateurIdentifiant generateur,
                                                          FournisseursCatalogue fournisseurs) {
        return new AjouterArticleGestionnaire(services, generateur, fournisseurs);
    }

    @Bean
    RetirerArticleGestionnaire retirerArticleGestionnaire(EditionDenreeGestionnaire.Services services) {
        return new RetirerArticleGestionnaire(services);
    }

    @Bean
    RetirerDenreeGestionnaire retirerDenreeGestionnaire(EditionDenreeGestionnaire.Services services) {
        return new RetirerDenreeGestionnaire(services);
    }

    @Bean
    ListerDenreesGestionnaire listerDenreesGestionnaire(DenreeLecture lecture, PorteeCatalogue portee) {
        return new ListerDenreesGestionnaire(lecture, portee);
    }

    @Bean
    LireDenreeGestionnaire lireDenreeGestionnaire(DenreeLecture lecture, PorteeCatalogue portee, PolitiqueValeursQuotidiennes politique) {
        return new LireDenreeGestionnaire(lecture, portee, politique);
    }

    @Bean
    LireReferencesGestionnaire lireReferencesGestionnaire(ReferencesCatalogue references, FournisseursCatalogue fournisseurs,
                                                          PorteeCatalogue portee) {
        return new LireReferencesGestionnaire(references, fournisseurs, portee);
    }
}
