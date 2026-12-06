package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurDetailReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurSiteReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandeRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandesSiteRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.DemandesSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Demandes de traiteur d'un site, pour l'examen par le chef et la lecture par le gérant (VF-30, EF-57 ; portée ADR 0101). */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class DemandesSiteTraiteurController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final DemandesSiteGestionnaire liste;
    private final DemandeGestionnaire detail;

    public DemandesSiteTraiteurController(ContexteLocataire contexte, DemandesSiteGestionnaire liste, DemandeGestionnaire detail) {
        this.contexte = contexte;
        this.liste = liste;
        this.detail = detail;
    }

    @GetMapping("/demandes")
    @Operation(operationId = "listerDemandesTraiteurSite", summary = "Demandes d'un site dans les états demandés, par jour et heure (VF-30)")
    @ApiResponse(responseCode = "200", description = "Page de demandes, avec le nom affiché du demandeur")
    @ApiResponse(responseCode = "400", description = "Site absent ou état inconnu", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<DemandeTraiteurSiteReponse> listerDemandesTraiteurSite(@RequestParam(required = false) UUID siteId,
                                                                             @RequestParam(required = false) List<String> etats,
                                                                             @RequestParam(required = false) Integer page,
                                                                             @RequestParam(required = false) Integer taille) {
        return TraiteurApiMappeur.page(liste.traiter(new DemandesSiteRequete(contexte.locataireId(), Optional.ofNullable(siteId), etats,
                TraiteurApiMappeur.pagination(page, taille))), TraiteurApiMappeur::demandeSite);
    }

    @GetMapping("/demandes/{id}")
    @Operation(operationId = "lireDemandeTraiteur", summary = "Détail d'une demande : proposition, coût estimé, journal (VF-30)")
    @ApiResponse(responseCode = "200", description = "Demande ; coût estimé nul sans cout.lire sur le site")
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'un site hors de la portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public DemandeTraiteurDetailReponse lireDemandeTraiteur(@PathVariable UUID id) {
        return TraiteurApiMappeur.detail(detail.traiter(new DemandeRequete(contexte.locataireId(), new DemandeId(id))));
    }
}
