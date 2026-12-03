package ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Profils de la connexion de démonstration (ADR 0018), déclarés par le profil local : aucun profil n'est figé dans le code. Un
 * profil désigne un tenant (sujet dont les rôles donnent les permissions, MT-07) ou, sans tenant, la portée plateforme et ses
 * permissions {@code plateforme.*} (ADR 0011).
 */
@ConfigurationProperties("vinafood.developpement.connexion")
public record ProprietesConnexionDemonstration(Duration duree, List<Profil> profils) {

    public ProprietesConnexionDemonstration {
        duree = Objects.requireNonNullElse(duree, Duration.ofHours(8));
        profils = profils == null ? List.of() : List.copyOf(profils);
    }

    /** Profil déclaré : code, libellés par langue, sujet, tenant (vide : plateforme) et permissions de plateforme. */
    public record Profil(String code, Map<String, String> libelles, String sujet, String locataire, List<String> permissionsPlateforme) {

        public Profil {
            libelles = libelles == null ? Map.of() : Map.copyOf(libelles);
            permissionsPlateforme = permissionsPlateforme == null ? List.of() : List.copyOf(permissionsPlateforme);
        }

        public boolean estPlateforme() {
            return locataire == null || locataire.isBlank();
        }
    }
}
