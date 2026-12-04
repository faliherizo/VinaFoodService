package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ContratReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ContratsDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireContratRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerContratsRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerContratsGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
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

import java.util.Optional;
import java.util.UUID;

/** Contrats d'approvisionnement (EF-43) : liste paginée et fiche avec ses prix convenus, portant sa version (ADR 0040). */
@RestController
public class ContratsController {

    static final String CONTRATS = ReferencesTarificationController.TARIFICATION + "/contrats";

    private final ContexteLocataire contexte;
    private final ListerContratsGestionnaire liste;
    private final LireContratGestionnaire lecture;

    public ContratsController(ContexteLocataire contexte, ListerContratsGestionnaire liste, LireContratGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping(CONTRATS)
    @Operation(operationId = "listerContrats", summary = "Contrats, les plus récents d'abord, filtrés par fournisseur (EF-43)")
    public PageReponse<ContratReponse> listerContrats(@ParameterObject @ModelAttribute ContratsDemande demande) {
        return TarificationMappeur.page(liste.traiter(new ListerContratsRequete(contexte.locataireId(),
                Optional.ofNullable(demande.fournisseurId()), TarificationMappeur.pagination(demande.page(), demande.taille()))),
                TarificationMappeur::contrat);
    }

    @GetMapping(CONTRATS + "/{id}")
    @Operation(operationId = "lireContrat", summary = "Fiche d'un contrat : sites, état, prix convenus (EF-43)")
    @ApiResponse(responseCode = "200", description = "Contrat et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    public ResponseEntity<ContratReponse> lireContrat(@PathVariable UUID id) {
        ContratReponse contrat = lecture.traiter(new LireContratRequete(contexte.locataireId(), new ContratId(id)))
                .map(TarificationMappeur::contrat).orElseThrow(ContratIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(contrat.version()))).body(contrat);
    }
}
