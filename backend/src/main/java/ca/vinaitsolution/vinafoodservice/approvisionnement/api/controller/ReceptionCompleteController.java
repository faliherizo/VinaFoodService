package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LieuxReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.PhotoJointeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SubstitutsReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ReceptionMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AjouterPhotoConstatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AjouterPhotoConstatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LieuxReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LirePhotoConstatRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerSubstitutsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LieuxReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LirePhotoConstatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerSubstitutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ContenuPhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.AdmissionPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;

/**
 * Réception complète (VF-91, EF-39, EF-41 ; ADR 0203) : photo de la non-conformité d'un article (binaire brut JPEG ou PNG, lu jusqu'à
 * la taille admise plus un octet) et son contenu, lieux de stockage du site et articles du fournisseur à substituer, offerts au constat.
 */
@RestController
public class ReceptionCompleteController {

    static final String PHOTOS = ReceptionCommandeController.RECEPTION + "/lignes/{denreeId}/photos";
    static final String CONTENU = ReceptionCommandeController.RECEPTION + "/photos/{photoId}/contenu";
    static final int OCTETS_LUS = AdmissionPhoto.TAILLE_MAXIMALE + 1;
    static final Duration CONSERVATION = Duration.ofDays(1);

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final Gestionnaires gestionnaires;

    /** Gestionnaires des photos, des lieux et des substituts (composant, l'assemblage du module ne connaissant pas l'API). */
    @Component
    public record Gestionnaires(AjouterPhotoConstatGestionnaire ajout, LirePhotoConstatGestionnaire contenu, LieuxReceptionGestionnaire lieux,
                                ListerSubstitutsGestionnaire substituts) {
    }

    public ReceptionCompleteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, Gestionnaires gestionnaires) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.gestionnaires = gestionnaires;
    }

    @PostMapping(path = PHOTOS, consumes = {MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE})
    @Operation(operationId = "joindrePhotoConstat", summary = "Joint la photo de la non-conformité d'un article (JPEG ou PNG, au plus "
            + "5 Mio, type lu dans les octets, métadonnées retirées ; 3 par article)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, description = "Binaire brut de la photo, au plus 5 Mio",
            content = {@Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "201", description = "Photo jointe",
            headers = @Header(name = "Location", description = "Adresse du contenu de la photo", schema = @Schema(type = "string")),
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = PhotoJointeReponse.class)))
    public ResponseEntity<PhotoJointeReponse> joindre(@PathVariable UUID id, @PathVariable UUID denreeId, InputStream corps)
            throws IOException {
        UUID photo = gestionnaires.ajout().traiter(new AjouterPhotoConstatCommande(
                new AjouterPhotoConstatCommande.Article(contexte.locataireId(), new CommandeId(id), new DenreeId(denreeId)),
                corps.readNBytes(OCTETS_LUS), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CONTENU.replace("{id}", id.toString()).replace("{photoId}", photo.toString())))
                .body(new PhotoJointeReponse(photo));
    }

    @GetMapping(CONTENU)
    @Operation(operationId = "lireContenuPhotoConstat", summary = "Binaire d'une photo de non-conformité (image/jpeg ou image/png)")
    @ApiResponse(responseCode = "200", description = "Binaire de la photo, en cache privé un jour",
            content = {@Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    public ResponseEntity<byte[]> contenu(@PathVariable UUID id, @PathVariable UUID photoId) {
        ContenuPhotoVue contenu = gestionnaires.contenu().traiter(new LirePhotoConstatRequete(contexte.locataireId(), new CommandeId(id),
                new PhotoId(photoId))).orElseThrow(PhotoIntrouvable::new);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contenu.typeMedia()))
                .cacheControl(CacheControl.maxAge(CONSERVATION).cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .header("X-Content-Type-Options", "nosniff").body(contenu.octets());
    }

    @GetMapping(ReceptionCommandeController.RECEPTION + "/lieux")
    @ReferentielBorne
    @Operation(operationId = "lieuxReception", summary = "Lieux de stockage du site de la commande, offerts au constat (VF-91)")
    public LieuxReceptionReponse lieux(@PathVariable UUID id) {
        return ReceptionMappeur.lieux(gestionnaires.lieux().traiter(new LieuxReceptionRequete(contexte.locataireId(), new CommandeId(id))));
    }

    @GetMapping(ReceptionCommandeController.RECEPTION + "/substituts")
    @ReferentielBorne
    @Operation(operationId = "substitutsReception", summary = "Articles du fournisseur de la commande dont la denrée correspond au texte, "
            + "avec leur prix convenu au jour de la livraison (VF-91 ; 2 caractères au moins)")
    public SubstitutsReceptionReponse substituts(@PathVariable UUID id, @RequestParam(required = false) String recherche) {
        return ReceptionMappeur.substituts(gestionnaires.substituts().traiter(new ListerSubstitutsRequete(contexte.locataireId(),
                new CommandeId(id), recherche)));
    }
}
