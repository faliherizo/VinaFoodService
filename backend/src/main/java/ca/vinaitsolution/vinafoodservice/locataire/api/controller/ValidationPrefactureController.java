package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ValiderPrefactureCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ValiderPrefactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Validation d'une préfacture par l'opératrice authentifiée (MT-10 c, règle 4). */
@RestController
@RequestMapping(PrefactureController.CHEMIN + "/{id}/validation")
public class ValidationPrefactureController {

    private final ValiderPrefactureGestionnaire validation;
    private final ContexteUtilisateur utilisateur;

    public ValidationPrefactureController(ValiderPrefactureGestionnaire validation, ContexteUtilisateur utilisateur) {
        this.validation = validation;
        this.utilisateur = utilisateur;
    }

    @PostMapping
    public ResponseEntity<Void> valider(@PathVariable UUID id) {
        validation.traiter(new ValiderPrefactureCommande(new PrefactureId(id), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
