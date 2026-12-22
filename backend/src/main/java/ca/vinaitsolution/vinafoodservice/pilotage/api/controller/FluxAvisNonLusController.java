package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AvisNonLusReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.SuivreAvisNonLusRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.SuivreAvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.FluxAvisSature;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Flux du nombre de mes avis non lus (VF-77, ADR 0194) : {@code text/event-stream} lu par {@code fetch}, avec le jeton porteur comme
 * toute requête (jamais dans l'adresse). Événement {@value #EVENEMENT} de donnée {@code {"nonLus": n}}, rien d'autre ; battement par
 * commentaire. Le flux se termine à l'expiration du jeton, au plus tard après 15 minutes ; 429 si la limite de flux est atteinte.
 * Nginx ne retient pas les trames ({@code X-Accel-Buffering: no}).
 */
@RestController
public class FluxAvisNonLusController {

    static final String EVENEMENT = "non-lus";
    static final String BATTEMENT = "battement";
    /** Borne du conteneur, au-delà de la fin fixée par le gestionnaire : le flux n'est jamais ouvert sans limite. */
    static final long DELAI_CONTENEUR_MS = SuivreAvisNonLusGestionnaire.DUREE_MAXIMALE.plusMinutes(1).toMillis();

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final SuivreAvisNonLusGestionnaire suivi;

    public FluxAvisNonLusController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ContexteSession session,
                                    SuivreAvisNonLusGestionnaire suivi) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.session = session;
        this.suivi = suivi;
    }

    @GetMapping(path = AvisAlertesController.AVIS + "/non-lus/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(operationId = "suivreMesAvisAlertesNonLus",
            summary = "Flux du nombre de mes avis d'alertes non lus, poussé à chaque avis émis ou lu (EF-47)")
    @ApiResponse(responseCode = "200", description = "Événements « non-lus » de donnée {\"nonLus\": n}, commentaires de battement",
            content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE, schema = @Schema(implementation = AvisNonLusReponse.class)))
    @ApiResponse(responseCode = "429", description = "Limite de flux atteinte (pilotage.avis.flux-sature), Retry-After",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<SseEmitter> suivre() {
        SseEmitter emetteur = new SseEmitter(DELAI_CONTENEUR_MS);
        FluxAvisNonLus.Abonnement abonnement = suivi.traiter(new SuivreAvisNonLusRequete(contexte.locataireId(), utilisateur.acteur(),
                session.expireLe()), new RecepteurSse(emetteur)).orElseThrow(FluxAvisSature::new);
        emetteur.onCompletion(abonnement::fermer);
        emetteur.onTimeout(abonnement::fermer);
        emetteur.onError(erreur -> abonnement.fermer());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Accel-Buffering", "no").body(emetteur);
    }

    /** Écrit les événements du flux ; une écriture impossible (client parti) remonte et ferme le flux. */
    record RecepteurSse(SseEmitter emetteur) implements FluxAvisNonLus.Recepteur {

        @Override
        public void nonLus(long nombre) {
            envoyer(SseEmitter.event().name(EVENEMENT).data(new AvisNonLusReponse(nombre), MediaType.APPLICATION_JSON));
        }

        @Override
        public void battement() {
            envoyer(SseEmitter.event().comment(BATTEMENT));
        }

        @Override
        public void terminer() {
            emetteur.complete();
        }

        private void envoyer(SseEmitter.SseEventBuilder evenement) {
            try {
                emetteur.send(evenement);
            } catch (IOException parti) {
                throw new UncheckedIOException(parti);
            }
        }
    }
}
