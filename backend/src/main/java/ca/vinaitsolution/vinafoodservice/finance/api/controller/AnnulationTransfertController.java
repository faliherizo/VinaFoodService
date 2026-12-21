package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.AnnulationTransfertDemande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AnnulerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AnnulerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Annulation d'un transfert en transit (VF-58 ; ADR 0185) : le site émetteur le rappelle, ou le site bénéficiaire le refuse à
 * l'arrivée, avec un motif ; les denrées reviennent à l'inventaire de l'émetteur. Exige {@code If-Match} et rend la nouvelle version en
 * {@code ETag}.
 */
@RestController
public class AnnulationTransfertController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AnnulerTransfertGestionnaire annulation;

    public AnnulationTransfertController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         AnnulerTransfertGestionnaire annulation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.annulation = annulation;
    }

    @PostMapping(TransfertsController.CHEMIN + TransfertsController.TRANSFERT + "/annulation")
    @Operation(operationId = "annulerTransfert", summary = "Annule un transfert en transit (émetteur) ou le refuse à l'arrivée "
            + "(bénéficiaire), avec son motif, sur la version lue (VF-58)")
    @ApiResponse(responseCode = "204", description = "Transfert annulé ; ses denrées et leurs lots sont revenus à l'inventaire de "
            + "l'émetteur, sans charge interne")
    @ApiResponse(responseCode = "400", description = "Motif manquant ou trop long", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Transfert absent du tenant, ou aucun de ses deux sites dans la portée d'envoi",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Transfert qui n'est pas en transit (à approuver, reçu, refusé, annulé) ou "
            + "version dépassée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "En-tête If-Match manquant", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> annulerTransfert(@PathVariable UUID id,
                                                 @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                         description = TransfertsController.VERSION_LUE)
                                                 // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                 @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                 @RequestBody AnnulationTransfertDemande demande) {
        long version = annulation.traiter(new AnnulerTransfertCommande(contexte.locataireId(), new TransfertId(id),
                Optional.ofNullable(demande.motif()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
