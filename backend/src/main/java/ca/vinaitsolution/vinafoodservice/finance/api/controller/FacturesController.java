package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.FactureFournisseurDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.FactureSaisieReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.ControlePrixApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirFactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FactureSaisieVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Saisie d'une facture fournisseur rattachée à une commande envoyée (VF-21, EF-43). */
@RestController
@RequestMapping(FacturesController.CHEMIN)
public class FacturesController {

    static final String CHEMIN = "/api/v1/finance/factures";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SaisirFactureGestionnaire saisie;

    public FacturesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SaisirFactureGestionnaire saisie) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.saisie = saisie;
    }

    @PostMapping
    @Operation(operationId = "saisirFactureFournisseur", summary = "Enregistre une facture fournisseur et ses lignes, rattachée à une commande")
    @ApiResponse(responseCode = "201", description = "Facture enregistrée ; elle entre dans le contrôle de la semaine de sa date")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Commande inconnue, non envoyée ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Numéro déjà saisi pour ce fournisseur", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<FactureSaisieReponse> saisirFactureFournisseur(@RequestBody FactureFournisseurDemande demande) {
        FactureSaisieVue saisie = this.saisie.traiter(new SaisirFactureCommande(contexte.locataireId(), ControlePrixApiMappeur.entete(demande),
                ControlePrixApiMappeur.lignes(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + saisie.id())).body(new FactureSaisieReponse(saisie.id()));
    }
}
