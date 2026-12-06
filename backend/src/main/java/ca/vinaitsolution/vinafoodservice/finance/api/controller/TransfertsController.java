package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertsDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTransfertsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireTransfertRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTransfertsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Transactions intersites (VF-23, EF-54) : transferts d'un site et détail d'un transfert. */
@RestController
@RequestMapping(TransfertsController.CHEMIN)
public class TransfertsController {

    static final String CHEMIN = "/api/v1/finance/transferts";
    static final String TRANSFERT = "/{id}";
    static final String VERSION_LUE = "Version lue (ETag du transfert)";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerTransfertsGestionnaire liste;
    private final LireTransfertGestionnaire lecture;

    public TransfertsController(ContexteLocataire contexte, ListerTransfertsGestionnaire liste, LireTransfertGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping
    @Operation(operationId = "listerTransferts", summary = "Transferts d'un site : envoyés, reçus ou à approuver, récents d'abord (VF-23)")
    @ApiResponse(responseCode = "200", description = "Page des transferts du site")
    @ApiResponse(responseCode = "400", description = "Site manquant ou sens invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<TransfertReponse> listerTransferts(@ParameterObject @ModelAttribute TransfertsDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerTransfertsRequete(contexte.locataireId(), Optional.ofNullable(demande.siteId()),
                Optional.ofNullable(demande.sens()), FinanceApiMappeur.pagination(demande.page(), demande.taille()))),
                FinanceApiMappeur::transfert);
    }

    @GetMapping(TRANSFERT)
    @Operation(operationId = "lireTransfert", summary = "Transfert, lignes, actes et charge interne ; la version est rendue en ETag")
    @ApiResponse(responseCode = "200", description = "Transfert dont un site est dans la portée de lecture")
    @ApiResponse(responseCode = "404", description = "Transfert absent du tenant ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<TransfertDetailReponse> lireTransfert(@PathVariable UUID id) {
        TransfertDetailVue detail = lecture.traiter(new LireTransfertRequete(contexte.locataireId(), new TransfertId(id)))
                .orElseThrow(TransfertIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(detail.version())))
                .body(FinanceApiMappeur.detail(detail));
    }
}
