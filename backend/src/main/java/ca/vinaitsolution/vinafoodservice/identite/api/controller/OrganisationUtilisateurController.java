package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.OrganisationUtilisateurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.OrganisationUtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.OrganisationUtilisateurMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireOrganisationUtilisateurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Organisation pour laquelle travaille un utilisateur du tenant (VF-01c, ADR 0101, 0201) : le donneur d'ordre ou une organisation
 * partenaire, datée par le serveur ; la fin du rattachement retire tout accès.
 */
@RestController
@RequestMapping(OrganisationUtilisateurController.CHEMIN)
public class OrganisationUtilisateurController {

    static final String CHEMIN = UtilisateurController.CHEMIN + "/{id}/organisation";

    private final ContexteLocataire contexte;
    private final DefinirOrganisationUtilisateurGestionnaire definition;
    private final RetirerOrganisationUtilisateurGestionnaire retrait;
    private final LireOrganisationUtilisateurGestionnaire lecture;

    public OrganisationUtilisateurController(ContexteLocataire contexte, DefinirOrganisationUtilisateurGestionnaire definition,
                                             RetirerOrganisationUtilisateurGestionnaire retrait, LireOrganisationUtilisateurGestionnaire lecture) {
        this.contexte = contexte;
        this.definition = definition;
        this.retrait = retrait;
        this.lecture = lecture;
    }

    @GetMapping
    public OrganisationUtilisateurReponse lireOrganisation(@PathVariable UUID id) {
        return OrganisationUtilisateurMappeur.reponse(lecture.traiter(new LireOrganisationUtilisateurRequete(contexte.locataireId(),
                new UtilisateurId(id))));
    }

    @PutMapping
    public ResponseEntity<Void> definirOrganisation(@PathVariable UUID id, @RequestBody OrganisationUtilisateurDemande demande) {
        definition.traiter(new DefinirOrganisationUtilisateurCommande(contexte.locataireId(), new UtilisateurId(id),
                OrganisationUtilisateurMappeur.cible(demande)));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> retirerOrganisation(@PathVariable UUID id) {
        retrait.traiter(new RetirerOrganisationUtilisateurCommande(contexte.locataireId(), new UtilisateurId(id)));
        return ResponseEntity.noContent().build();
    }
}
