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
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.RecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.PhotoRecetteJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Photographies du tenant (RLS forcée) : écritures conditionnelles en HQL (ADR 0189). Un ajout dont le rang est
 * déjà pris, ou un texte écrit sur une version dépassée, n'écrit aucune ligne et devient une modification concurrente (409).
 */
@Repository
public class AlbumPhotosRepositoryAdaptateur implements AlbumPhotosRepository, PhotosLecture {

    private final PhotoRecetteDepot depot;
    private final RecetteDepot recettes;
    private final PorteeLocataire portee;

    public AlbumPhotosRepositoryAdaptateur(PhotoRecetteDepot depot, RecetteDepot recettes, PorteeLocataire portee) {
        this.depot = depot;
        this.recettes = recettes;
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
        if (depot.inserer(enregistrement(photo)) == 0) {
            throw photo.revision().concurrente();
        }
    }

    @Override
    @Transactional
    public void mettreAJour(PhotoRecette photo, VersionAgregat versionLue) {
        portee.appliquer(photo.locataire());
        if (depot.modifierTexte(enregistrement(photo), versionLue.numero()) == 0) {
            throw depot.findByLocataireIdAndRecetteIdAndId(photo.locataire().valeur(), photo.recette().valeur(), photo.id().valeur())
                    .map(ligne -> photo(ligne).revision()).orElse(photo.revision()).concurrente();
        }
    }

    @Override
    @Transactional
    public void retirer(PhotoRecette photo) {
        portee.appliquer(photo.locataire());
        depot.retirer(photo.locataire().valeur(), photo.id().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<List<PhotoVue>> photos(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        boolean existe = recettes.existsByLocataireIdAndId(locataire.valeur(), recette.valeur());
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

    private static PhotoRecetteJpa enregistrement(PhotoRecette photo) {
        PhotoRecette.Image image = photo.image();
        Revision revision = photo.revision();
        return new PhotoRecetteJpa(new PhotoRecetteJpa.Cle(photo.locataire().valeur(), photo.id().valeur()),
                new PhotoRecetteJpa.Legende(photo.recette().valeur(), photo.rang().valeur(), photo.texte().valeur()),
                new PhotoRecetteJpa.Image(image.format().typeMedia(), image.dimensions().largeur(), image.dimensions().hauteur(),
                        image.octets()),
                new PhotoRecetteJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(),
                        revision.le()));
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
