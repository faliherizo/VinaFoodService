package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ParametresTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ParametresTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerParametresTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerParametresTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireParametresTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireParametresTraiteurGestionnaire;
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

/** Paramètres du service de traiteur du tenant : délai minimal entre la demande et le service, versionné (VF-30, ADR 0040). */
@RestController
@RequestMapping(ParametresTraiteurController.CHEMIN)
public class ParametresTraiteurController {

    static final String CHEMIN = ReferencesTraiteurController.CHEMIN + "/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresTraiteurGestionnaire lecture;
    private final RemplacerParametresTraiteurGestionnaire remplacement;

    public ParametresTraiteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                        LireParametresTraiteurGestionnaire lecture, RemplacerParametresTraiteurGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresTraiteur", summary = "Délai minimal, avis au résident par courriel et version (VF-30, VF-43)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; 72 heures à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresTraiteurReponse> lireParametresTraiteur() {
        ParametresTraiteurReponse parametres = TraiteurApiMappeur.parametres(lecture.traiter(
                new LireParametresTraiteurRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresTraiteur", summary = "Remplace le délai minimal et l'avis au résident, sur la version lue (VF-30, VF-43)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Délai invalide ou If-Match illisible", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur et modifieLe", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresTraiteur(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                    required = true, description = "Version lue (ETag) : \"0\"")
                                                            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                            String siCorrespond,
                                                            @RequestBody ParametresTraiteurDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerParametresTraiteurCommande(contexte.locataireId(), versionLue,
                demande.delaiMinimalHeures(), Boolean.TRUE.equals(demande.avisCourrielResident()), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
