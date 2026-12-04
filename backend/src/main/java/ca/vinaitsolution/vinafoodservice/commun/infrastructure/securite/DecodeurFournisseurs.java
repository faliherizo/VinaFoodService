package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RattachementIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Jeton du fournisseur d'identité d'un tenant (MT-12 a, ADR 0036). L'émetteur annoncé désigne le fournisseur <b>actif</b> inscrit par
 * l'éditeur ; signature, émetteur, audience et expiration sont vérifiés avec lui ; le <b>tenant s'en déduit</b>, jamais du jeton. Le
 * jeton rendu ne garde que des revendications établies ici : celles du fournisseur ({@code portee}, {@code permissions}) ne donnent rien.
 * Seules ses preuves d'authentification ({@code amr}, {@code acrs}, listes de chaînes) sont recopiées : elles prouvent le second
 * facteur exigé pour l'administration (ADR 0111) et n'accordent rien d'autre. Un jeton d'un autre émetteur est confié au décodeur
 * par défaut.
 */
public class DecodeurFournisseurs implements JwtDecoder {

    static final String LOCATAIRE_CONTRADICTOIRE = "Tenant contradictoire";
    private static final long CACHE_MS = Duration.ofMinutes(5).toMillis();
    private static final long ATTENTE_MS = Duration.ofSeconds(5).toMillis();
    private static final long RELECTURE_MINIMALE_MS = Duration.ofSeconds(30).toMillis();
    private static final List<String> PREUVES = List.of(RevendicationsJeton.METHODES_VERIFIEES,
            RevendicationsJeton.CONTEXTES_AUTHENTIFICATION);

    private final FournisseursIdentite fournisseurs;
    private final RattachementIdentite rattachement;
    private final AccesReseauFournisseur reseau;
    private final JwtDecoder defaut;
    private final Map<FournisseurIdentiteVue, JwtDecoder> decodeurs = new ConcurrentHashMap<>();

    public DecodeurFournisseurs(FournisseursIdentite fournisseurs, RattachementIdentite rattachement, AccesReseauFournisseur reseau,
                                JwtDecoder defaut) {
        this.fournisseurs = Objects.requireNonNull(fournisseurs, "fournisseurs");
        this.rattachement = Objects.requireNonNull(rattachement, "rattachement");
        this.reseau = Objects.requireNonNull(reseau, "reseau");
        this.defaut = Objects.requireNonNull(defaut, "defaut");
    }

    @Override
    public Jwt decode(String jeton) {
        String emetteur = LectureEmetteur.lire(jeton);
        Optional<FournisseurIdentiteVue> fournisseur = emetteur.isEmpty() ? Optional.empty() : fournisseurs.actifParEmetteur(emetteur);
        return fournisseur.map(trouve -> duTenant(trouve, jeton)).orElseGet(() -> defaut.decode(jeton));
    }

    private Jwt duTenant(FournisseurIdentiteVue fournisseur, String jeton) {
        Jwt verifie = decodeur(fournisseur).decode(jeton);
        String locataire = fournisseur.locataire().valeur().toString();
        String annonce = verifie.getClaimAsString(RevendicationsJeton.LOCATAIRE);
        if (annonce != null && !annonce.equals(locataire)) {
            throw new BadJwtException(LOCATAIRE_CONTRADICTOIRE);
        }
        IdentiteExterneVue identite = new IdentiteExterneVue(fournisseur.emetteur(),
                verifie.getClaimAsString(fournisseur.revendicationSujet()));
        String sujet = rattachement.sujet(fournisseur.locataire(), identite)
                .orElse(RevendicationsJeton.PREFIXE_NON_RATTACHE + identite.sujet());
        return Jwt.withTokenValue(jeton).headers(entetes -> entetes.putAll(verifie.getHeaders()))
                .claim(RevendicationsJeton.EMETTEUR, fournisseur.emetteur()).claim(RevendicationsJeton.LOCATAIRE, locataire)
                .claim(RevendicationsJeton.SUJET_EXTERNE, identite.sujet())
                .claims(revendications -> PREUVES.forEach(nom -> preuves(verifie, nom).ifPresent(liste -> revendications.put(nom, liste))))
                .subject(sujet).expiresAt(verifie.getExpiresAt()).build();
    }

    /** Preuve du fournisseur : liste de chaînes, ou chaîne seule ({@code amr} d'un jeton v1) ; toute autre forme est ignorée. */
    static Optional<List<String>> preuves(Jwt verifie, String nom) {
        Object valeur = verifie.getClaims().get(nom);
        if (valeur instanceof String seule) {
            return Optional.of(List.of(seule));
        }
        if (valeur instanceof List<?> liste && liste.stream().allMatch(String.class::isInstance)) {
            return Optional.of(liste.stream().map(String.class::cast).toList());
        }
        return Optional.empty();
    }

    /** Un décodeur par définition de fournisseur : une modification de l'éditeur vaut dès la requête suivante. */
    private JwtDecoder decodeur(FournisseurIdentiteVue fournisseur) {
        decodeurs.keySet().removeIf(connu -> connu.locataire().equals(fournisseur.locataire()) && !connu.equals(fournisseur));
        return decodeurs.computeIfAbsent(fournisseur, this::nouveau);
    }

    private JwtDecoder nouveau(FournisseurIdentiteVue fournisseur) {
        JWKSource<SecurityContext> cles = JWKSourceBuilder.create(adresse(fournisseur), reseau).cache(CACHE_MS, ATTENTE_MS)
                .refreshAheadCache(false).rateLimited(RELECTURE_MINIMALE_MS).build();
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withJwkSource(cles).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(fournisseur.emetteur()),
                new ValidateurExpiration(), ValidateurAudience.obligatoire(fournisseur.audience()),
                new ValidateurSujet(fournisseur.revendicationSujet())));
        return decodeur;
    }

    private static URL adresse(FournisseurIdentiteVue fournisseur) {
        try {
            return URI.create(fournisseur.adresseCles()).toURL();
        } catch (MalformedURLException | IllegalArgumentException invalide) {
            throw new BadJwtException("Adresse des clés invalide", invalide);
        }
    }
}
