package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionResumeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionsDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReferencesReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ReceptionMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerReceptionsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ReferencesReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerReceptionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ReferencesReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.Optional;

/** Commandes envoyées à réceptionner et état de leur réception ; motifs de retour du tenant (VF-10). */
@RestController
@RequestMapping(ReceptionsController.CHEMIN)
public class ReceptionsController {

    static final String CHEMIN = "/api/v1/approvisionnement/receptions";

    private final ContexteLocataire contexte;
    private final ListerReceptionsGestionnaire liste;
    private final ReferencesReceptionGestionnaire references;

    public ReceptionsController(ContexteLocataire contexte, ListerReceptionsGestionnaire liste, ReferencesReceptionGestionnaire references) {
        this.contexte = contexte;
        this.liste = liste;
        this.references = references;
    }

    @GetMapping
    @Operation(operationId = "listerReceptions", summary = "Commandes envoyées visibles et état de leur réception, paginées")
    public PageReponse<ReceptionResumeReponse> listerReceptions(@ParameterObject @ModelAttribute ReceptionsDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        return ReceptionMappeur.receptions(liste.traiter(new ListerReceptionsRequete(contexte.locataireId(),
                Optional.ofNullable(demande.siteId()).map(SiteId::new), Optional.ofNullable(demande.fournisseurId()).map(FournisseurId::new),
                pagination)));
    }

    @GetMapping("/references")
    @Operation(operationId = "referencesReception", summary = "Motifs de retour du catalogue désigné par le tenant")
    public ReferencesReceptionReponse referencesReception() {
        return ReceptionMappeur.references(references.traiter(new ReferencesReceptionRequete(contexte.locataireId())));
    }
}
