package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureTransferts;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur.TransfertsInventaireAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemblage des jambes de transferts intersites publiées par l'inventaire (VF-23, ADR 0134), à côté de celui du module. */
@Configuration
public class ConfigurationTransfertsInventaire {

    @Bean
    EcritureTransferts ecritureTransferts(DenreesInventaire denrees, EnvironnementEcriture environnementEcritureInventaire) {
        return new EcritureTransferts(denrees, environnementEcritureInventaire);
    }

    @Bean
    TransfertsInventaire transfertsInventaire(MouvementsLecture mouvements, LotsLecture lots, EcritureTransferts ecriture) {
        return new TransfertsInventaireAdaptateur(new TransfertsInventaireAdaptateur.Lectures(mouvements, lots), ecriture);
    }
}
