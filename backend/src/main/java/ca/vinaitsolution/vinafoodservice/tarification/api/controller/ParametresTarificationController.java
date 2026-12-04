package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ParametresTarificationDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ParametresTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.api.traducteur.EcritureVersionneeTraducteur;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RemplacerParametresTarificationCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RemplacerParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireParametresTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireParametresTarificationGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Seuil de variation des prix (EF-09) sous verrou optimiste (ADR 0040) : le remplacement exige {@code If-Match} ; 428 sans version,
 * 409 si elle est dépassée ; la réponse porte la nouvelle version en {@code ETag}.
 */
@RestController
public class ParametresTarificationController {

    static final String PARAMETRES = ReferencesTarificationController.TARIFICATION + "/parametres";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresTarificationGestionnaire lecture;
    private final RemplacerParametresTarificationGestionnaire remplacement;

    public ParametresTarificationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                            LireParametresTarificationGestionnaire lecture,
                                            RemplacerParametresTarificationGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping(PARAMETRES)
    @Operation(operationId = "lireParametresTarification", summary = "Seuil de variation des prix et sa version (EF-09)")
    @ApiResponse(responseCode = "200", description = "Paramètres et leur version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    public ResponseEntity<ParametresTarificationReponse> lireParametres() {
        ParametresTarificationReponse parametres = TarificationMappeur.parametres(lecture.traiter(
                new LireParametresTarificationRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping(PARAMETRES)
    @Operation(operationId = "remplacerParametresTarification", summary = "Seuil de variation des prix, sur la version lue (EF-09)")
    public ResponseEntity<Void> remplacerParametres(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                            required = true, description = EcritureVersionneeTraducteur.VERSION_LUE)
                                                    // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                    @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                    String siCorrespond, @RequestBody ParametresTarificationDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresTarificationCommande(contexte.locataireId(),
                Optional.ofNullable(demande.seuilVariation()), EcritureVersionneeTraducteur.versionLue(siCorrespond),
                utilisateur.acteur())).version();
        return EcritureVersionneeTraducteur.enregistree(version);
    }
}
