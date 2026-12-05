package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecetteResumeReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecettesDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.VersionRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.RecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.SaisieRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.VersionIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bottin de recettes (EF-01, EF-03 à EF-06) : liste filtrée, fiche portant sa version (ADR 0040), version mise à l'échelle. */
@RestController
public class RecettesController {

    static final String MODULE = "/api/v1/recette";
    static final String RECETTES = MODULE + "/recettes";
    static final String RECETTE = RECETTES + "/{id}";

    private final ContexteLocataire contexte;
    private final ListerRecettesGestionnaire liste;
    private final LireRecetteGestionnaire lecture;
    private final LireVersionGestionnaire version;

    public RecettesController(ContexteLocataire contexte, ListerRecettesGestionnaire liste, LireRecetteGestionnaire lecture,
                              LireVersionGestionnaire version) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
        this.version = version;
    }

    @GetMapping(RECETTES)
    @Operation(operationId = "listerRecettes", summary = "Bottin : recettes par nom, type de plat, allergène exclu ou état (EF-01, EF-03)")
    public PageReponse<RecetteResumeReponse> listerRecettes(@ParameterObject @ModelAttribute RecettesDemande demande) {
        return RecetteMappeur.recettes(liste.traiter(SaisieRecetteMappeur.requete(contexte.locataireId(), demande)));
    }

    @GetMapping(RECETTE)
    @Operation(operationId = "lireRecette", summary = "Fiche d'une recette et historique de ses versions (EF-01)")
    @ApiResponse(responseCode = "200", description = "Fiche et sa version d'agrégat",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    public ResponseEntity<RecetteReponse> lireRecette(@PathVariable UUID id) {
        RecetteReponse recette = lecture.traiter(new LireRecetteRequete(contexte.locataireId(), new RecetteId(id)))
                .map(RecetteMappeur::recette).orElseThrow(RecetteIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(recette.version()))).body(recette);
    }

    @GetMapping(RECETTE + "/versions/{numero}")
    @Operation(operationId = "lireVersionRecette",
            summary = "Version d'une recette : contenu, rendement, allergènes calculés, mise à l'échelle (EF-03 à EF-06) ; "
                    + "substitution=rang:denreeId (répétable) choisit une composante substituable sans créer de recette (EF-02)")
    public VersionRecetteReponse lireVersionRecette(@PathVariable UUID id, @PathVariable int numero,
                                                    @RequestParam(required = false) Integer portions,
                                                    @RequestParam(name = "substitution", required = false) List<String> substitutions) {
        return version.traiter(new LireVersionRequete(contexte.locataireId(), new RecetteId(id), numero, Optional.ofNullable(portions),
                        SaisieRecetteMappeur.substitutions(substitutions)))
                .map(RecetteMappeur::version).orElseThrow(VersionIntrouvable::new);
    }
}
