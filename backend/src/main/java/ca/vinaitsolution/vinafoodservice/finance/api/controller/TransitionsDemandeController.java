package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandeAjustementCreeeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PreparationAjustementDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReponseFournisseurDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.ControlePrixApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.FaireAvancerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.PreparerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.FaireAvancerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PreparerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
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

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Cycle de vie d'une demande de crédit ou de charge (VF-21 ; ADR 0148) : préparation d'un brouillon à partir des lignes en écart
 * d'une facture, émission (par une autre personne au-delà du seuil de double contrôle), réponse du fournisseur, règlement. Chaque
 * transition exige {@code If-Match} et rend la nouvelle version en {@code ETag}.
 */
@RestController
public class TransitionsDemandeController {

    private static final String PROBLEME = "application/problem+json";
    private static final String DEMANDE = DemandesAjustementController.CHEMIN + DemandesAjustementController.DEMANDE;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final PreparerDemandeGestionnaire preparation;
    private final FaireAvancerDemandeGestionnaire avancement;

    public TransitionsDemandeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, PreparerDemandeGestionnaire preparation,
                                        FaireAvancerDemandeGestionnaire avancement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.preparation = preparation;
        this.avancement = avancement;
    }

    @PostMapping(DemandesAjustementController.CHEMIN)
    @Operation(operationId = "preparerDemandeAjustement", summary = "Prépare un brouillon de demande de crédit ou de charge à partir de lignes en écart")
    @ApiResponse(responseCode = "201", description = "Brouillon numéroté ; nature déduite du sens des écarts")
    @ApiResponse(responseCode = "400", description = "Lignes absentes, hors facture, non en écart ou de natures mêlées ; motif invalide",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Facture absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Ligne déjà portée par une demande non refusée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DemandeAjustementCreeeReponse> preparerDemandeAjustement(@RequestBody PreparationAjustementDemande demande) {
        DemandePrepareeVue preparee = preparation.traiter(new PreparerDemandeCommande(contexte.locataireId(),
                Optional.ofNullable(demande.factureId()), ControlePrixApiMappeur.denrees(demande.denreeIds()),
                Optional.ofNullable(demande.motif()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(DemandesAjustementController.CHEMIN + "/" + preparee.id()))
                .body(new DemandeAjustementCreeeReponse(preparee.id(), preparee.numero(), preparee.nature().name(), preparee.montant()));
    }

    @PostMapping(DEMANDE + "/emission")
    @Operation(operationId = "emettreDemandeAjustement", summary = "Émet un brouillon au fournisseur, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Demande émise ; l'événement DemandeCreditEmise ou DemandeChargeEmise est publié")
    @ApiResponse(responseCode = "409", description = "Transition invalide, émission par l'auteur au-delà du seuil ou version dépassée",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> emettreDemandeAjustement(@PathVariable UUID id,
                                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                 required = true, description = DemandesAjustementController.VERSION_LUE)
                                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                         String siCorrespond) {
        return avancer(id, siCorrespond, FaireAvancerDemandeCommande.Transition.emission());
    }

    @PostMapping(DEMANDE + "/reponse")
    @Operation(operationId = "consignerReponseDemandeAjustement", summary = "Consigne la réponse du fournisseur, ou la donne comme fournisseur "
            + "dans le portail : acceptée, ou refusée avec motif ; le canal est déduit de la portée de l'appelant (ADR 0174)")
    @ApiResponse(responseCode = "204", description = "Réponse enregistrée avec son canal ; l'événement ReponseFournisseurDonnee est publié")
    @ApiResponse(responseCode = "400", description = "Réponse manquante, refus sans motif ou montant accepté invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Canal de réponse refusé par les paramètres du tenant (finance.demande.canal-refuse)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Demande absente du tenant, hors portée, ou d'un autre fournisseur",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Transition invalide ou version dépassée (la première réponse l'emporte)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> consignerReponseDemandeAjustement(@PathVariable UUID id,
                                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                          required = true, description = DemandesAjustementController.VERSION_LUE)
                                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                  String siCorrespond, @RequestBody ReponseFournisseurDemande demande) {
        return avancer(id, siCorrespond, FaireAvancerDemandeCommande.Transition.reponse(Optional.ofNullable(demande.acceptee()),
                Optional.ofNullable(demande.motif()), Optional.ofNullable(demande.montantAccepte())));
    }

    @PostMapping(DEMANDE + "/reglement")
    @Operation(operationId = "reglerDemandeAjustement", summary = "Constate le règlement d'une demande acceptée, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Demande réglée")
    @ApiResponse(responseCode = "409", description = "Transition invalide ou version dépassée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> reglerDemandeAjustement(@PathVariable UUID id,
                                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                required = true, description = DemandesAjustementController.VERSION_LUE)
                                                        // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                        String siCorrespond) {
        return avancer(id, siCorrespond, FaireAvancerDemandeCommande.Transition.reglement());
    }

    private ResponseEntity<Void> avancer(UUID id, String siCorrespond, FaireAvancerDemandeCommande.Transition transition) {
        long version = avancement.traiter(new FaireAvancerDemandeCommande(contexte.locataireId(), new DemandeId(id), transition,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
