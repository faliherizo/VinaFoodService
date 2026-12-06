package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertCreeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.EnvoyerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertCreeVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Envoi d'un transfert intersites (VF-23, EF-54 ; ADR 0134). */
@RestController
public class EnvoiTransfertController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final EnvoyerTransfertGestionnaire envoi;

    public EnvoiTransfertController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, EnvoyerTransfertGestionnaire envoi) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.envoi = envoi;
    }

    @PostMapping(TransfertsController.CHEMIN)
    @Operation(operationId = "envoyerTransfert", summary = "Envoie un transfert intersites (VF-23, EF-54)")
    @ApiResponse(responseCode = "201", description = "Transfert à approuver (au-delà du seuil) ou expédié : en transit")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ (stock insuffisant, coût indisponible…)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site émetteur absent du tenant ou hors de la portée d'envoi", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Stock devenu insuffisant ou inventaire du site occupé", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<TransfertCreeReponse> envoyerTransfert(@RequestBody TransfertDemande demande) {
        TransfertCreeVue cree = envoi.traiter(new EnvoyerTransfertCommande(contexte.locataireId(), FinanceApiMappeur.entete(demande),
                FinanceApiMappeur.lignes(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(TransfertsController.CHEMIN + "/" + cree.id()))
                .body(new TransfertCreeReponse(cree.id(), cree.numero(), cree.etat()));
    }
}
