package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ComptageDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LignePriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CompterCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CompterGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LignePriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LignePriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Comptage d'une denrée d'une prise (EF-32), avec le contrôle de cohérence d'un écart hors seuil (EF-63) ; la commande ne
 * retourne rien (CQRS) et la ligne comptée est relue par sa requête.
 */
@RestController
public class ComptagePriseController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CompterGestionnaire comptage;
    private final LignePriseGestionnaire ligne;

    public ComptagePriseController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CompterGestionnaire comptage,
                                   LignePriseGestionnaire ligne) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.comptage = comptage;
        this.ligne = ligne;
    }

    @PutMapping(LignesPriseController.LIGNES + "/{denreeId}")
    @Operation(operationId = "compterDenree", summary = "Compte d'une denrée ; un écart hors seuil reste à confirmer (EF-63)")
    public LignePriseReponse compter(@PathVariable UUID priseId, @PathVariable UUID denreeId, @RequestBody ComptageDemande demande) {
        comptage.traiter(new CompterCommande(contexte.locataireId(), new PriseId(priseId),
                new CompterCommande.Saisie(new DenreeId(denreeId), new QuantiteSaisie(Optional.ofNullable(demande.quantite()),
                        Optional.ofNullable(demande.uniteId()).map(UniteId::new)), Boolean.TRUE.equals(demande.confirme())),
                utilisateur.acteur()));
        return ligne.traiter(new LignePriseRequete(contexte.locataireId(), new PriseId(priseId), new DenreeId(denreeId)))
                .map(InventaireMappeur::ligne).orElseThrow(PriseIntrouvable::new);
    }
}
