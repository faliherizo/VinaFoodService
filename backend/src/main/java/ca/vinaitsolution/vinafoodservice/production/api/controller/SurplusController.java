package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.production.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.SurplusDemande;
import ca.vinaitsolution.vinafoodservice.production.api.dto.SurplusReponse;
import ca.vinaitsolution.vinafoodservice.production.api.mappeur.ProductionApiMappeur;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerSurplusCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerSurplusRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Registre des surplus et du réemploi d'un site (VF-13, EF-45). */
@RestController
@RequestMapping(SurplusController.CHEMIN)
public class SurplusController {

    static final String CHEMIN = ReferencesProductionController.CHEMIN + "/surplus";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerSurplusGestionnaire liste;
    private final EnregistrerSurplusGestionnaire enregistrement;

    public SurplusController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerSurplusGestionnaire liste,
                             EnregistrerSurplusGestionnaire enregistrement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.enregistrement = enregistrement;
    }

    @GetMapping
    @Operation(operationId = "listerSurplus", summary = "Surplus d'un site encore utilisables le jour donné, par date limite (VF-13)")
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<SurplusReponse> listerSurplus(@RequestParam UUID siteId, @RequestParam LocalDate jour,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return ProductionApiMappeur.page(liste.traiter(new ListerSurplusRequete(contexte.locataireId(), new SiteId(siteId), jour,
                new Pagination(page, taille))), ProductionApiMappeur::surplus);
    }

    @PostMapping
    @Operation(operationId = "enregistrerSurplus", summary = "Inscrit un surplus au registre (VF-13, EF-45)")
    @ApiResponse(responseCode = "201", description = "Surplus inscrit ; SurplusDisponible publié")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdentifiantCreeReponse> enregistrerSurplus(@RequestBody SurplusDemande demande) {
        SurplusId id = enregistrement.traiter(new EnregistrerSurplusCommande(contexte.locataireId(),
                new EnregistrerSurplusCommande.Mets(Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.jour()),
                        Optional.ofNullable(demande.typeRepasId()), Optional.ofNullable(demande.recetteId()), demande.portions()),
                new EnregistrerSurplusCommande.Conservation(Optional.ofNullable(demande.lieuId()),
                        Optional.ofNullable(demande.utiliserAuPlusTard())), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
