package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReinitialiserSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReinitialiserSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** L'administrateur des accès retire le second facteur d'un utilisateur (appareil perdu, ADR 0045). */
@RestController
@RequestMapping(RoleController.ACCES + "/utilisateurs")
public class SecondFacteurAdministrationController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ReinitialiserSecondFacteurGestionnaire reinitialisation;

    public SecondFacteurAdministrationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                                 ReinitialiserSecondFacteurGestionnaire reinitialisation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.reinitialisation = reinitialisation;
    }

    @DeleteMapping("/{id}/second-facteur")
    public ResponseEntity<Void> reinitialiser(@PathVariable UUID id) {
        reinitialisation.traiter(new ReinitialiserSecondFacteurCommande(contexte.locataireId(), new UtilisateurId(id),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
