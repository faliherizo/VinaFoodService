package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.NouvelleDenreeDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.CreerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.CreerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/** Création d'une denrée du catalogue (EF-29) ; {@code Location} désigne sa fiche. */
@RestController
public class CreationDenreeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CreerDenreeGestionnaire creation;

    public CreationDenreeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CreerDenreeGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.creation = creation;
    }

    @PostMapping(DenreesController.DENREES)
    @Operation(operationId = "creerDenree", summary = "Nouvelle denrée : code unique du tenant, nom, catégorie, unité principale (EF-29)")
    public ResponseEntity<IdentifiantCreeReponse> creerDenree(@RequestBody NouvelleDenreeDemande demande) {
        DenreeId id = creation.traiter(new CreerDenreeCommande(contexte.locataireId(), demande.code(), demande.nom(),
                Optional.ofNullable(demande.categorieId()), Optional.ofNullable(demande.unitePrincipaleId()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(DenreesController.DENREES + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
