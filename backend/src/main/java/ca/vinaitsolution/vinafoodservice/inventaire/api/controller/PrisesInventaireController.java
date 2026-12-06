package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.TerminerPriseCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.TerminerPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LirePriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LirePriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Une prise d'inventaire et sa terminaison (EF-32) : ses écarts deviennent des ajustements du journal ; 404 hors portée. */
@RestController
public class PrisesInventaireController {

    static final String PRISE = ReferencesInventaireController.INVENTAIRE + "/prises/{priseId}";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LirePriseGestionnaire lecture;
    private final TerminerPriseGestionnaire terminaison;

    public PrisesInventaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LirePriseGestionnaire lecture,
                                      TerminerPriseGestionnaire terminaison) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.terminaison = terminaison;
    }

    @GetMapping(PRISE)
    @Operation(operationId = "lirePriseInventaire", summary = "Une prise d'inventaire et son avancement")
    public PriseReponse prise(@PathVariable UUID priseId) {
        return lire(new PriseId(priseId));
    }

    @PostMapping(PRISE + "/terminer")
    @Operation(operationId = "terminerPriseInventaire", summary = "Termine la prise : écarts figés et ajustés au journal")
    public PriseReponse terminer(@PathVariable UUID priseId) {
        return lire(terminaison.traiter(new TerminerPriseCommande(contexte.locataireId(), new PriseId(priseId), utilisateur.acteur())));
    }

    private PriseReponse lire(PriseId prise) {
        return lecture.traiter(new LirePriseRequete(contexte.locataireId(), prise)).map(InventaireMappeur::prise)
                .orElseThrow(PriseIntrouvable::new);
    }
}
