package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAnomaliesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AnomaliesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAnomaliesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAnomaliesGestionnaire;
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

/** Paramètres de la détection d'anomalies du tenant (VF-31, EF-63) : activation, seuil et fenêtre de chaque type ; versionnés. */
@RestController
@RequestMapping(ParametresAnomaliesController.CHEMIN)
public class ParametresAnomaliesController {

    static final String CHEMIN = AnomaliesPilotageController.ANOMALIES + "/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresAnomaliesGestionnaire lecture;
    private final RemplacerParametresAnomaliesGestionnaire remplacement;

    public ParametresAnomaliesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireParametresAnomaliesGestionnaire lecture,
                                         RemplacerParametresAnomaliesGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresAnomalies", summary = "Paramètres de la détection d'anomalies du tenant et leur version (EF-63)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; ceux par défaut à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresAnomaliesReponse> lireParametresAnomalies() {
        ParametresAnomaliesReponse parametres = AnomaliesMappeur.parametres(lecture.traiter(
                new LireParametresAnomaliesRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresAnomalies", summary = "Remplace les réglages de chaque type, sur la version lue (EF-63)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Réglage invalide, absent ou en double (par champ) ou If-Match illisible",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Configuration des anomalies limitée à des sites : elle vaut pour tout le tenant",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresAnomalies(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                     required = true, description = "Version lue (ETag) : \"0\"")
                                                             // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                             @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                             String siCorrespond,
                                                             @RequestBody ParametresAnomaliesDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerParametresAnomaliesCommande(contexte.locataireId(), versionLue,
                AnomaliesMappeur.saisie(demande), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
