package ca.vinaitsolution.vinafoodservice.incident.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.SeuilsDemande;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.SeuilsReponse;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.RemplacerSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.RemplacerSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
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

/** Règles de détection d'accès anormaux du tenant (ADR 0196) : échecs d'authentification et exports, versionnées (ADR 0040). */
@RestController
@RequestMapping(SeuilsDetectionController.CHEMIN)
public class SeuilsDetectionController {

    static final String CHEMIN = "/api/v1/securite/seuils";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";
    private static final SeuilsReponse.BornesDetection BORNES = new SeuilsReponse.BornesDetection(RegleDetection.SEUIL_MAXIMUM,
            RegleDetection.FENETRE_MINIMALE.toMinutes(), RegleDetection.FENETRE_MAXIMALE.toMinutes());

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireSeuilsGestionnaire lecture;
    private final RemplacerSeuilsGestionnaire remplacement;

    public SeuilsDetectionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireSeuilsGestionnaire lecture,
                                     RemplacerSeuilsGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireSeuilsDetection", summary = "Règles de détection des échecs d'authentification et des exports, bornes et version (VF-76)")
    @ApiResponse(responseCode = "200", description = "Règles ; celles de la plateforme à la version 0 si le tenant n'a rien réglé",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<SeuilsReponse> lireSeuilsDetection() {
        SeuilsVue vue = lecture.traiter(new LireSeuilsRequete(contexte.locataireId())).orElseThrow();
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(vue.version()))).body(reponse(vue));
    }

    @PutMapping
    @Operation(operationId = "remplacerSeuilsDetection", summary = "Remplace les deux règles de détection, sur la version lue (VF-76)")
    @ApiResponse(responseCode = "204", description = "Règles remplacées",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version", schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Règle absente, seuil ou fenêtre hors bornes (champ « règle.seuil » ou « règle.fenetreMinutes »), "
            + "ou If-Match illisible", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerSeuilsDetection(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                 required = true, description = "Version lue (ETag) : \"0\"")
                                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                         String siCorrespond,
                                                         @RequestBody SeuilsDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        long nouvelle = remplacement.traiter(new RemplacerSeuilsCommande(contexte.locataireId(), versionLue,
                saisie(demande.echecsAuthentification()), saisie(demande.exports()),
                utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }

    private static RemplacerSeuilsCommande.RegleSaisie saisie(SeuilsDemande.RegleDetectionSaisie regle) {
        return regle == null ? null : new RemplacerSeuilsCommande.RegleSaisie(regle.seuil(), regle.fenetreMinutes());
    }

    private static SeuilsReponse reponse(SeuilsVue vue) {
        return new SeuilsReponse(regle(vue.echecsAuthentification()), regle(vue.exports()), BORNES, vue.version(), vue.estParDefaut());
    }

    private static SeuilsReponse.RegleDetectionAppliquee regle(SeuilsVue.RegleVue regle) {
        return new SeuilsReponse.RegleDetectionAppliquee(regle.seuil(), regle.fenetreMinutes());
    }
}
