package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PeriodesCloses;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.CalendrierOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.adaptateur.RepriseInventaireAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cible de la reprise de l'inventaire d'ouverture (VF-49, ADR 0136), publiée au module integration. */
@Configuration
public class ConfigurationRepriseInventaire {

    @Bean
    ControleOuverture.Sources sourcesRepriseInventaire(ContexteInventaire contexte, LieuxInventaire lieux,
                                                       ReferencesInventaire references, DenreesInventaire denrees) {
        return new ControleOuverture.Sources(contexte, lieux, references, denrees);
    }

    @Bean
    CalendrierOuverture calendrierOuverture(PeriodesCloses periodes, Horloge horloge) {
        return new CalendrierOuverture(periodes, horloge);
    }

    @Bean
    CibleReprise repriseInventaire(ControleOuverture.Sources sources, MouvementRepository mouvements,
                                   EnregistrerMouvementGestionnaire entrees, CalendrierOuverture calendrier) {
        return new RepriseInventaireAdaptateur(sources, mouvements, entrees, calendrier);
    }
}
