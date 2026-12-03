package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.DefiSecondFacteurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Issue d'un mot de passe juste : 201 et la session, ou 202 et le défi du second facteur (ADR 0045). */
public final class IssueConnexionMappeur {

    private IssueConnexionMappeur() {
    }

    public static ResponseEntity<Object> reponse(IssueConnexionVue issue) {
        return issue.session().<ResponseEntity<Object>>map(session -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(new SessionLocaleReponse(session.jeton(), session.expireLe())))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.ACCEPTED).body(new DefiSecondFacteurReponse(
                        issue.defi().orElseThrow().valeur(), issue.defi().orElseThrow().expireLe())));
    }
}
