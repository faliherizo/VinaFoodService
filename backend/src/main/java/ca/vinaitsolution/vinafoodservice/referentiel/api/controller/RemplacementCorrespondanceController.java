package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.RemplacementCorrespondanceDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.RemplacerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RemplacerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Remplacement d'une correspondance (MT-04, CA-5) : l'ancienne est fermée à la date, la nouvelle s'ouvre le même jour. */
@RestController
public class RemplacementCorrespondanceController {

    static final String DATE_REQUISE = "referentiel.correspondance.date-requise";

    private final ContexteLocataire contexte;
    private final RemplacerCorrespondanceGestionnaire remplacement;

    public RemplacementCorrespondanceController(ContexteLocataire contexte,
                                                RemplacerCorrespondanceGestionnaire remplacement) {
        this.contexte = contexte;
        this.remplacement = remplacement;
    }

    @PostMapping(CorrespondanceController.CHEMIN + "/{correspondanceId}/remplacement")
    public ResponseEntity<IdentifiantCreeReponse> remplacer(@PathVariable UUID id, @PathVariable UUID correspondanceId,
                                                            @RequestBody RemplacementCorrespondanceDemande demande) {
        exigerLesChamps(demande);
        CorrespondanceId remplacante = remplacement.traiter(new RemplacerCorrespondanceCommande(contexte.locataireId(),
                new CatalogueId(id), new CorrespondanceId(correspondanceId), new ValeurCatalogueId(demande.valeurId()),
                demande.date()));
        return ResponseEntity.created(URI.create(CatalogueController.CHEMIN + "/" + id + "/correspondances/"
                + remplacante.valeur())).body(new IdentifiantCreeReponse(remplacante.valeur()));
    }

    private static void exigerLesChamps(RemplacementCorrespondanceDemande demande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (demande.valeurId() == null) {
            erreurs.add(new ErreurChamp("valeurId", CorrespondanceController.VALEUR_REQUISE));
        }
        if (demande.date() == null) {
            erreurs.add(new ErreurChamp("date", DATE_REQUISE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }
}
