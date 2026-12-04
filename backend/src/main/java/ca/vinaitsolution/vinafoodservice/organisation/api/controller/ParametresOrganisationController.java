package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.DesignationCatalogueTypesDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.ParametresOrganisationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.DesignerCatalogueTypesCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.DesignerCatalogueTypesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireParametresOrganisationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireParametresOrganisationGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Paramètres de structure du tenant : catalogues désignés pour les types de site et de lieu de stockage (VF-01a, CA-4). */
@RestController
@RequestMapping("/api/v1/installations/parametres")
public class ParametresOrganisationController {

    private final ContexteLocataire contexte;
    private final LireParametresOrganisationGestionnaire lecture;
    private final DesignerCatalogueTypesGestionnaire designation;

    public ParametresOrganisationController(ContexteLocataire contexte, LireParametresOrganisationGestionnaire lecture,
                                            DesignerCatalogueTypesGestionnaire designation) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping
    public ParametresOrganisationReponse lire() {
        return OrganisationMappeur.parametres(lecture.traiter(new LireParametresOrganisationRequete(contexte.locataireId())));
    }

    @PostMapping
    public ResponseEntity<Void> designer(@RequestBody DesignationCatalogueTypesDemande demande) {
        designation.traiter(new DesignerCatalogueTypesCommande(contexte.locataireId(),
                Optional.ofNullable(demande.catalogueTypesInstallationId()), Optional.ofNullable(demande.catalogueTypesLieuxId())));
        return ResponseEntity.noContent().build();
    }
}
