package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.NouvelleRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.CreerRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.CreerRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/** Création d'une recette (EF-01) : sa version 1 naît en brouillon ; {@code Location} désigne sa fiche. */
@RestController
public class CreationRecetteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CreerRecetteGestionnaire creation;

    public CreationRecetteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CreerRecetteGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.creation = creation;
    }

    @PostMapping(RecettesController.RECETTES)
    @Operation(operationId = "creerRecette", summary = "Nouvelle recette : mets unique du tenant, type de plat, portions de base (EF-01)")
    public ResponseEntity<IdentifiantCreeReponse> creerRecette(@RequestBody NouvelleRecetteDemande demande) {
        RecetteId id = creation.traiter(new CreerRecetteCommande(contexte.locataireId(),
                CreerRecetteCommande.fiche(demande.nom(), Optional.ofNullable(demande.typePlatId())),
                Optional.ofNullable(demande.portionsBase()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(RecettesController.RECETTES + "/" + id.valeur()))
                .body(new IdentifiantCreeReponse(id.valeur()));
    }
}
