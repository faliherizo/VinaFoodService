package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ParametresNutritionReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.UniteMasseDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.NutritionRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.DesignerUniteMasseCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.DesignerUniteMasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireParametresNutritionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireParametresNutritionGestionnaire;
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
 * Unité « gramme » du tenant pour la valeur nutritive des recettes (EF-30 ; ADR 0118), sous verrou optimiste (ADR 0040) : la
 * désignation exige {@code If-Match} ; 428 sans version, 409 si elle est dépassée ; la réponse porte la nouvelle version en {@code ETag}.
 */
@RestController
public class ParametresNutritionController {

    static final String PARAMETRES = RecettesController.MODULE + "/nutrition/parametres";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresNutritionGestionnaire lecture;
    private final DesignerUniteMasseGestionnaire designation;

    public ParametresNutritionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireParametresNutritionGestionnaire lecture, DesignerUniteMasseGestionnaire designation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping(PARAMETRES)
    @Operation(operationId = "lireParametresNutrition", summary = "Unité « gramme » désignée pour la valeur nutritive et sa version (EF-30)")
    @ApiResponse(responseCode = "200", description = "Paramètres et leur version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<ParametresNutritionReponse> lireParametresNutrition() {
        ParametresNutritionReponse parametres = NutritionRecetteMappeur.parametres(lecture
                .traiter(new LireParametresNutritionRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping(PARAMETRES)
    @Operation(operationId = "designerUniteMasse",
            summary = "Désigne l'unité qui vaut un gramme, sur la version lue ; recette.approuver sur tout le tenant (EF-30)")
    public ResponseEntity<Void> designerUniteMasse(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                           required = true, description = EditionRecetteController.VERSION_LUE)
                                                   // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                   @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                   String siCorrespond, @RequestBody UniteMasseDemande demande) {
        return EditionRecetteController.enregistree(designation.traiter(new DesignerUniteMasseCommande(
                contexte.locataireId(), Optional.ofNullable(demande.uniteMasseId()), EditionRecetteController.versionLue(siCorrespond),
                utilisateur.acteur())));
    }
}
