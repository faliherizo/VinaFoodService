package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFinancierDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFinancierReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.ConnecteurFinancierMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurComptableRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurComptableIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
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
 * Connecteur financier du tenant (VF-27, ENF-04) : fiche (réglage, santé, prochains chargements, fraîcheur) portant sa version, et
 * réglage sur la version lue (If-Match {@code "0"} pour un premier réglage). Le secret n'est jamais transmis : seul son nom l'est.
 */
@RestController
public class ConnecteurFinancierController {

    static final String FINANCIER = ConnecteursFournisseursController.RACINE + "/financier";
    static final String CONNECTEUR = FINANCIER + "/connecteur";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ReglerConnecteurComptableGestionnaire regler;
    private final LireConnecteurComptableGestionnaire lire;

    public ConnecteurFinancierController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         ReglerConnecteurComptableGestionnaire regler, LireConnecteurComptableGestionnaire lire) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.regler = regler;
        this.lire = lire;
    }

    @GetMapping(CONNECTEUR)
    @Operation(operationId = "lireConnecteurFinancier", summary = "Connecteur financier du tenant : réglage, santé, prochains "
            + "chargements, fraîcheur des données comptables et version (VF-27)")
    @ApiResponse(responseCode = "200", description = "Connecteur et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<ConnecteurFinancierReponse> lireConnecteurFinancier() {
        return avecVersion(lu());
    }

    @PutMapping(CONNECTEUR)
    @Operation(operationId = "reglerConnecteurFinancier", summary = "Règle le connecteur financier sur la version lue (If-Match \"0\" "
            + "pour le premier réglage) ; ses adresses doivent viser des hôtes autorisés du tenant (VF-27)")
    @ApiResponse(responseCode = "200", description = "Connecteur réglé et sa nouvelle version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version du connecteur",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<ConnecteurFinancierReponse> reglerConnecteurFinancier(@RequestBody ConnecteurFinancierDemande demande,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String siCorrespond) {
        regler.traiter(new ReglerConnecteurComptableCommande(contexte.locataireId(), ConnecteurFinancierMappeur.saisie(demande),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return avecVersion(lu());
    }

    private ConnecteurFinancierReponse lu() {
        return lire.traiter(new LireConnecteurComptableRequete(contexte.locataireId())).map(ConnecteurFinancierMappeur::connecteur)
                .orElseThrow(ConnecteurComptableIntrouvable::new);
    }

    private static ResponseEntity<ConnecteurFinancierReponse> avecVersion(ConnecteurFinancierReponse connecteur) {
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(connecteur.version()))).body(connecteur);
    }
}
