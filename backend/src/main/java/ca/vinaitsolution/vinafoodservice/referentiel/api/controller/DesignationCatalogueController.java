package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.DesignationCatalogueDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesignerCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesignerCatalogueGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Catalogues que le tenant désigne pour les rôles des modules (ST-13 bis, ADR 0005). */
@RestController
@RequestMapping("/api/v1/referentiels/designations")
public class DesignationCatalogueController {

    private final ContexteLocataire contexte;
    private final DesignerCatalogueGestionnaire designation;

    public DesignationCatalogueController(ContexteLocataire contexte, DesignerCatalogueGestionnaire designation) {
        this.contexte = contexte;
        this.designation = designation;
    }

    @PostMapping
    public ResponseEntity<Void> designer(@RequestBody DesignationCatalogueDemande demande) {
        designation.traiter(new DesignerCatalogueCommande(contexte.locataireId(), demande.role(), Optional.ofNullable(demande.catalogueId())));
        return ResponseEntity.noContent().build();
    }
}
