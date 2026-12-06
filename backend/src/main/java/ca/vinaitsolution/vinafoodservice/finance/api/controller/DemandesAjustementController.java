package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandeAjustementDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandeAjustementReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandesAjustementDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.ControlePrixApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireDemandeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerDemandesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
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

/**
 * Demandes de crédit (surfacturation, quantité facturée au-delà de la reçue) et de charge (sous-facturation) adressées aux
 * fournisseurs (VF-21, EF-43) : liste et détail.
 */
@RestController
@RequestMapping(DemandesAjustementController.CHEMIN)
public class DemandesAjustementController {

    static final String CHEMIN = "/api/v1/finance/demandes";
    static final String DEMANDE = "/{id}";
    static final String VERSION_LUE = "Version lue (ETag de la demande)";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerDemandesGestionnaire liste;
    private final LireDemandeGestionnaire detail;

    public DemandesAjustementController(ContexteLocataire contexte, ListerDemandesGestionnaire liste, LireDemandeGestionnaire detail) {
        this.contexte = contexte;
        this.liste = liste;
        this.detail = detail;
    }

    @GetMapping
    @Operation(operationId = "listerDemandesAjustement", summary = "Demandes de crédit et de charge de la portée, récentes d'abord (VF-21)")
    @ApiResponse(responseCode = "200", description = "Page des demandes ; le fournisseur ne voit que les siennes, émises")
    @ApiResponse(responseCode = "400", description = "État invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<DemandeAjustementReponse> listerDemandesAjustement(@ParameterObject @ModelAttribute DemandesAjustementDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerDemandesRequete(contexte.locataireId(), Optional.ofNullable(demande.etat()),
                Optional.ofNullable(demande.fournisseurId()), FinanceApiMappeur.pagination(demande.page(), demande.taille()))),
                ControlePrixApiMappeur::demande);
    }

    @GetMapping(DEMANDE)
    @Operation(operationId = "lireDemandeAjustement", summary = "Demande, motif, lignes et leurs facteurs, actes ; la version est rendue en ETag")
    @ApiResponse(responseCode = "200", description = "Demande de la portée de lecture")
    @ApiResponse(responseCode = "404", description = "Demande absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DemandeAjustementDetailReponse> lireDemandeAjustement(@PathVariable UUID id) {
        DemandeDetailVue vue = detail.traiter(new LireDemandeRequete(contexte.locataireId(), new DemandeId(id)))
                .orElseThrow(DemandeIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(vue.demande().version())))
                .body(ControlePrixApiMappeur.detail(vue));
    }
}
