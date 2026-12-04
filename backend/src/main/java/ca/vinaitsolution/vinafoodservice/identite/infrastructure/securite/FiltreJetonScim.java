package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Authentifie le client SCIM par le jeton porteur de son tenant (ADR 0111). Un jeton absent ou refusé laisse la requête anonyme : la
 * chaîne SCIM la refuse (401) sans dire pourquoi. Le tenant entre au contexte du journal, le client sous le sujet {@code scim}.
 */
public class FiltreJetonScim extends OncePerRequestFilter {

    public static final String SUJET = "scim";
    static final String PREFIXE = "Bearer ";

    private final VerifierJetonScimGestionnaire verification;

    public FiltreJetonScim(VerifierJetonScimGestionnaire verification) {
        this.verification = verification;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        Optional<LocataireId> locataire = Optional.ofNullable(requete.getHeader(HttpHeaders.AUTHORIZATION))
                .filter(entete -> entete.regionMatches(true, 0, PREFIXE, 0, PREFIXE.length()))
                .flatMap(entete -> verification.traiter(new VerifierJetonScimRequete(entete.substring(PREFIXE.length()).strip())));
        if (locataire.isEmpty()) {
            chaine.doFilter(requete, reponse);
            return;
        }
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new AuthentificationScim(locataire.get()));
        SecurityContextHolder.setContext(contexte);
        try (ContexteJournal.Portee tenant = ContexteJournal.locataire(locataire.get().valeur().toString());
             ContexteJournal.Portee client = ContexteJournal.utilisateur(SUJET)) {
            chaine.doFilter(requete, reponse);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
