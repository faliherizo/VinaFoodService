package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.BrouillonRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.SaisieRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ActiverBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Brouillon d'une recette sous verrou optimiste (ADR 0040, 0113) : remplacement du contenu et activation, chacun sur la version
 * d'agrégat lue ({@code If-Match}) ; la nouvelle version est rendue en {@code ETag}.
 */
@RestController
public class BrouillonRecetteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierBrouillonGestionnaire brouillon;
    private final ActiverBrouillonGestionnaire activation;

    public BrouillonRecetteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ModifierBrouillonGestionnaire brouillon,
                                      ActiverBrouillonGestionnaire activation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.brouillon = brouillon;
        this.activation = activation;
    }

    @PutMapping(RecettesController.RECETTE + "/brouillon")
    @Operation(operationId = "modifierBrouillonRecette",
            summary = "Contenu du brouillon : ingrédients, étapes, cuisson, maintien, portions, pertes, ustensiles (EF-03, EF-04, EF-06)")
    public ResponseEntity<Void> modifierBrouillonRecette(@PathVariable UUID id,
                                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                 required = true, description = EditionRecetteController.VERSION_LUE)
                                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                         String siCorrespond, @RequestBody BrouillonRecetteDemande demande) {
        return EditionRecetteController.enregistree(brouillon.traiter(new ModifierBrouillonCommande(contexte.locataireId(), new RecetteId(id),
                SaisieRecetteMappeur.brouillon(demande), EditionRecetteController.versionLue(siCorrespond), utilisateur.acteur())));
    }

    @PostMapping(RecettesController.RECETTE + "/brouillon/activation")
    @Operation(operationId = "activerBrouillonRecette", summary = "Le brouillon devient la version active ; l'ancienne est remplacée (EF-01)")
    public ResponseEntity<Void> activerBrouillonRecette(@PathVariable UUID id,
                                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                required = true, description = EditionRecetteController.VERSION_LUE)
                                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                        String siCorrespond) {
        return EditionRecetteController.enregistree(activation.traiter(new ActiverBrouillonCommande(contexte.locataireId(), new RecetteId(id),
                EditionRecetteController.versionLue(siCorrespond), utilisateur.acteur())));
    }
}
