package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.FermetureInstallationDemande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Fermeture d'une installation à une date (MT-03) ; ses affectations ouvertes se terminent ce jour-là (VF-01d). */
@RestController
public class FermetureInstallationController {

    static final String DATE_REQUISE = "organisation.installation.date-requise";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final FermerInstallationGestionnaire fermeture;

    public FermetureInstallationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                           FermerInstallationGestionnaire fermeture) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.fermeture = fermeture;
    }

    @PostMapping("/api/v1/installations/{id}/fermeture")
    public ResponseEntity<Void> fermer(@PathVariable UUID id, @RequestBody FermetureInstallationDemande demande) {
        fermeture.traiter(new FermerInstallationCommande(contexte.locataireId(), new InstallationId(id),
                Optional.ofNullable(demande.date())
                        .orElseThrow(() -> ValidationEchouee.surLeChamp("date", DATE_REQUISE)), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
