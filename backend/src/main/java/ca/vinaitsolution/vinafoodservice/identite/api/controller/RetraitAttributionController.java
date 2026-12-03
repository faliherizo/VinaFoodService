package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerAttributionCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerAttributionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Révocation d'une attribution, effective à la requête suivante (MT-07, CA-4). */
@RestController
@RequestMapping(AttributionController.CHEMIN + "/{attributionId}/retrait")
public class RetraitAttributionController {

    private final ContexteLocataire contexte;
    private final RetirerAttributionGestionnaire retrait;

    public RetraitAttributionController(ContexteLocataire contexte, RetirerAttributionGestionnaire retrait) {
        this.contexte = contexte;
        this.retrait = retrait;
    }

    @PostMapping
    public ResponseEntity<Void> retirer(@PathVariable UUID id, @PathVariable UUID attributionId) {
        retrait.traiter(new RetirerAttributionCommande(contexte.locataireId(), new UtilisateurId(id),
                new AttributionId(attributionId)));
        return ResponseEntity.noContent().build();
    }
}
