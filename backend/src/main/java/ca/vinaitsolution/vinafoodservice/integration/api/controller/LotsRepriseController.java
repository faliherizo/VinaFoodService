package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LigneLotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LignesLotRepriseDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LotsRepriseDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLignesLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLotsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLignesLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLotsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Lots de reprise (EF-59) : liste paginée, fiche portant sa version (ADR 0040) et lignes, qui forment le rapport. */
@RestController
public class LotsRepriseController {

    static final String LOTS = GabaritsRepriseController.REPRISES + "/lots";

    private final ContexteLocataire contexte;
    private final ListerLotsGestionnaire lots;
    private final LireLotGestionnaire lot;
    private final ListerLignesLotGestionnaire lignes;

    public LotsRepriseController(ContexteLocataire contexte, ListerLotsGestionnaire lots, LireLotGestionnaire lot,
                                 ListerLignesLotGestionnaire lignes) {
        this.contexte = contexte;
        this.lots = lots;
        this.lot = lot;
        this.lignes = lignes;
    }

    @GetMapping(LOTS)
    @Operation(operationId = "listerLotsReprise", summary = "Lots de reprise, du plus récent au plus ancien (EF-59)")
    public PageReponse<LotRepriseReponse> listerLotsReprise(@ParameterObject @ModelAttribute LotsRepriseDemande demande) {
        return RepriseMappeur.page(lots.traiter(new ListerLotsRequete(contexte.locataireId(),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), RepriseMappeur::lot);
    }

    @GetMapping(LOTS + "/{id}")
    @Operation(operationId = "lireLotReprise", summary = "Lot de reprise, ses compteurs et sa version (EF-59)")
    @ApiResponse(responseCode = "200", description = "Lot et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<LotRepriseReponse> lireLotReprise(@PathVariable UUID id) {
        return RepriseMappeur.avecVersion(ResponseEntity.ok(), RepriseMappeur.lu(lot, contexte.locataireId(), new LotRepriseId(id)));
    }

    @GetMapping(LOTS + "/{id}/lignes")
    @Operation(operationId = "listerLignesLotReprise", summary = "Rapport d'un lot ligne par ligne et colonne par colonne, filtré "
            + "par statut (EF-59)")
    public PageReponse<LigneLotRepriseReponse> listerLignesLotReprise(@PathVariable UUID id,
                                                                      @ParameterObject @ModelAttribute LignesLotRepriseDemande demande) {
        return RepriseMappeur.page(lignes.traiter(new ListerLignesLotRequete(contexte.locataireId(), new LotRepriseId(id),
                Optional.ofNullable(demande.statut()), RepriseMappeur.pagination(demande.page(), demande.taille()))),
                RepriseMappeur::ligne);
    }
}
