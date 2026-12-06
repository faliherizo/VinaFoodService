package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LignePriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LignesPriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LignesPriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Articles d'une prise, avec le théorique révélé selon le comptage à l'aveugle (EF-32). */
@RestController
public class LignesPriseController {

    static final String LIGNES = PrisesInventaireController.PRISE + "/lignes";

    private final ContexteLocataire contexte;
    private final LignesPriseGestionnaire lignes;

    public LignesPriseController(ContexteLocataire contexte, LignesPriseGestionnaire lignes) {
        this.contexte = contexte;
        this.lignes = lignes;
    }

    @GetMapping(LIGNES)
    @Operation(operationId = "listerLignesPrise", summary = "Articles d'une prise, par nom ; théorique révélé selon le comptage à l'aveugle")
    public PageReponse<LignePriseReponse> lignes(@PathVariable UUID priseId, @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer taille) {
        return InventaireMappeur.page(lignes.traiter(new LignesPriseRequete(contexte.locataireId(), new PriseId(priseId),
                InventaireMappeur.pagination(page, taille))), InventaireMappeur::ligne);
    }
}
