package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreeResumeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreesDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.DenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.SaisieDenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireDenreeRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.ListerDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Catalogue des denrées (EF-29) : liste paginée et filtrée, fiche complète portant sa version (ADR 0040). */
@RestController
public class DenreesController {

    static final String CATALOGUE = "/api/v1/catalogue";
    static final String DENREES = CATALOGUE + "/denrees";

    private final ContexteLocataire contexte;
    private final ListerDenreesGestionnaire liste;
    private final LireDenreeGestionnaire lecture;

    public DenreesController(ContexteLocataire contexte, ListerDenreesGestionnaire liste, LireDenreeGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping(DENREES)
    @Operation(operationId = "listerDenrees", summary = "Denrées par nom, code, catégorie ou allergène (EF-29)")
    public PageReponse<DenreeResumeReponse> listerDenrees(@ParameterObject @ModelAttribute DenreesDemande demande) {
        return DenreeMappeur.denrees(liste.traiter(SaisieDenreeMappeur.requete(contexte.locataireId(), demande)));
    }

    @GetMapping(DENREES + "/{id}")
    @Operation(operationId = "lireDenree", summary = "Fiche d'une denrée : allergènes, valeurs nutritives, conversions, articles (EF-29, EF-30)")
    @ApiResponse(responseCode = "200", description = "Fiche et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    public ResponseEntity<DenreeReponse> lireDenree(@PathVariable UUID id) {
        DenreeReponse denree = lecture.traiter(new LireDenreeRequete(contexte.locataireId(), new DenreeId(id))).map(DenreeMappeur::denree)
                .orElseThrow(DenreeIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(denree.version()))).body(denree);
    }
}
