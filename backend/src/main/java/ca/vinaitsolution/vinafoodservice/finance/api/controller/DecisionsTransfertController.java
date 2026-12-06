package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReceptionTransfertDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.RefusTransfertDemande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.DeciderTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RecevoirTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.DeciderTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RecevoirTransfertGestionnaire;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Décisions sur un transfert (VF-23 ; ADR 0134) : approbation (qui l'expédie) ou refus motivé au-delà du seuil, par une autre
 * personne ; réception au site bénéficiaire (quantités confirmées, écart motivé, charge interne). Chaque transition exige
 * {@code If-Match} et rend la nouvelle version en {@code ETag}.
 */
@RestController
public class DecisionsTransfertController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DeciderTransfertGestionnaire decision;
    private final RecevoirTransfertGestionnaire reception;

    public DecisionsTransfertController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, DeciderTransfertGestionnaire decision,
                                        RecevoirTransfertGestionnaire reception) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.decision = decision;
        this.reception = reception;
    }

    @PostMapping(TransfertsController.CHEMIN + TransfertsController.TRANSFERT + "/approbation")
    @Operation(operationId = "approuverTransfert", summary = "Approuve un transfert envoyé par une autre personne et l'expédie, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Transfert en transit ; sa sortie d'inventaire est écrite")
    @ApiResponse(responseCode = "409", description = "Transition invalide, décision par l'auteur, stock devenu insuffisant ou version dépassée",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> approuverTransfert(@PathVariable UUID id,
                                                   @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                           description = TransfertsController.VERSION_LUE)
                                                   // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                   @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return decider(id, siCorrespond, DeciderTransfertCommande.Decision.approbation());
    }

    @PostMapping(TransfertsController.CHEMIN + TransfertsController.TRANSFERT + "/refus")
    @Operation(operationId = "refuserTransfert", summary = "Refuse un transfert à approuver, avec son motif, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Transfert refusé ; rien ne sort de l'inventaire")
    @ApiResponse(responseCode = "400", description = "Motif manquant ou trop long", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> refuserTransfert(@PathVariable UUID id,
                                                 @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                         description = TransfertsController.VERSION_LUE)
                                                 // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                 @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                 @RequestBody RefusTransfertDemande demande) {
        return decider(id, siCorrespond, DeciderTransfertCommande.Decision.refus(Optional.ofNullable(demande.motif())));
    }

    @PostMapping(TransfertsController.CHEMIN + TransfertsController.TRANSFERT + "/reception")
    @Operation(operationId = "recevoirTransfert", summary = "Confirme les quantités reçues au site bénéficiaire et inscrit la charge interne")
    @ApiResponse(responseCode = "204", description = "Transfert reçu ; entrée d'inventaire et charge interne inscrites")
    @ApiResponse(responseCode = "400", description = "Quantité reçue invalide ou écart sans motif", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> recevoirTransfert(@PathVariable UUID id,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                          description = TransfertsController.VERSION_LUE)
                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                  @RequestBody ReceptionTransfertDemande demande) {
        List<Optional<BigDecimal>> quantites = Optional.ofNullable(demande.lignes()).orElseGet(List::of).stream()
                .map(ligne -> Optional.ofNullable(ligne).map(ReceptionTransfertDemande.LigneRecueDemande::quantiteRecue)).toList();
        return version(reception.traiter(new RecevoirTransfertCommande(contexte.locataireId(), new TransfertId(id),
                new RecevoirTransfertCommande.Reception(quantites, Optional.ofNullable(demande.motif())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    private ResponseEntity<Void> decider(UUID id, String siCorrespond, DeciderTransfertCommande.Decision choisie) {
        return version(decision.traiter(new DeciderTransfertCommande(contexte.locataireId(), new TransfertId(id), choisie,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    private static ResponseEntity<Void> version(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
