package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DeboursDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DeboursSaisiReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirDeboursCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirDeboursGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DeboursSaisiVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Débours constaté sur une facture (VF-22, EF-51) : paiement saisi, borné au solde à payer, inscrit au journal immuable. */
@RestController
public class DeboursController {

    private static final String PROBLEME = "application/problem+json";
    private static final String DEBOURS = BudgetsController.CHEMIN + "/comptes-a-payer/{factureId}/debours";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SaisirDeboursGestionnaire saisie;

    public DeboursController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SaisirDeboursGestionnaire saisie) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.saisie = saisie;
    }

    @PostMapping(DEBOURS)
    @Operation(operationId = "saisirDebours", summary = "Constate un paiement d'une facture ; il réduit son solde à payer")
    @ApiResponse(responseCode = "201", description = "Débours inscrit au journal")
    @ApiResponse(responseCode = "400", description = "Date, montant ou référence invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Facture absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Montant supérieur au solde à payer", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DeboursSaisiReponse> saisirDebours(@PathVariable UUID factureId, @RequestBody DeboursDemande demande) {
        DeboursSaisiVue inscrit = saisie.traiter(new SaisirDeboursCommande(contexte.locataireId(), factureId, new SaisirDeboursCommande.Saisie(
                Optional.ofNullable(demande.date()), Optional.ofNullable(demande.montant()), Optional.ofNullable(demande.reference())),
                utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new DeboursSaisiReponse(inscrit.id()));
    }
}
