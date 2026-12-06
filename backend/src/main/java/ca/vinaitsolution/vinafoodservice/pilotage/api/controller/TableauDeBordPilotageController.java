package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.TableauDeBordPilotageDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.TableauDeBordPilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.TableauDeBordMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.TableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.TableauDeBordGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Tableaux de bord par profil (EF-60) : ouverts à tout utilisateur authentifié du tenant, ils ne montrent que les indicateurs que
 * ses permissions et sa portée lui laissent lire (ADR 0101, 0141) ; sans aucun, le tableau est vide.
 */
@RestController
public class TableauDeBordPilotageController {

    private final ContexteLocataire contexte;
    private final TableauDeBordGestionnaire tableau;

    public TableauDeBordPilotageController(ContexteLocataire contexte, TableauDeBordGestionnaire tableau) {
        this.contexte = contexte;
        this.tableau = tableau;
    }

    @GetMapping("/api/v1/pilotage/tableau-de-bord")
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 8 indicateurs, chacun sous les bornes de sa source")
    @Operation(operationId = "lireTableauDeBordPilotage", summary = "Tableau de bord d'un profil : indicateurs permis, périodes, sites (EF-60)")
    public TableauDeBordPilotageReponse lire(@ParameterObject @ModelAttribute TableauDeBordPilotageDemande demande) {
        return TableauDeBordMappeur.reponse(tableau.traiter(new TableauDeBordRequete(contexte.locataireId(),
                Optional.ofNullable(demande.profil()), Optional.ofNullable(demande.siteId()))));
    }
}
