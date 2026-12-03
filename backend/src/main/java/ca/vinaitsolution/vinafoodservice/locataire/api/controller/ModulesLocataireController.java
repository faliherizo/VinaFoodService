package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ModuleLocataireReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ModulesLocataireDemande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirModulesLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireModulesLocataireRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireModulesLocataireGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Modules d'un tenant dans la console de la plateforme (MT-10 a) : état de chacun, puis désactivation des modules désignés. */
@RestController
@RequestMapping(LocataireController.CHEMIN + "/{id}/modules")
public class ModulesLocataireController {

    private final LireModulesLocataireGestionnaire lecture;
    private final DefinirModulesLocataireGestionnaire definition;

    public ModulesLocataireController(LireModulesLocataireGestionnaire lecture, DefinirModulesLocataireGestionnaire definition) {
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public List<ModuleLocataireReponse> lire(@PathVariable UUID id) {
        return lecture.traiter(new LireModulesLocataireRequete(new LocataireId(id))).stream()
                .map(vue -> new ModuleLocataireReponse(vue.code(), vue.estSocle(), vue.estActif(), vue.dependances())).toList();
    }

    @PostMapping
    public ResponseEntity<Void> definir(@PathVariable UUID id, @RequestBody ModulesLocataireDemande demande) {
        definition.traiter(new DefinirModulesLocataireCommande(new LocataireId(id), demande.inactifs()));
        return ResponseEntity.noContent().build();
    }
}
