package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAlertesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAlertesGestionnaire;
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

/** Paramètres des alertes du tenant (VF-14, EF-47) : activation et seuil de chaque type, niveaux critiques ; versionnés. */
@RestController
@RequestMapping(ParametresAlertesController.CHEMIN)
public class ParametresAlertesController {

    static final String CHEMIN = AlertesPilotageController.ALERTES + "/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresAlertesGestionnaire lecture;
    private final RemplacerParametresAlertesGestionnaire remplacement;

    public ParametresAlertesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                       LireParametresAlertesGestionnaire lecture, RemplacerParametresAlertesGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresAlertes", summary = "Paramètres des alertes du tenant et leur version (EF-47)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; ceux par défaut à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresAlertesReponse> lireParametresAlertes() {
        ParametresAlertesReponse parametres = AlertesMappeur.parametres(lecture.traiter(
                new LireParametresAlertesRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresAlertes", summary = "Remplace les réglages et les niveaux critiques, sur la version lue (EF-47)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Réglage ou niveau invalide (par champ) ou If-Match illisible",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Configuration des alertes limitée à des sites : elle vaut pour tout le tenant",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresAlertes(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                   required = true, description = "Version lue (ETag) : \"0\"")
                                                           // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                           String siCorrespond,
                                                           @RequestBody ParametresAlertesDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerParametresAlertesCommande(contexte.locataireId(), versionLue,
                AlertesMappeur.saisie(demande), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
