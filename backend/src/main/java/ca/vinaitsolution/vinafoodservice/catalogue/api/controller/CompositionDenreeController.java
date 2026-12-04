package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ConversionsDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ValeursNutritivesDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.SaisieDenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirConversionsCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirConversionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirValeursNutritivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Valeurs nutritives (EF-30) et conversions d'unités (ADR 0103) d'une denrée, chacune remplacée en bloc sur la version lue. */
@RestController
public class CompositionDenreeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DefinirValeursNutritivesGestionnaire valeurs;
    private final DefinirConversionsGestionnaire conversions;

    public CompositionDenreeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                       DefinirValeursNutritivesGestionnaire valeurs, DefinirConversionsGestionnaire conversions) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.valeurs = valeurs;
        this.conversions = conversions;
    }

    @PutMapping(EditionDenreeController.DENREE + "/valeurs-nutritives")
    @Operation(operationId = "definirValeursNutritives", summary = "Valeurs nutritives par 100 g ou par portion, sur la version lue (EF-30)")
    public ResponseEntity<Void> definirValeursNutritives(@PathVariable UUID id,
                                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                 required = true, description = EditionDenreeController.VERSION_LUE)
                                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                         String siCorrespond,
                                                         @RequestBody ValeursNutritivesDemande demande) {
        return EditionDenreeController.enregistree(valeurs.traiter(new DefinirValeursNutritivesCommande(contexte.locataireId(),
                new DenreeId(id), SaisieDenreeMappeur.valeurs(demande), EditionDenreeController.versionLue(siCorrespond),
                utilisateur.acteur())));
    }

    @PutMapping(EditionDenreeController.DENREE + "/conversions")
    @Operation(operationId = "definirConversions", summary = "Conversions vers l'unité principale, sur la version lue (ADR 0103)")
    public ResponseEntity<Void> definirConversions(@PathVariable UUID id,
                                                   @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                           required = true, description = EditionDenreeController.VERSION_LUE)
                                                   @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                   String siCorrespond,
                                                   @RequestBody ConversionsDemande demande) {
        return EditionDenreeController.enregistree(conversions.traiter(new DefinirConversionsCommande(contexte.locataireId(),
                new DenreeId(id), SaisieDenreeMappeur.conversions(demande), EditionDenreeController.versionLue(siCorrespond),
                utilisateur.acteur())));
    }
}
