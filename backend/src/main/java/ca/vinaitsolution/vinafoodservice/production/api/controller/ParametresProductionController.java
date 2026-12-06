package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ParametresProductionDemande;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ParametresProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.mappeur.ProductionApiMappeur;
import ca.vinaitsolution.vinafoodservice.production.application.commande.RemplacerParametresProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.RemplacerParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.LireParametresProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.LireParametresProductionGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Paramètres de production du tenant : seuil d'écart planifié-produit et conservation des surplus, versionnés (VF-13, ADR 0125). */
@RestController
@RequestMapping(ParametresProductionController.CHEMIN)
public class ParametresProductionController {

    static final String CHEMIN = ReferencesProductionController.CHEMIN + "/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresProductionGestionnaire lecture;
    private final RemplacerParametresProductionGestionnaire remplacement;

    public ParametresProductionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireParametresProductionGestionnaire lecture,
                                         RemplacerParametresProductionGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresProduction", summary = "Paramètres de production du tenant et leur version (VF-13)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; ceux par défaut à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresProductionReponse> lireParametresProduction() {
        ParametresProductionReponse parametres = ProductionApiMappeur.parametres(lecture.traiter(
                new LireParametresProductionRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresProduction", summary = "Remplace le seuil d'écart et la durée de conservation, sur la version lue (VF-13)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Réglage invalide (par champ) ou If-Match illisible", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresProduction(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                     required = true, description = "Version lue (ETag) : \"0\"")
                                                             // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                             @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                             String siCorrespond,
                                                             @RequestBody ParametresProductionDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerParametresProductionCommande(contexte.locataireId(), versionLue,
                new RemplacerParametresProductionCommande.Reglage(demande.seuilEcartPourcentage(),
                        demande.dureeConservationSurplusJours()), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
