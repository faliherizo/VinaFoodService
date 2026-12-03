package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.RetraitValeurCatalogueDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.RetirerValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RetirerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Retrait d'une valeur à une date (MT-04, CA-3) : elle reste dans l'historique. */
@RestController
public class RetraitValeurCatalogueController {

    static final String DATE_REQUISE = "referentiel.valeur.date-requise";

    private final ContexteLocataire contexte;
    private final RetirerValeurCatalogueGestionnaire retrait;

    public RetraitValeurCatalogueController(ContexteLocataire contexte, RetirerValeurCatalogueGestionnaire retrait) {
        this.contexte = contexte;
        this.retrait = retrait;
    }

    @PostMapping(ValeurCatalogueController.CHEMIN + "/{valeurId}/retrait")
    public ResponseEntity<Void> retirer(@PathVariable UUID id, @PathVariable UUID valeurId,
                                        @RequestBody RetraitValeurCatalogueDemande demande) {
        retrait.traiter(new RetirerValeurCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                new ValeurCatalogueId(valeurId), Optional.ofNullable(demande.date())
                        .orElseThrow(() -> ValidationEchouee.surLeChamp("date", DATE_REQUISE))));
        return ResponseEntity.noContent().build();
    }
}
