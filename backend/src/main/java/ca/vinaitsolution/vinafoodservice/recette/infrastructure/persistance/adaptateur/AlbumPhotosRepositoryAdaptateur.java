package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.PhotoRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.PhotoRecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.sql.PhotoSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Photographies sur PostgreSQL (RLS forcée) : lecture par le dépôt, écritures natives conditionnelles. Un ajout dont le rang est
 * déjà pris, ou un texte écrit sur une version dépassée, n'écrit aucune ligne et devient une modification concurrente (409).
 */
@Repository
public class AlbumPhotosRepositoryAdaptateur implements AlbumPhotosRepository, PhotosLecture {

    private final PhotoRecetteDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AlbumPhotosRepositoryAdaptateur(PhotoRecetteDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public AlbumPhotos album(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        return new AlbumPhotos(locataire, recette, lignes(locataire, recette).stream().map(AlbumPhotosRepositoryAdaptateur::photo).toList());
    }

    @Override
    @Transactional
    public void ajouter(PhotoRecette photo) {
        portee.appliquer(photo.locataire());
        Revision revision = photo.revision();
        int ecrites = entites.createNativeQuery(PhotoSql.INSERTION).setParameter("locataire", photo.locataire().valeur())
                .setParameter("id", photo.id().valeur()).setParameter("recette", photo.recette().valeur())
                .setParameter("rang", photo.rang().valeur()).setParameter("texte", photo.texte().valeur())
                .setParameter("type", photo.image().format().typeMedia())
                .setParameter("largeur", photo.image().dimensions().largeur())
                .setParameter("hauteur", photo.image().dimensions().hauteur()).setParameter("octets", photo.image().octets())
                .setParameter("version", revision.version().numero()).setParameter("par", sujet(revision))
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            throw revision.concurrente();
        }
    }

    @Override
    @Transactional
    public void mettreAJour(PhotoRecette photo, VersionAgregat versionLue) {
        portee.appliquer(photo.locataire());
        Revision revision = photo.revision();
        int ecrites = entites.createNativeQuery(PhotoSql.MISE_A_JOUR_TEXTE).setParameter("texte", photo.texte().valeur())
                .setParameter("version", revision.version().numero()).setParameter("par", sujet(revision))
                .setParameter("le", revision.le()).setParameter("locataire", photo.locataire().valeur())
                .setParameter("id", photo.id().valeur()).setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw depot.findByLocataireIdAndRecetteIdAndId(photo.locataire().valeur(), photo.recette().valeur(), photo.id().valeur())
                    .map(ligne -> photo(ligne).revision()).orElse(revision).concurrente();
        }
    }

    @Override
    @Transactional
    public void retirer(PhotoRecette photo) {
        portee.appliquer(photo.locataire());
        entites.createNativeQuery(PhotoSql.RETRAIT).setParameter("locataire", photo.locataire().valeur())
                .setParameter("id", photo.id().valeur()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<List<PhotoVue>> photos(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        boolean existe = (Boolean) entites.createNativeQuery(PhotoSql.RECETTE_EXISTE).setParameter("locataire", locataire.valeur())
                .setParameter("recette", recette.valeur()).getSingleResult();
        return existe ? Optional.of(lignes(locataire, recette).stream().map(AlbumPhotosRepositoryAdaptateur::vue).toList())
                : Optional.empty();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PhotoVue> photo(LocataireId locataire, ReferencePhoto photo) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndRecetteIdAndId(locataire.valeur(), photo.recette().valeur(), photo.photo().valeur())
                .map(AlbumPhotosRepositoryAdaptateur::vue);
    }

    private List<PhotoRecetteJpa> lignes(LocataireId locataire, RecetteId recette) {
        return depot.findByLocataireIdAndRecetteIdOrderByRang(locataire.valeur(), recette.valeur());
    }

    private static String sujet(Revision revision) {
        return revision.auteur().map(Acteur::sujet).orElseThrow();
    }

    static PhotoRecette photo(PhotoRecetteJpa ligne) {
        return new PhotoRecette(new LocataireId(ligne.locataireId()), new PhotoId(ligne.id()), new RecetteId(ligne.recetteId()),
                new PhotoRecette.Rang(ligne.rang()), new TexteRemplacement(ligne.texteRemplacement()),
                new PhotoRecette.Image(FormatImage.duTypeMedia(ligne.typeMedia()).orElseThrow(),
                        new DimensionsImage(ligne.largeur(), ligne.hauteur()), ligne.octets()),
                new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }

    static PhotoVue vue(PhotoRecetteJpa ligne) {
        return new PhotoVue(ligne.id(), ligne.rang(), ligne.texteRemplacement(), ligne.typeMedia(),
                new PhotoVue.Dimensions(ligne.largeur(), ligne.hauteur()), ligne.octets(), ligne.version());
    }
}
