package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.FicheRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.NumeroVersionReponse;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierFicheRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.OuvrirVersionCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierFicheRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.OuvrirVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Fiche et nouvelle version d'une recette sous verrou optimiste (ADR 0040). Chacune exige
 * {@code If-Match} (428 sans version, 409 si elle est dépassée) et rend la nouvelle version d'agrégat en {@code ETag}.
 */
@RestController
public class EditionRecetteController {

    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierFicheRecetteGestionnaire fiche;
    private final OuvrirVersionGestionnaire ouverture;

    public EditionRecetteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ModifierFicheRecetteGestionnaire fiche,
                                    OuvrirVersionGestionnaire ouverture) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.fiche = fiche;
        this.ouverture = ouverture;
    }

    @PutMapping(RecettesController.RECETTE)
    @Operation(operationId = "modifierFicheRecette", summary = "Mets et type de plat d'une recette, sur la version lue (EF-01)")
    public ResponseEntity<Void> modifierFicheRecette(@PathVariable UUID id,
                                                     @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                             required = true, description = VERSION_LUE)
                                                     // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                     @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                     @RequestBody FicheRecetteDemande demande) {
        return enregistree(fiche.traiter(new ModifierFicheRecetteCommande(contexte.locataireId(), new RecetteId(id),
                new ModifierFicheRecetteCommande.Saisie(demande.nom(), Optional.ofNullable(demande.typePlatId())), versionLue(siCorrespond),
                utilisateur.acteur())));
    }

    @PostMapping(RecettesController.RECETTE + "/versions")
    @Operation(operationId = "ouvrirVersionRecette", summary = "Nouvelle version en brouillon, copie de la version active (ADR 0113)")
    public ResponseEntity<NumeroVersionReponse> ouvrirVersionRecette(@PathVariable UUID id,
                                                                     @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                             required = true, description = VERSION_LUE)
                                                                     @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                     String siCorrespond) {
        OuvrirVersionGestionnaire.Ouverture ouverte = ouverture.traiter(new OuvrirVersionCommande(contexte.locataireId(),
                new RecetteId(id), versionLue(siCorrespond), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(RecettesController.RECETTES + "/" + id + "/versions/" + ouverte.numero()))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(ouverte.version()))
                .body(new NumeroVersionReponse(ouverte.numero()));
    }

    static VersionAgregat versionLue(String siCorrespond) {
        return VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
    }

    static ResponseEntity<Void> enregistree(VersionAgregat nouvelle) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
