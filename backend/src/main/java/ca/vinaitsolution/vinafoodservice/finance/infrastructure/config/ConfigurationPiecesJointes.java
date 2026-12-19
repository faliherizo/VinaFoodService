package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.JoindrePieceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PurgerPiecesJointesTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StockagePiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LirePieceJointeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerPiecesJointesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesJointesDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PiecesJointesRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes.ProprietesPiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.stockage.adaptateur.StockagePiecesJointesAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

/**
 * Pièces jointes des demandes (VF-41, ADR 0169) : le stockage est une donnée de configuration ({@code vinafood.pieces-jointes.stockage}),
 * jamais une condition du code métier. Le client S3 prend ses justificatifs dans la chaîne par défaut d'AWS ; il n'est construit que
 * si le stockage objet est retenu.
 */
@Configuration
public class ConfigurationPiecesJointes {

    @Bean
    StockagePiecesJointes stockagePiecesJointes(ProprietesPiecesJointes proprietes) {
        return new StockagePiecesJointesAdaptateur(binaires(proprietes));
    }

    static StockageBinaires binaires(ProprietesPiecesJointes proprietes) {
        return switch (proprietes.stockage()) {
            case FICHIERS -> new StockageBinairesFichiersAdaptateur(proprietes.repertoire());
            case OBJET -> new StockageBinairesObjetAdaptateur(clientS3(proprietes.objet()), proprietes.objet().seau());
        };
    }

    static S3Client clientS3(ProprietesPiecesJointes.Objet objet) {
        S3ClientBuilder construction = S3Client.builder().region(Region.of(objet.region()))
                .httpClient(UrlConnectionHttpClient.create());
        objet.pointAccesDeclare().ifPresent(adresse -> construction.endpointOverride(adresse).forcePathStyle(true));
        return construction.build();
    }

    @Bean
    PiecesJointesDemandes.Services servicesPiecesJointes(PorteeControle portee, Horloge horloge, GenerateurIdentifiant identifiants) {
        return new PiecesJointesDemandes.Services(portee, horloge, identifiants);
    }

    @Bean
    PiecesJointesDemandes piecesJointesDemandes(ControlePrixLecture demandes, PiecesJointesRepository pieces, StockagePiecesJointes stockage,
                                                PiecesJointesDemandes.Services services) {
        return new PiecesJointesDemandes(demandes, pieces, stockage, services);
    }

    @Bean
    JoindrePieceGestionnaire joindrePieceGestionnaire(PiecesJointesDemandes contexte) {
        return new JoindrePieceGestionnaire(contexte);
    }

    @Bean
    ListerPiecesJointesGestionnaire listerPiecesJointesGestionnaire(PiecesJointesDemandes contexte) {
        return new ListerPiecesJointesGestionnaire(contexte);
    }

    @Bean
    LirePieceJointeGestionnaire lirePieceJointeGestionnaire(PiecesJointesDemandes contexte) {
        return new LirePieceJointeGestionnaire(contexte);
    }

    @Bean
    PurgerPiecesJointesTenantGestionnaire purgerPiecesJointesTenantGestionnaire(StockagePiecesJointes stockage) {
        return new PurgerPiecesJointesTenantGestionnaire(stockage);
    }
}
