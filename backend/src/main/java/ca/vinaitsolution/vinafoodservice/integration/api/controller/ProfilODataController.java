package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ProfilODataDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ProfilODataReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RemplacerProfilODataCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RemplacerProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireProfilODataRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ProfilODataVue;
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
 * Profil OData du connecteur comptable du tenant (VF-47, ADR 0175) : lu et remplacé sur la version lue (If-Match {@code "0"} tant que
 * le profil par défaut s'applique), sous {@code integration.connecter}. Le connecteur étant unique par tenant, le profil est une
 * ressource du connecteur, sans identifiant.
 */
@RestController
public class ProfilODataController {

    static final String PROFIL = ConnecteurFinancierController.CONNECTEUR + "/profil";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RemplacerProfilODataGestionnaire remplacer;
    private final LireProfilODataGestionnaire lire;

    public ProfilODataController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, RemplacerProfilODataGestionnaire remplacer,
                                 LireProfilODataGestionnaire lire) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.remplacer = remplacer;
        this.lire = lire;
    }

    @GetMapping(PROFIL)
    @Operation(operationId = "lireProfilOData", summary = "Profil OData du connecteur comptable : noms distants des collections et des "
            + "champs, filtre incrémental, envoi du secret ; le défaut (version 0) tant qu'aucun n'est enregistré (VF-47)")
    @ApiResponse(responseCode = "200", description = "Profil et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    @ApiResponse(responseCode = "403", description = "Sans integration.connecter sur tout le tenant")
    public ResponseEntity<ProfilODataReponse> lireProfilOData() {
        return avecVersion(lu());
    }

    @PutMapping(PROFIL)
    @Operation(operationId = "remplacerProfilOData", summary = "Remplace le profil OData du connecteur comptable sur la version lue "
            + "(If-Match \"0\" pour le premier) ; chaque nom est un identifiant OData simple, sans doublon dans une collection (VF-47)")
    @ApiResponse(responseCode = "200", description = "Profil remplacé et sa nouvelle version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version du profil",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Nom invalide, code inconnu, champ en double ou envoi du secret inconnu")
    @ApiResponse(responseCode = "409", description = "Version dépassée")
    @ApiResponse(responseCode = "428", description = "If-Match absent")
    public ResponseEntity<ProfilODataReponse> remplacerProfilOData(@RequestBody ProfilODataDemande demande,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String siCorrespond) {
        remplacer.traiter(new RemplacerProfilODataCommande(contexte.locataireId(), new RemplacerProfilODataCommande.Saisie(
                demande.collections(), demande.champs(), Optional.ofNullable(demande.filtreIncremental()),
                Optional.ofNullable(demande.envoiSecret())), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur()));
        return avecVersion(lu());
    }

    private ProfilODataReponse lu() {
        ProfilODataVue vue = lire.traiter(new LireProfilODataRequete(contexte.locataireId()));
        return new ProfilODataReponse(vue.collections(), vue.champs(), vue.filtreIncremental(), vue.envoiSecret(), vue.version());
    }

    private static ResponseEntity<ProfilODataReponse> avecVersion(ProfilODataReponse profil) {
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(profil.version()))).body(profil);
    }
}
