package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.mappeur.PhotoMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Photographies en mémoire, avec les mêmes refus que PostgreSQL : rang déjà pris, version dépassée, recette inconnue. */
public class AlbumPhotosMemoire implements AlbumPhotosRepository, PhotosLecture {

    private final List<PhotoRecette> photos = new ArrayList<>();
    private final Set<Recette> recettes = new HashSet<>();

    private record Recette(LocataireId locataire, RecetteId recette) {
    }

    /** Recette connue du tenant (en base, la clé étrangère l'exige). */
    public void connaitre(LocataireId locataire, RecetteId recette) {
        recettes.add(new Recette(locataire, recette));
    }

    @Override
    public AlbumPhotos album(LocataireId locataire, RecetteId recette) {
        return new AlbumPhotos(locataire, recette, de(locataire, recette));
    }

    @Override
    public void ajouter(PhotoRecette photo) {
        if (de(photo.locataire(), photo.recette()).stream().anyMatch(autre -> autre.rang().equals(photo.rang()))) {
            throw photo.revision().concurrente();
        }
        photos.add(photo);
    }

    @Override
    public void mettreAJour(PhotoRecette photo, VersionAgregat versionLue) {
        PhotoRecette courante = photos.stream().filter(autre -> memes(autre, photo)).findFirst().orElseThrow(() -> photo.revision()
                .concurrente());
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        photos.remove(courante);
        photos.add(photo);
    }

    @Override
    public void retirer(PhotoRecette photo) {
        photos.removeIf(autre -> memes(autre, photo));
    }

    @Override
    public Optional<List<PhotoVue>> photos(LocataireId locataire, RecetteId recette) {
        if (!recettes.contains(new Recette(locataire, recette))) {
            return Optional.empty();
        }
        return Optional.of(de(locataire, recette).stream().map(PhotoMappeur::vue).toList());
    }

    @Override
    public Optional<PhotoVue> photo(LocataireId locataire, ReferencePhoto photo) {
        return de(locataire, photo.recette()).stream().filter(autre -> autre.id().equals(photo.photo())).findFirst()
                .map(PhotoMappeur::vue);
    }

    private List<PhotoRecette> de(LocataireId locataire, RecetteId recette) {
        return photos.stream().filter(photo -> photo.locataire().equals(locataire) && photo.recette().equals(recette))
                .sorted(Comparator.comparingInt(photo -> photo.rang().valeur())).toList();
    }

    private static boolean memes(PhotoRecette une, PhotoRecette autre) {
        return une.locataire().equals(autre.locataire()) && une.id().equals(autre.id());
    }
}
