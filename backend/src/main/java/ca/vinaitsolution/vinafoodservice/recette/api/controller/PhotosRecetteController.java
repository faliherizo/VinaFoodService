package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.PhotoReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.PhotosMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.AjouterPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.AjouterPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerPhotosRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerPhotosGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuDepose;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Album des photographies d'une recette (EF-07, ADR 0117) : liste par rang et ajout d'un binaire brut JPEG ou PNG. Le corps n'est
 * lu que jusqu'à la taille admise plus un octet : un fichier plus gros est refusé sans être chargé en mémoire.
 */
@RestController
public class PhotosRecetteController {

    static final String PHOTOS = RecettesController.RECETTE + "/photos";
    static final String PHOTO = PHOTOS + "/{photoId}";
    static final int OCTETS_LUS = ContenuDepose.TAILLE_MAXIMALE + 1;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerPhotosGestionnaire liste;
    private final AjouterPhotoGestionnaire ajout;

    public PhotosRecetteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerPhotosGestionnaire liste,
                                   AjouterPhotoGestionnaire ajout) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.ajout = ajout;
    }

    @GetMapping(PHOTOS)
    @ReferentielBorne
    @Operation(operationId = "listerPhotosRecette", summary = "Photographies d'une recette par rang, au plus 10 (EF-07)")
    public List<PhotoReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerPhotosRequete(contexte.locataireId(), new RecetteId(id))).stream().map(PhotosMappeur::reponse)
                .toList();
    }

    @PostMapping(path = PHOTOS, consumes = {MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE})
    @Operation(operationId = "ajouterPhotoRecette", summary = "Ajoute une photographie (JPEG ou PNG, au plus 5 Mio, type lu dans les "
            + "octets) avec son texte de remplacement ; l'image est réencodée sans métadonnées, réduite à 2 048 px (EF-07, ADR 0117)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, description = "Binaire brut de l'image, au plus 5 Mio",
            content = {@Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "201", description = "Photographie ajoutée au rang suivant",
            headers = @Header(name = "Location", description = "Adresse de la photographie", schema = @Schema(type = "string")),
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = PhotoReponse.class)))
    public ResponseEntity<PhotoReponse> ajouter(@PathVariable UUID id, @RequestParam(required = false) String texteRemplacement,
                                                InputStream corps) throws IOException {
        PhotoReponse ajoutee = PhotosMappeur.reponse(ajout.traiter(new AjouterPhotoCommande(contexte.locataireId(), new RecetteId(id),
                Optional.ofNullable(texteRemplacement), corps.readNBytes(OCTETS_LUS), utilisateur.acteur())));
        return ResponseEntity.created(URI.create(PHOTOS.replace("{id}", id.toString()) + "/" + ajoutee.id())).body(ajoutee);
    }
}
