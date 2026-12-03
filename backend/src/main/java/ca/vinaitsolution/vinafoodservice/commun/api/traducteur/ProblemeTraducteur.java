package ca.vinaitsolution.vinafoodservice.commun.api.traducteur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.ErreurChampReponse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Construit les réponses RFC 9457 : {@code title} dans la langue négociée, {@code code} stable que le client traduit,
 * {@code instance} = corrélation de la requête. Jamais de détail technique ni de valeur reçue.
 */
public final class ProblemeTraducteur {

    public static final String PREFIXE_TYPE = "urn:vinafood:probleme:";
    public static final String PREFIXE_INSTANCE = "urn:vinafood:requete:";

    private final MessageSource messages;

    public ProblemeTraducteur(MessageSource messages) {
        this.messages = messages;
    }

    public ResponseEntity<ProblemDetail> probleme(HttpStatus statut, Erreur erreur, Contexte contexte) {
        ProblemDetail probleme = ProblemDetail.forStatus(statut);
        probleme.setType(URI.create(PREFIXE_TYPE + erreur.code()));
        probleme.setTitle(messages.getMessage(erreur.code(), null, statut.getReasonPhrase(), contexte.langue()));
        probleme.setProperty("code", erreur.code());
        contexte.correlation().ifPresent(correlation -> probleme.setInstance(URI.create(PREFIXE_INSTANCE + correlation)));
        if (!erreur.champs().isEmpty()) {
            probleme.setProperty("erreurs", erreur.champs().stream()
                    .map(champ -> new ErreurChampReponse(champ.champ(), champ.code()))
                    .toList());
        }
        return ResponseEntity.status(statut).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .header("Content-Language", contexte.langue().toLanguageTag())
                .body(probleme);
    }

    /** Code du problème et, pour une validation, les erreurs par champ. */
    public record Erreur(String code, List<ErreurChamp> champs) {

        public Erreur {
            champs = List.copyOf(champs);
        }

        public static Erreur simple(String code) {
            return new Erreur(code, List.of());
        }
    }

    /** Langue de la réponse et corrélation de la requête (absente si le filtre ne l'a pas posée). */
    public record Contexte(Locale langue, Optional<String> correlation) {
    }
}
