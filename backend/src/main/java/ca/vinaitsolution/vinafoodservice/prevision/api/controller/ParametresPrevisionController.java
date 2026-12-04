package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ParametresPrevisionDemande;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ParametresPrevisionReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.PrevisionPresencesMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresPrevisionCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresPrevisionGestionnaire;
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

/** Paramètres de prévision du tenant : stratégie et réglages, versionnés (VF-16, ADR 0040). */
@RestController
@RequestMapping(ParametresPrevisionController.CHEMIN)
public class ParametresPrevisionController {

    static final String CHEMIN = "/api/v1/prevision/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresPrevisionGestionnaire lecture;
    private final RemplacerParametresPrevisionGestionnaire remplacement;

    public ParametresPrevisionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireParametresPrevisionGestionnaire lecture,
                                         RemplacerParametresPrevisionGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresPrevision", summary = "Paramètres de prévision du tenant et leur version (VF-16)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; ceux par défaut à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresPrevisionReponse> lireParametresPrevision() {
        ParametresPrevisionReponse parametres = PrevisionPresencesMappeur.parametres(lecture.traiter(
                new LireParametresPrevisionRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresPrevision", summary = "Remplace la stratégie et ses réglages, sur la version lue (VF-16)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Réglage invalide (par champ) ou If-Match illisible", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresPrevision(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                     required = true, description = "Version lue (ETag) : \"0\"")
                                                             // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                             @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                             String siCorrespond,
                                                             @RequestBody ParametresPrevisionDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerParametresPrevisionCommande(contexte.locataireId(), versionLue,
                new RemplacerParametresPrevisionCommande.Reglage(demande.strategie(), demande.fenetreJours(),
                        demande.minimumObservations()), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
