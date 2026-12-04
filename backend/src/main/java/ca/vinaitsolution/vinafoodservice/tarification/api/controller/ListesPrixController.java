package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.LignePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.LignesPrixDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListesPrixDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireListePrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerLignesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerListesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerLignesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerListesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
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

/** Listes de prix (EF-09) : consultation paginée, fiche portant sa version (ADR 0040) et lignes, qui forment le rapport. */
@RestController
public class ListesPrixController {

    static final String LISTES = ReferencesTarificationController.TARIFICATION + "/listes-prix";

    private final ContexteLocataire contexte;
    private final ListerListesPrixGestionnaire listes;
    private final LireListePrixGestionnaire liste;
    private final ListerLignesPrixGestionnaire lignes;

    public ListesPrixController(ContexteLocataire contexte, ListerListesPrixGestionnaire listes, LireListePrixGestionnaire liste,
                                ListerLignesPrixGestionnaire lignes) {
        this.contexte = contexte;
        this.listes = listes;
        this.liste = liste;
        this.lignes = lignes;
    }

    @GetMapping(LISTES)
    @Operation(operationId = "listerListesPrix", summary = "Listes de prix, les plus récentes d'abord ; quarantaine : en examen ou "
            + "rejetées (EF-09)")
    public PageReponse<ListePrixReponse> listerListesPrix(@ParameterObject @ModelAttribute ListesPrixDemande demande) {
        return TarificationMappeur.page(listes.traiter(new ListerListesPrixRequete(contexte.locataireId(),
                Optional.ofNullable(demande.fournisseurId()), Boolean.TRUE.equals(demande.quarantaine()),
                TarificationMappeur.pagination(demande.page(), demande.taille()))), TarificationMappeur::liste);
    }

    @GetMapping(LISTES + "/{id}")
    @Operation(operationId = "lireListePrix", summary = "Fiche d'une liste de prix et sa version (EF-09)")
    @ApiResponse(responseCode = "200", description = "Liste et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    public ResponseEntity<ListePrixReponse> lireListePrix(@PathVariable UUID id) {
        ListePrixReponse lue = liste.traiter(new LireListePrixRequete(contexte.locataireId(), new ListePrixId(id)))
                .map(TarificationMappeur::liste).orElseThrow(ListePrixIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(lue.version()))).body(lue);
    }

    @GetMapping(LISTES + "/{id}/lignes")
    @Operation(operationId = "listerLignesPrix", summary = "Lignes d'une liste, par numéro, filtrées par statut : le rapport de "
            + "chargement (EF-09)")
    public PageReponse<LignePrixReponse> listerLignesPrix(@PathVariable UUID id,
                                                          @ParameterObject @ModelAttribute LignesPrixDemande demande) {
        return TarificationMappeur.page(lignes.traiter(new ListerLignesPrixRequete(contexte.locataireId(), new ListePrixId(id),
                Optional.ofNullable(demande.statut()), TarificationMappeur.pagination(demande.page(), demande.taille()))),
                TarificationMappeur::ligne);
    }
}
