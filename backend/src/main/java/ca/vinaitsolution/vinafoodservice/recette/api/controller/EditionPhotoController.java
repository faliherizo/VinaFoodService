package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.TextePhotoDemande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierTextePhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.RetirerPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierTextePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.RetirerPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Texte de remplacement (sous {@code If-Match}) et retrait d'une photographie de recette (EF-07). */
@RestController
public class EditionPhotoController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierTextePhotoGestionnaire modification;
    private final RetirerPhotoGestionnaire retrait;

    public EditionPhotoController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ModifierTextePhotoGestionnaire modification,
                                  RetirerPhotoGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
        this.retrait = retrait;
    }

    @PutMapping(PhotosRecetteController.PHOTO)
    @Operation(operationId = "modifierTextePhotoRecette", summary = "Texte de remplacement d'une photographie, sur la version lue")
    public ResponseEntity<Void> modifierTexte(@PathVariable UUID id, @PathVariable UUID photoId,
                                              @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                      description = EditionRecetteController.VERSION_LUE)
                                              // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                              @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                              @RequestBody TextePhotoDemande demande) {
        VersionAgregat version = modification.traiter(new ModifierTextePhotoCommande(contexte.locataireId(), new RecetteId(id),
                new PhotoId(photoId), Optional.ofNullable(demande.texteRemplacement()),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(version)).build();
    }

    @DeleteMapping(PhotosRecetteController.PHOTO)
    @Operation(operationId = "retirerPhotoRecette", summary = "Retire une photographie : la ligne, puis le binaire")
    public ResponseEntity<Void> retirer(@PathVariable UUID id, @PathVariable UUID photoId) {
        retrait.traiter(new RetirerPhotoCommande(contexte.locataireId(), new RecetteId(id), new PhotoId(photoId), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
