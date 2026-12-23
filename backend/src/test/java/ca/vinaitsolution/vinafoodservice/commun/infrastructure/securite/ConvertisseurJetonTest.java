package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ProtectionFonctionsAdministratives;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.securite.ReglesAccesOrganisation;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.securite.ReglesAccesReferentiel;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** ADR 0007, ADR 0011, MT-07 : permissions résolues côté serveur pour un tenant ; revendication ignorée sauf plateforme. */
class ConvertisseurJetonTest {

    private static final UUID HULL = UUID.randomUUID();
    private static final PermissionsEffectivesVue RESOLUES = new PermissionsEffectivesVue(Set.of("referentiel.lire"),
            Map.of("organisation.lire", Set.of(HULL)));
    /** Catalogue réel de deux modules ; aucun module désactivé. */
    private static final CatalogueModules CATALOGUE = new CatalogueModules(List.of(new ReglesAccesReferentiel(), new ReglesAccesOrganisation()));
    private static final ProtectionFonctionsAdministratives SANS_PROTECTION = (locataire, permissions, preuves) -> permissions;
    private final ConvertisseurJeton convertisseur = new ConvertisseurJeton((locataire, sujet) -> RESOLUES,
            new FiltreModules(CATALOGUE, locataire -> Set.of()), SANS_PROTECTION);

    @Test
    void doitFaireDesPermissionsResoluesLesAutoritesDUnJetonDeTenant() {
        // Arrange
        Jwt jeton = jeton().claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0")
                .claim("permissions", List.of("referentiel.administrer")).build();

        // Act
        AbstractAuthenticationToken authentification = convertisseur.convert(jeton);

        // Assert
        assertThat(authentification.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("organisation.lire", "referentiel.lire");
        assertThat(authentification.getDetails()).isEqualTo(RESOLUES);
        assertThat(authentification.getName()).isEqualTo("sujet");
    }

    @Test
    void doitRetirerToutePermissionDePlateformeResolueDUnJetonDeTenant() {
        // Arrange
        ConvertisseurJeton detourne = new ConvertisseurJeton((locataire, sujet) -> new PermissionsEffectivesVue(
                Set.of("plateforme.locataires.administrer", "referentiel.lire"), Map.of()), new FiltreModules(CATALOGUE, locataire -> Set.of()),
                SANS_PROTECTION);
        Jwt jeton = jeton().claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0").build();

        // Act
        AbstractAuthenticationToken authentification = detourne.convert(jeton);

        // Assert
        assertThat(authentification.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("referentiel.lire");
    }

    @Test
    void doitNeGarderQueLesPermissionsDePlateformeDUnJetonDePlateforme() {
        // Arrange
        Jwt jeton = jeton().claim("portee", "plateforme")
                .claim("permissions", List.of("referentiel.lire", "plateforme.locataires.lire")).build();

        // Act
        AbstractAuthenticationToken authentification = convertisseur.convert(jeton);

        // Assert
        assertThat(authentification.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("plateforme.locataires.lire");
        assertThat(authentification.getDetails()).isEqualTo(PermissionsEffectivesVue.aucune());
    }

    @Test
    void doitNAccorderAucuneAutoriteAUnJetonDePlateformeSansPermission() {
        // Arrange
        Jwt jeton = jeton().claim("portee", "plateforme").build();

        // Act
        AbstractAuthenticationToken authentification = convertisseur.convert(jeton);

        // Assert
        assertThat(authentification.getAuthorities()).isEmpty();
    }

    private static Jwt.Builder jeton() {
        return Jwt.withTokenValue("jeton").header("alg", "HS256").subject("sujet")
                .issuedAt(Instant.EPOCH).expiresAt(Instant.EPOCH.plusSeconds(60));
    }

    @Test
    void doitRetirerLesPermissionsDUnModuleDesactivePourLeTenant() {
        // Arrange
        ConvertisseurJeton restreint = new ConvertisseurJeton((locataire, sujet) -> RESOLUES,
                new FiltreModules(CATALOGUE, locataire -> Set.of("organisation")), SANS_PROTECTION);
        Jwt jeton = jeton().claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0").build();

        // Act
        AbstractAuthenticationToken authentification = restreint.convert(jeton);

        // Assert
        assertThat(authentification.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("referentiel.lire");
        assertThat(authentification.getDetails()).isEqualTo(new PermissionsEffectivesVue(Set.of("referentiel.lire"), Map.of()));
    }

    @Test
    void doitTransmettreALaProtectionLesMethodesEtContextesVerifiesDeLaSession() {
        // Arrange
        Set<String> recues = new HashSet<>();
        ConvertisseurJeton protege = new ConvertisseurJeton((locataire, sujet) -> RESOLUES, new FiltreModules(CATALOGUE, locataire -> Set.of()),
                (locataire, permissions, preuves) -> {
                    recues.addAll(preuves);
                    return permissions.sans(permission -> permission.endsWith(".lire"));
                });
        Jwt jeton = jeton().claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0").claim("amr", List.of("pwd", "otp"))
                .claim("acrs", List.of("c1")).build();

        // Act
        AbstractAuthenticationToken authentification = protege.convert(jeton);

        // Assert
        assertThat(recues).containsExactlyInAnyOrder("pwd", "otp", "c1");
        assertThat(authentification.getAuthorities()).isEmpty();
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetAUnUtilisateurInconnuDuTenant() {
        // Arrange
        ConvertisseurJeton inconnu = new ConvertisseurJeton((locataire, sujet) -> PermissionsEffectivesVue.aucune(),
                new FiltreModules(CATALOGUE, locataire -> Set.of()), SANS_PROTECTION);
        Jwt jeton = jeton().claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0").build();

        // Act
        PartBudget part = ((PermissionsEffectivesVue) inconnu.convert(jeton).getDetails()).partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetAUnJetonDePlateforme() {
        // Arrange
        Jwt jeton = jeton().claim("portee", "plateforme").claim("permissions", List.of("plateforme.locataires.lire")).build();

        // Act
        PartBudget part = ((PermissionsEffectivesVue) convertisseur.convert(jeton).getDetails()).partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }
}
