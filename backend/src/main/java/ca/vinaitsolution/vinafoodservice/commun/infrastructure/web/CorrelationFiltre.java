package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Identifiant de corrélation de chaque requête, renvoyé dans {@code X-Request-Id} (et dans {@code instance} des erreurs).
 * Une valeur reçue n'est reprise que si elle est sûre (format restreint) ; sinon une nouvelle est générée. Placé avant la
 * sécurité pour que les refus 401/403 en portent un aussi. Posé aussi dans le contexte du journal (MT-02 bis).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFiltre extends OncePerRequestFilter {

    public static final String ENTETE = "X-Request-Id";
    private static final Pattern FORMAT_SUR = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private final GenerateurIdentifiant generateur;

    public CorrelationFiltre(GenerateurIdentifiant generateur) {
        this.generateur = generateur;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        String correlation = Optional.ofNullable(requete.getHeader(ENTETE))
                .filter(valeur -> FORMAT_SUR.matcher(valeur).matches())
                .orElseGet(() -> generateur.nouveau().toString());
        reponse.setHeader(ENTETE, correlation);
        try (ContexteJournal.Portee portee = ContexteJournal.correlation(correlation)) {
            chaine.doFilter(requete, reponse);
        }
    }
}
