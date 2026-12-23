package ca.vinaitsolution.vinafoodservice.synchronisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ParametresSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ParametresSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.RemplacerParametresSynchronisationCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.RemplacerParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LireParametresSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LireParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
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

/** Durée de vie hors ligne des données de la tablette, paramètre du tenant versionné (VF-40 ; ENF-15 ; ADR 0040, 0168). */
@RestController
@RequestMapping(ParametresSynchronisationController.CHEMIN)
public class ParametresSynchronisationController {

    static final String CHEMIN = "/api/v1/synchronisation/parametres";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresSynchronisationGestionnaire lecture;
    private final RemplacerParametresSynchronisationGestionnaire remplacement;

    public ParametresSynchronisationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                               LireParametresSynchronisationGestionnaire lecture,
                                               RemplacerParametresSynchronisationGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresSynchronisation", summary = "Durée de vie hors ligne du tenant, ses bornes et sa version (VF-40)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; la durée par défaut à la version 0 si elle n'a jamais été réglée",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ParametresSynchronisationReponse> lireParametresSynchronisation() {
        ParametresSynchronisationVue vue = lecture.traiter(new LireParametresSynchronisationRequete(contexte.locataireId()));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(vue.version()))).body(reponse(vue));
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresSynchronisation", summary = "Remplace la durée de vie hors ligne, sur la version lue (VF-40)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Durée absente ou hors bornes (champ dureeHorsLigneHeures) ou If-Match illisible",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresSynchronisation(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                          required = true, description = "Version lue (ETag) : \"0\"")
                                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                  String siCorrespond,
                                                                  @RequestBody ParametresSynchronisationDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        // Corps exigé (@RequestBody) : Spring refuse un corps absent avant l'appel, la demande n'est jamais nulle ici.
        long nouvelle = remplacement.traiter(new RemplacerParametresSynchronisationCommande(contexte.locataireId(), versionLue,
                demande.dureeHorsLigneHeures(), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }

    private static ParametresSynchronisationReponse reponse(ParametresSynchronisationVue vue) {
        return new ParametresSynchronisationReponse(vue.dureeHorsLigneHeures(), DureeHorsLigne.MINIMUM, DureeHorsLigne.MAXIMUM,
                vue.version());
    }
}
