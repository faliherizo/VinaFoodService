package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AjouterPhotoConstatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConstaterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PurgerPhotosReceptionTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.SolderReliquatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LieuxReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LirePhotoConstatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerSubstitutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.Annuaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CommandesARecevoir;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.VisibiliteCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.validator.ConstatValidation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.proprietes.ProprietesPhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.stockage.adaptateur.StockagePhotosReceptionAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

/**
 * Assemblage de la réception complète (VF-91, ADR 0203) : constat avec lieu et substitut, solde du reliquat, photos de non-conformité
 * (stockage choisi par configuration, {@code vinafood.photos-reception.stockage}), lieux du site et substituts proposés.
 */
@Configuration
public class ConfigurationReceptionComplete {

    @Bean
    ConstatValidation.Catalogues cataloguesConstat(LieuxApprovisionnement lieux, OffresFournisseur offres, DenreesApprovisionnement denrees) {
        return new ConstatValidation.Catalogues(lieux, offres, denrees);
    }

    @Bean
    ConstaterArticleGestionnaire constaterArticleGestionnaire(AccesReceptions acces, ReferencesApprovisionnement references,
                                                              ConstatValidation.Catalogues catalogues, Horloge horloge) {
        return new ConstaterArticleGestionnaire(acces, new ConstatValidation(references, catalogues), horloge);
    }

    @Bean
    SolderReliquatGestionnaire solderReliquatGestionnaire(AccesReceptions acces, Horloge horloge) {
        return new SolderReliquatGestionnaire(acces, horloge);
    }

    @Bean
    CommandesARecevoir commandesARecevoir(CommandeLecture lecture, VisibiliteCommandes visibilite, Annuaire annuaire,
                                          PorteeUtilisateur portee) {
        return new CommandesARecevoir(lecture, visibilite, annuaire, portee);
    }

    @Bean
    LieuxReceptionGestionnaire lieuxReceptionGestionnaire(CommandesARecevoir commandes, LieuxApprovisionnement lieux) {
        return new LieuxReceptionGestionnaire(commandes, lieux);
    }

    @Bean
    ListerSubstitutsGestionnaire listerSubstitutsGestionnaire(CommandesARecevoir commandes, ReceptionLecture receptions,
                                                              DenreesSubstituables denrees, OffresFournisseur offres) {
        return new ListerSubstitutsGestionnaire(commandes, receptions, denrees, offres);
    }

    @Bean
    StockagePhotosReception stockagePhotosReception(ProprietesPhotosReception proprietes) {
        return new StockagePhotosReceptionAdaptateur(binaires(proprietes));
    }

    static StockageBinaires binaires(ProprietesPhotosReception proprietes) {
        return switch (proprietes.stockage()) {
            case FICHIERS -> new StockageBinairesFichiersAdaptateur(proprietes.repertoire());
            case OBJET -> new StockageBinairesObjetAdaptateur(clientS3(proprietes.objet()), proprietes.objet().seau());
        };
    }

    static S3Client clientS3(ProprietesPhotosReception.Objet objet) {
        S3ClientBuilder construction = S3Client.builder().region(Region.of(objet.region()))
                .httpClient(UrlConnectionHttpClient.create());
        objet.pointAccesDeclare().ifPresent(adresse -> construction.endpointOverride(adresse).forcePathStyle(true));
        return construction.build();
    }

    @Bean
    AjouterPhotoConstatGestionnaire.Photos photosConstat(PhotosReceptionRepository inscrites, StockagePhotosReception stockage) {
        return new AjouterPhotoConstatGestionnaire.Photos(inscrites, stockage);
    }

    @Bean
    AjouterPhotoConstatGestionnaire ajouterPhotoConstatGestionnaire(AccesReceptions acces, AjouterPhotoConstatGestionnaire.Photos photos,
                                                                    Horloge horloge, GenerateurIdentifiant identifiants) {
        return new AjouterPhotoConstatGestionnaire(acces, photos, new AjouterPhotoConstatGestionnaire.Services(horloge, identifiants));
    }

    @Bean
    LirePhotoConstatGestionnaire lirePhotoConstatGestionnaire(LireCommandeGestionnaire commandes, PhotosReceptionLecture photos,
                                                              StockagePhotosReception stockage) {
        return new LirePhotoConstatGestionnaire(commandes, photos, stockage);
    }

    @Bean
    PurgerPhotosReceptionTenantGestionnaire purgerPhotosReceptionTenantGestionnaire(StockagePhotosReception stockage) {
        return new PurgerPhotosReceptionTenantGestionnaire(stockage);
    }
}
