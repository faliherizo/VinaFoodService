package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.UUID;

class AlbumPhotosMemoireTest implements AlbumPhotosRepositoryContrat {

    private final AlbumPhotosMemoire memoire = new AlbumPhotosMemoire();

    @Override
    public AlbumPhotosRepository albums() {
        return memoire;
    }

    @Override
    public PhotosLecture lecture() {
        return memoire;
    }

    @Override
    public RecetteId recetteExistante(LocataireId locataire) {
        RecetteId recette = new RecetteId(UUID.randomUUID());
        memoire.connaitre(locataire, recette);
        return recette;
    }
}
