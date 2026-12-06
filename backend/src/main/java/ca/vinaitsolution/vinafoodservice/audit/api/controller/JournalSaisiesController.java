package ca.vinaitsolution.vinafoodservice.audit.api.controller;

import ca.vinaitsolution.vinafoodservice.audit.api.dto.JournalSaisiesDemande;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.TraceSaisieReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.mappeur.AuditMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerSaisiesRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerSaisiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Journal des saisies opérationnelles du tenant (EF-62, maquette 24) : consultation filtrée et paginée, auteur nommé ou réduit à son rôle. */
@RestController
public class JournalSaisiesController {

    static final String CHEMIN = "/api/v1/audit/saisies";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerSaisiesGestionnaire liste;

    public JournalSaisiesController(ContexteLocataire contexte, ListerSaisiesGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerJournalSaisies", summary = "Journal des saisies des sites de la portée, de la plus récente à la plus ancienne (EF-62)")
    @ApiResponse(responseCode = "400", description = "Période ou pagination invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<TraceSaisieReponse> lister(@ParameterObject @ModelAttribute JournalSaisiesDemande demande) {
        CriteresSaisies criteres = new CriteresSaisies(texte(demande.nature()), Optional.ofNullable(demande.siteId()),
                texte(demande.objet()), Optional.ofNullable(demande.debut()), Optional.ofNullable(demande.fin()), Optional.empty());
        return AuditMappeur.page(liste.traiter(new ListerSaisiesRequete(contexte.locataireId(), criteres,
                AuditMappeur.pagination(demande.page(), demande.taille()))), AuditMappeur::trace);
    }

    private static Optional<String> texte(String valeur) {
        return Optional.ofNullable(valeur).map(String::strip).filter(texte -> !texte.isEmpty());
    }
}
