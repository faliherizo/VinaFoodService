package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.ProfilDemonstrationReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionDemonstrationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionDemonstrationReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionDemonstrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerProfilsDemonstrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerProfilsDemonstrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionDemonstrationVue;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Connexion de démonstration (ADR 0018), en profils local et test seulement : profils proposés, ouverture d'une session. */
@RestController
@Profile({"local", "test"})
@RequestMapping("/api/v1/developpement")
public class SessionDemonstrationController {

    private final ListerProfilsDemonstrationGestionnaire profils;
    private final OuvrirSessionDemonstrationGestionnaire ouverture;

    public SessionDemonstrationController(ListerProfilsDemonstrationGestionnaire profils, OuvrirSessionDemonstrationGestionnaire ouverture) {
        this.profils = profils;
        this.ouverture = ouverture;
    }

    @GetMapping("/profils")
    public List<ProfilDemonstrationReponse> profils() {
        return profils.traiter(new ListerProfilsDemonstrationRequete()).stream()
                .map(profil -> new ProfilDemonstrationReponse(profil.code(), profil.libelles(), profil.portee())).toList();
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionDemonstrationReponse ouvrir(@RequestBody SessionDemonstrationDemande demande) {
        SessionDemonstrationVue session = ouverture.traiter(new OuvrirSessionDemonstrationCommande(demande.profil()));
        return new SessionDemonstrationReponse(session.jeton(), session.expireLe());
    }
}
