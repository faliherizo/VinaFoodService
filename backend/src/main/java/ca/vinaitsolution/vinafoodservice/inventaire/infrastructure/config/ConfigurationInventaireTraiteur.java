package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CompositionsInventaire;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Abonnement de l'inventaire au service de traiteur (VF-30, ADR 0145) : sortie des demandes servies. */
@Configuration
public class ConfigurationInventaireTraiteur {

    @Bean
    ConsignerTraiteurGestionnaire consignerTraiteurGestionnaire(EnregistrerMouvementGestionnaire enregistrement,
                                                                CompositionsInventaire compositions) {
        return new ConsignerTraiteurGestionnaire(enregistrement, compositions);
    }
}
