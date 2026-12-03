package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.SuspensionLocataireDemande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReactiverLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.SuspendreLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReactiverLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.SuspendreLocataireGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Suspension et réactivation d'un tenant (MT-01, CA-3, CA-7). */
@RestController
@RequestMapping(LocataireController.CHEMIN + "/{id}")
public class StatutLocataireController {

    private final SuspendreLocataireGestionnaire suspension;
    private final ReactiverLocataireGestionnaire reactivation;

    public StatutLocataireController(SuspendreLocataireGestionnaire suspension,
                                     ReactiverLocataireGestionnaire reactivation) {
        this.suspension = suspension;
        this.reactivation = reactivation;
    }

    @PostMapping("/suspension")
    public ResponseEntity<Void> suspendre(@PathVariable UUID id, @RequestBody SuspensionLocataireDemande demande) {
        suspension.traiter(new SuspendreLocataireCommande(new LocataireId(id), demande.motif()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reactivation")
    public ResponseEntity<Void> reactiver(@PathVariable UUID id) {
        reactivation.traiter(new ReactiverLocataireCommande(new LocataireId(id)));
        return ResponseEntity.noContent().build();
    }
}
