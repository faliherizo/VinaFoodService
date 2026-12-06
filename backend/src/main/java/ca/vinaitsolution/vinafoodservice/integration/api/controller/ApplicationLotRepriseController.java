package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.AppliquerLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.AppliquerLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Application d'un lot de reprise, première ou rejouée (EF-59) : une transaction par lot, sur la version lue (If-Match, ADR 0040) ;
 * chaque ligne valide est écrite par son module si sa clé naturelle n'existe pas encore, et rien ne se duplique.
 */
@RestController
public class ApplicationLotRepriseController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AppliquerLotGestionnaire appliquer;
    private final LireLotGestionnaire lot;

    public ApplicationLotRepriseController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                           AppliquerLotGestionnaire appliquer, LireLotGestionnaire lot) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.appliquer = appliquer;
        this.lot = lot;
    }

    @PostMapping(LotsRepriseController.LOTS + "/{id}/application")
    @Operation(operationId = "appliquerLotReprise", summary = "Applique ou rejoue un lot en une transaction, sur la version lue ; "
            + "rien ne se duplique (EF-59)")
    @ApiResponse(responseCode = "200", description = "Lot appliqué et sa nouvelle version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version du lot",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<LotRepriseReponse> appliquerLotReprise(@PathVariable UUID id,
                                                                 @RequestHeader(name = HttpHeaders.IF_MATCH, required = false)
                                                                 String siCorrespond) {
        LotRepriseId applique = appliquer.traiter(new AppliquerLotCommande(contexte.locataireId(), new LotRepriseId(id),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return RepriseMappeur.avecVersion(ResponseEntity.ok(), RepriseMappeur.lu(lot, contexte.locataireId(), applique));
    }
}
