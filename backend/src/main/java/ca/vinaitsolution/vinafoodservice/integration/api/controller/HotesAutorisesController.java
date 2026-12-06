package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.HotesAutorisesDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.HotesAutorisesReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirHotesAutorisesCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirHotesAutorisesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireHotesAutorisesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireHotesAutorisesGestionnaire;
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

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Hôtes autorisés des connecteurs du tenant (VF-28, OWASP API7 : SSRF) : seule une adresse visant l'un d'eux peut être réglée, et
 * l'appel le revérifie. Version 0 tant que la liste n'a jamais été définie (If-Match {@code "0"}).
 */
@RestController
public class HotesAutorisesController {

    static final String HOTES = ConnecteursFournisseursController.RACINE + "/hotes-autorises";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireHotesAutorisesGestionnaire lire;
    private final DefinirHotesAutorisesGestionnaire definir;

    public HotesAutorisesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireHotesAutorisesGestionnaire lire,
                                    DefinirHotesAutorisesGestionnaire definir) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lire = lire;
        this.definir = definir;
    }

    @GetMapping(HOTES)
    @Operation(operationId = "lireHotesAutorises", summary = "Hôtes que les connecteurs du tenant peuvent joindre, et leur version "
            + "(VF-28)")
    @ApiResponse(responseCode = "200", description = "Hôtes autorisés et leur version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<HotesAutorisesReponse> lireHotesAutorises() {
        return avecVersion(lu());
    }

    @PutMapping(HOTES)
    @Operation(operationId = "definirHotesAutorises", summary = "Remplace la liste des hôtes autorisés (au plus 20) sur la version "
            + "lue (VF-28)")
    @ApiResponse(responseCode = "200", description = "Hôtes autorisés et leur nouvelle version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version de la liste",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<HotesAutorisesReponse> definirHotesAutorises(
            @RequestBody HotesAutorisesDemande demande,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String siCorrespond) {
        definir.traiter(new DefinirHotesAutorisesCommande(contexte.locataireId(), Objects.requireNonNullElse(demande.hotes(), List.of()),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return avecVersion(lu());
    }

    private HotesAutorisesReponse lu() {
        return lire.traiter(new LireHotesAutorisesRequete(contexte.locataireId())).map(EchangesMappeur::hotes)
                .orElseGet(() -> new HotesAutorisesReponse(List.of(), 0));
    }

    private static ResponseEntity<HotesAutorisesReponse> avecVersion(HotesAutorisesReponse hotes) {
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(hotes.version()))).body(hotes);
    }
}
