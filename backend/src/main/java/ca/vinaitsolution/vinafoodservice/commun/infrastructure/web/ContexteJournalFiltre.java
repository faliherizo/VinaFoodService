package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

/**
 * Tenant (ou portée plateforme) et sujet du jeton authentifié dans le contexte du journal (MT-02 bis, règle 2) et, pour les SLI par
 * tenant, dans un attribut de la requête (ST-12 b) ; inséré dans la
 * chaîne de sécurité juste après l'authentification. Une requête anonyme ou refusée n'a que sa corrélation.
 */
public class ContexteJournalFiltre extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        Optional<Jwt> jeton = Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance).map(authentification -> ((JwtAuthenticationToken) authentification).getToken());
        if (jeton.isEmpty()) {
            chaine.doFilter(requete, reponse);
            return;
        }
        String portee = Objects.requireNonNullElse(jeton.get().getClaimAsString(RevendicationsJeton.LOCATAIRE),
                RevendicationsJeton.PORTEE_PLATEFORME);
        requete.setAttribute(ConventionRequetesParLocataire.ATTRIBUT, portee);
        try (ContexteJournal.Portee locataire = ContexteJournal.locataire(portee);
             ContexteJournal.Portee utilisateur = ContexteJournal.utilisateur(Objects.requireNonNullElse(jeton.get().getSubject(), "inconnu"))) {
            chaine.doFilter(requete, reponse);
        }
    }
}
