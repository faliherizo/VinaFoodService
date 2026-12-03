package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ActivationTypeIdentifiantDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ActiverTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesactiverTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ActiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesactiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Activation et désactivation d'un type d'identifiant (EF-027 : justification pour un type de sensibilité élevée). */
@RestController
@RequestMapping("/api/v1/referentiels/types-identifiant/{id}")
public class ActivationTypeIdentifiantController {

    private final ContexteLocataire contexte;
    private final ActiverTypeIdentifiantGestionnaire activation;
    private final DesactiverTypeIdentifiantGestionnaire desactivation;

    public ActivationTypeIdentifiantController(ContexteLocataire contexte, ActiverTypeIdentifiantGestionnaire activation,
                                               DesactiverTypeIdentifiantGestionnaire desactivation) {
        this.contexte = contexte;
        this.activation = activation;
        this.desactivation = desactivation;
    }

    @PostMapping("/activation")
    public ResponseEntity<Void> activer(@PathVariable UUID id,
                                        @RequestBody(required = false) ActivationTypeIdentifiantDemande demande) {
        Optional<String> justification = Optional.ofNullable(demande)
                .map(ActivationTypeIdentifiantDemande::justification);
        activation.traiter(new ActiverTypeIdentifiantCommande(contexte.locataireId(), new TypeIdentifiantId(id),
                justification));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/desactivation")
    public ResponseEntity<Void> desactiver(@PathVariable UUID id) {
        desactivation.traiter(new DesactiverTypeIdentifiantCommande(contexte.locataireId(), new TypeIdentifiantId(id)));
        return ResponseEntity.noContent().build();
    }
}
