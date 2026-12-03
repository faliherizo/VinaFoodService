package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ReactiverValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.SuspendreValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ReactiverValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.SuspendreValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Suspension et réactivation d'une valeur (MT-04 bis, règles 2 et 3) : réversible, distincte du retrait définitif. */
@RestController
@RequestMapping(ValeurCatalogueController.CHEMIN + "/{valeurId}")
public class SuspensionValeurCatalogueController {

    private final ContexteLocataire contexte;
    private final SuspendreValeurCatalogueGestionnaire suspension;
    private final ReactiverValeurCatalogueGestionnaire reactivation;

    public SuspensionValeurCatalogueController(ContexteLocataire contexte, SuspendreValeurCatalogueGestionnaire suspension,
                                               ReactiverValeurCatalogueGestionnaire reactivation) {
        this.contexte = contexte;
        this.suspension = suspension;
        this.reactivation = reactivation;
    }

    @PostMapping("/suspension")
    public ResponseEntity<Void> suspendreValeur(@PathVariable UUID id, @PathVariable UUID valeurId) {
        suspension.traiter(new SuspendreValeurCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                new ValeurCatalogueId(valeurId)));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reactivation")
    public ResponseEntity<Void> reactiverValeur(@PathVariable UUID id, @PathVariable UUID valeurId) {
        reactivation.traiter(new ReactiverValeurCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                new ValeurCatalogueId(valeurId)));
        return ResponseEntity.noContent().build();
    }
}
