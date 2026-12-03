package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.BrouillonDemande;
import ca.vinaitsolution.vinafoodservice.configuration.api.mappeur.FormulaireMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.PublierFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RedigerFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.PublierFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RedigerFormulaireGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Brouillon et publication d'un formulaire (MT-06 b, règles 2 et 3). */
@RestController
public class VersionFormulaireController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RedigerFormulaireGestionnaire redaction;
    private final PublierFormulaireGestionnaire publication;

    public VersionFormulaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, RedigerFormulaireGestionnaire redaction,
                                       PublierFormulaireGestionnaire publication) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.redaction = redaction;
        this.publication = publication;
    }

    @PostMapping(FormulaireController.CHEMIN + "/{id}/brouillon")
    public ResponseEntity<Void> rediger(@PathVariable UUID id, @RequestBody BrouillonDemande demande) {
        redaction.traiter(new RedigerFormulaireCommande(contexte.locataireId(), id, FormulaireMappeur.champs(demande.champs()),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(FormulaireController.CHEMIN + "/{id}/publication")
    public ResponseEntity<Void> publier(@PathVariable UUID id) {
        publication.traiter(new PublierFormulaireCommande(contexte.locataireId(), id, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
