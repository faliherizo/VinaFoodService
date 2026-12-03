package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.SessionReponse;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireSessionRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireSessionGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Session de l'utilisateur (MT-06 a, règle 1) : de quoi composer menus et tableau de bord côté client. */
@RestController
public class SessionController {

    private final ContexteLocataire contexte;
    private final LireSessionGestionnaire session;

    public SessionController(ContexteLocataire contexte, LireSessionGestionnaire session) {
        this.contexte = contexte;
        this.session = session;
    }

    @GetMapping("/api/v1/configuration/session")
    public SessionReponse lire() {
        return session.traiter(new LireSessionRequete(contexte.locataireId()))
                .map(vue -> new SessionReponse(vue.sujet(), vue.permissions(), vue.indicateurs())).orElseThrow();
    }
}
