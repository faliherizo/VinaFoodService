package ca.vinaitsolution.vinafoodservice.recette.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.AjouterPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierTextePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.PurgerPhotosTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.RetirerPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LirePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerPhotosGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.PhotoValidation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.image.adaptateur.TraitementImageAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.proprietes.ProprietesPhotos;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur.StockagePhotosFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur.StockagePhotosObjetAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.transaction.adaptateur.ApresValidationAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

/**
 * Photographies de recette (VF-04b, ADR 0117) : le stockage est une donnée de configuration ({@code vinafood.photos.stockage}),
 * jamais une condition du code métier. Le client S3 prend ses justificatifs dans la chaîne par défaut d'AWS (rôle de la tâche en
 * exploitation) ; il n'est construit que si le stockage objet est retenu.
 */
@Configuration
public class ConfigurationPhotosRecette {

    @Bean
    StockagePhotos stockagePhotos(ProprietesPhotos proprietes) {
        return switch (proprietes.stockage()) {
            case FICHIERS -> new StockagePhotosFichiersAdaptateur(proprietes.repertoire());
            case OBJET -> new StockagePhotosObjetAdaptateur(clientS3(proprietes.objet()), proprietes.objet().seau());
        };
    }

    static S3Client clientS3(ProprietesPhotos.Objet objet) {
        S3ClientBuilder construction = S3Client.builder().region(Region.of(objet.region()))
                .httpClient(UrlConnectionHttpClient.create());
        objet.pointAccesDeclare().ifPresent(adresse -> construction.endpointOverride(adresse).forcePathStyle(true));
        return construction.build();
    }

    @Bean
    TraitementImage traitementImage(ProprietesPhotos proprietes) {
        return new TraitementImageAdaptateur(proprietes.traitement().simultanes(), proprietes.traitement().attente());
    }

    @Bean
    PhotoValidation photoValidation() {
        return new PhotoValidation();
    }

    @Bean
    AjouterPhotoGestionnaire ajouterPhotoGestionnaire(EditionRecetteGestionnaire.Services services, AjouterPhotoGestionnaire.Photos photos,
                                                      PhotoValidation validation) {
        return new AjouterPhotoGestionnaire(services, photos, validation);
    }

    @Bean
    AjouterPhotoGestionnaire.Photos photosAjout(AlbumPhotosRepository albums, StockagePhotos stockage, TraitementImage traitement,
                                                GenerateurIdentifiant generateur) {
        return new AjouterPhotoGestionnaire.Photos(albums, stockage, traitement, generateur);
    }

    @Bean
    ModifierTextePhotoGestionnaire modifierTextePhotoGestionnaire(EditionRecetteGestionnaire.Services services,
                                                                  AlbumPhotosRepository albums) {
        return new ModifierTextePhotoGestionnaire(services, albums);
    }

    @Bean
    RetirerPhotoGestionnaire retirerPhotoGestionnaire(EditionRecetteGestionnaire.Services services, AlbumPhotosRepository albums,
                                                      StockagePhotos stockage) {
        return new RetirerPhotoGestionnaire(services, albums, stockage, new ApresValidationAdaptateur());
    }

    @Bean
    PurgerPhotosTenantGestionnaire purgerPhotosTenantGestionnaire(StockagePhotos stockage) {
        return new PurgerPhotosTenantGestionnaire(stockage);
    }

    @Bean
    ListerPhotosGestionnaire listerPhotosGestionnaire(PhotosLecture lecture, PorteeRecette portee) {
        return new ListerPhotosGestionnaire(lecture, portee);
    }

    @Bean
    LirePhotoGestionnaire lirePhotoGestionnaire(PhotosLecture lecture, StockagePhotos stockage, PorteeRecette portee) {
        return new LirePhotoGestionnaire(lecture, stockage, portee);
    }
}
