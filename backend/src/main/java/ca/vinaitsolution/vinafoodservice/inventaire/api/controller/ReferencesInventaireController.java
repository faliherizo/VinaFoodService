package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ReferencesInventaireReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ValeurSiteReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ReferencesInventaireRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ValeursSitesRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ReferencesInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ValeursSitesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Références de l'inventaire et valeur de l'inventaire complet de chaque site de la portée (VF-11 ; EF-31). */
@RestController
public class ReferencesInventaireController {

    static final String INVENTAIRE = "/api/v1/inventaire";

    private final ContexteLocataire contexte;
    private final ReferencesInventaireGestionnaire references;
    private final ValeursSitesGestionnaire valeurs;

    public ReferencesInventaireController(ContexteLocataire contexte, ReferencesInventaireGestionnaire references,
                                          ValeursSitesGestionnaire valeurs) {
        this.contexte = contexte;
        this.references = references;
        this.valeurs = valeurs;
    }

    @GetMapping(INVENTAIRE + "/references")
    @ReferentielBorne
    @Operation(operationId = "lireReferencesInventaire", summary = "Motifs d'ajustement, périodicités et unités du tenant")
    public ReferencesInventaireReponse references() {
        return InventaireMappeur.references(references.traiter(new ReferencesInventaireRequete(contexte.locataireId())));
    }

    @GetMapping(INVENTAIRE + "/valeurs")
    @ReferentielBorne
    @Operation(operationId = "listerValeursInventaire", summary = "Valeur de l'inventaire complet de chaque site de la portée (EF-31)")
    public List<ValeurSiteReponse> valeurs() {
        return valeurs.traiter(new ValeursSitesRequete(contexte.locataireId())).stream().map(InventaireMappeur::valeur).toList();
    }
}
