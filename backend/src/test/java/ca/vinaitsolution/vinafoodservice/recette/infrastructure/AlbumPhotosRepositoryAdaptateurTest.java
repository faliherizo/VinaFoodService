package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.AlbumPhotosRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat de l'album contre PostgreSQL, et ce que seule la base garantit : dimensions bornées, type admis, RLS. */
class AlbumPhotosRepositoryAdaptateurTest extends IntegrationPostgres implements AlbumPhotosRepositoryContrat {

    @Autowired
    private AlbumPhotosRepository albums;

    @Autowired
    private PhotosLecture lecture;

    @Autowired
    private RecetteRepository recettes;

    @Override
    public AlbumPhotosRepository albums() {
        return albums;
    }

    @Override
    public PhotosLecture lecture() {
        return lecture;
    }

    @Override
    public RecetteId recetteExistante(LocataireId locataire) {
        Recette recette = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), "Pâté chinois");
        recettes.ajouter(recette);
        return recette.id();
    }

    @ParameterizedTest
    @CsvSource({"image/gif, 800, photo_type_ck", "image/png, 4096, photo_dimensions_ck"})
    void doitRefuserCeQueLeReencodageNeProduitJamais(String typeMedia, int largeur, String contrainte) {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("INSERT INTO recette.photo (locataire_id, id, recette_id, rang, texte_remplacement, "
                + "type_media, largeur, hauteur, octets, version, ajoutee_par, ajoutee_le, modifie_par, modifie_le) VALUES (:l, "
                + "gen_random_uuid(), :r, 1, 'x', :t, :w, 10, 1, 0, 'a', now(), 'a', now())").param("l", locataire.valeur())
                .param("r", recette.valeur()).param("t", typeMedia).param("w", largeur).update()).hasMessageContaining(contrainte);
    }
}
