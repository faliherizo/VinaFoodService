package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.AttributionReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouvelleAttributionDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AccesMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AttribuerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AttribuerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerAttributionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerAttributionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Attributions d'un utilisateur : liste, attribution d'un rôle (tenant ou installation) par une autre personne (MT-07, ADR 0037). */
@RestController
@RequestMapping(AttributionController.CHEMIN)
public class AttributionController {

    static final String CHEMIN = UtilisateurController.CHEMIN + "/{id}/attributions";
    static final String ROLE_REQUIS = "identite.attribution.role-requis";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AttribuerRoleGestionnaire attribution;
    private final ListerAttributionsGestionnaire liste;

    public AttributionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                 AttribuerRoleGestionnaire attribution, ListerAttributionsGestionnaire liste) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.attribution = attribution;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<AttributionReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerAttributionsRequete(contexte.locataireId(), new UtilisateurId(id))).stream()
                .map(AccesMappeur::attribution).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> attribuer(@PathVariable UUID id,
                                                            @RequestBody NouvelleAttributionDemande demande) {
        UUID role = Optional.ofNullable(demande.roleId())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("roleId", ROLE_REQUIS));
        AttributionId attribuee = attribution.traiter(new AttribuerRoleCommande(contexte.locataireId(),
                utilisateur.acteur(), new UtilisateurId(id), new RoleId(role), Optional.ofNullable(demande.installationId())));
        return ResponseEntity.created(URI.create(UtilisateurController.CHEMIN + "/" + id + "/attributions/"
                + attribuee.valeur())).body(new IdentifiantCreeReponse(attribuee.valeur()));
    }
}
