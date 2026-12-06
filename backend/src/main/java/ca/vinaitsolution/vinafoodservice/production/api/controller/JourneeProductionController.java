package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.production.api.dto.JourneeProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ProductionDemande;
import ca.vinaitsolution.vinafoodservice.production.api.mappeur.ProductionApiMappeur;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.JourneeProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.JourneeProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** « Ma journée » du chef : la production planifiée, produite et servie de chaque repas d'un site (VF-13). */
@RestController
@RequestMapping(ReferencesProductionController.CHEMIN)
public class JourneeProductionController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final JourneeProductionGestionnaire journee;
    private final EnregistrerProductionGestionnaire enregistrement;

    public JourneeProductionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, JourneeProductionGestionnaire journee,
                                       EnregistrerProductionGestionnaire enregistrement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.journee = journee;
        this.enregistrement = enregistrement;
    }

    @GetMapping("/journee")
    @LectureComposeeBornee(borne = "un site, un jour : au plus 1 000 productions ; une ligne de paramètres")
    @Operation(operationId = "lireJourneeProduction", summary = "Productions d'un site pour un jour, et le seuil d'écart du tenant (VF-13)")
    @ApiResponse(responseCode = "200", description = "Productions par repas puis mets, en portions")
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public JourneeProductionReponse lireJourneeProduction(@RequestParam UUID siteId, @RequestParam LocalDate jour) {
        return ProductionApiMappeur.journee(journee.traiter(new JourneeProductionRequete(contexte.locataireId(), new SiteId(siteId), jour)));
    }

    @PutMapping("/productions")
    @Operation(operationId = "enregistrerProduction", summary = "Production d'un repas, mets par mets ; corrige la saisie précédente (VF-13)")
    @ApiResponse(responseCode = "204", description = "Production enregistrée")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ (lignes[i].…) ; motif exigé au-delà du seuil d'écart",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> enregistrerProduction(@RequestBody ProductionDemande demande) {
        List<EnregistrerProductionCommande.Ligne> lignes = Optional.ofNullable(demande.lignes()).orElseGet(List::of).stream()
                .map(ligne -> new EnregistrerProductionCommande.Ligne(Optional.ofNullable(ligne.recetteId()), ligne.planifiee(),
                        ligne.produite(), ligne.servie(), ligne.motifEcart())).toList();
        enregistrement.traiter(new EnregistrerProductionCommande(contexte.locataireId(), new EnregistrerProductionCommande.Repas(
                Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.jour()), Optional.ofNullable(demande.typeRepasId())),
                lignes, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
