package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ProtectionFonctionsAdministratives;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ResolutionPermissions;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Autorités = permissions élémentaires (ADR 0007), jamais des rôles.
 * <ul>
 *   <li>Jeton de tenant : permissions <b>résolues côté serveur</b> (rôles et attributions du tenant, MT-07) ; la revendication
 *   {@code permissions} du jeton est ignorée — une révocation prend effet à la requête suivante. La portée par installation
 *   est jointe aux détails de l'authentification ({@link PermissionsEffectivesVue}).</li>
 *   <li>Les permissions des modules désactivés pour le tenant sont retirées (MT-10 a, ADR 0019).</li>
 *   <li>Sans preuve de second facteur ({@code amr}, {@code acrs}), les permissions administratives sont retirées si le tenant
 *   l'exige (ENF-10, ADR 0111).</li>
 *   <li>Jeton de plateforme : seules ses permissions {@code plateforme.*} (ADR 0011).</li>
 * </ul>
 */
public class ConvertisseurJeton implements Converter<Jwt, AbstractAuthenticationToken> {

    private final ResolutionPermissions resolution;
    private final FiltreModules filtre;
    private final ProtectionFonctionsAdministratives protection;

    public ConvertisseurJeton(ResolutionPermissions resolution, FiltreModules filtre, ProtectionFonctionsAdministratives protection) {
        this.resolution = resolution;
        this.filtre = filtre;
        this.protection = protection;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jeton) {
        return ValidateurLocataire.estPlateforme(jeton) ? plateforme(jeton) : tenant(jeton);
    }

    private static AbstractAuthenticationToken plateforme(Jwt jeton) {
        List<SimpleGrantedAuthority> permissions = Optional.ofNullable(
                        jeton.getClaimAsStringList(RevendicationsJeton.PERMISSIONS))
                .orElse(List.of()).stream()
                .filter(permission -> permission.startsWith(RevendicationsJeton.PREFIXE_PLATEFORME))
                .map(SimpleGrantedAuthority::new)
                .toList();
        JwtAuthenticationToken authentification = new JwtAuthenticationToken(jeton, permissions, jeton.getSubject());
        authentification.setDetails(PermissionsEffectivesVue.aucune());
        return authentification;
    }

    private AbstractAuthenticationToken tenant(Jwt jeton) {
        LocataireId locataire = new LocataireId(UUID.fromString(jeton.getClaimAsString(RevendicationsJeton.LOCATAIRE)));
        PermissionsEffectivesVue effectives = protection.proteger(locataire,
                filtre.restreindre(locataire, resolution.permissions(locataire, jeton.getSubject())), preuves(jeton));
        List<SimpleGrantedAuthority> permissions = effectives.toutesPortees().stream()
                .filter(permission -> !permission.startsWith(RevendicationsJeton.PREFIXE_PLATEFORME))
                .sorted().map(SimpleGrantedAuthority::new).toList();
        JwtAuthenticationToken authentification = new JwtAuthenticationToken(jeton, permissions, jeton.getSubject());
        authentification.setDetails(effectives);
        return authentification;
    }

    /** Méthodes ({@code amr}) et contextes ({@code acrs}) d'authentification vérifiés de la session. */
    private static Set<String> preuves(Jwt jeton) {
        Set<String> preuves = new HashSet<>();
        Optional.ofNullable(jeton.getClaimAsStringList(RevendicationsJeton.METHODES_VERIFIEES)).ifPresent(preuves::addAll);
        Optional.ofNullable(jeton.getClaimAsStringList(RevendicationsJeton.CONTEXTES_AUTHENTIFICATION)).ifPresent(preuves::addAll);
        return Set.copyOf(preuves);
    }
}
