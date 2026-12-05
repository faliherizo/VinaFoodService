package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LirePhotoRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LirePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ContenuPhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

/**
 * Binaire d'une photographie, lu avec le jeton comme toute ressource du tenant (ADR 0117) : jamais d'adresse publique. Le binaire
 * d'une photographie ne change pas ; il se garde un jour dans le cache privé du navigateur.
 */
@RestController
public class ContenuPhotoController {

    static final Duration CONSERVATION = Duration.ofDays(1);

    private final ContexteLocataire contexte;
    private final LirePhotoGestionnaire lecture;

    public ContenuPhotoController(ContexteLocataire contexte, LirePhotoGestionnaire lecture) {
        this.contexte = contexte;
        this.lecture = lecture;
    }

    @GetMapping(PhotosRecetteController.PHOTO + "/contenu")
    @Operation(operationId = "lireContenuPhotoRecette", summary = "Binaire réencodé d'une photographie (image/jpeg ou image/png)")
    @ApiResponse(responseCode = "200", description = "Binaire de la photographie, en cache privé un jour",
            content = {@Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    public ResponseEntity<byte[]> lire(@PathVariable UUID id, @PathVariable UUID photoId) {
        ContenuPhotoVue contenu = lecture.traiter(new LirePhotoRequete(contexte.locataireId(),
                new ReferencePhoto(new RecetteId(id), new PhotoId(photoId)))).orElseThrow(PhotoIntrouvable::new);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contenu.typeMedia()))
                .cacheControl(CacheControl.maxAge(CONSERVATION).cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .header("X-Content-Type-Options", "nosniff").body(contenu.octets());
    }
}
