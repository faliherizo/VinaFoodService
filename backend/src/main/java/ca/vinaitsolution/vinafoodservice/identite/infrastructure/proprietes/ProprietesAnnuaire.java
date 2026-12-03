package ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Annuaires des organismes (ADR 0045) : secrets des comptes de service fournis par le coffre ({@code VINAFOOD_ANNUAIRE_COMPTES_SERVICE},
 * objet JSON {@code {"<UUID du tenant>": "<secret>"}}), réseaux où un annuaire peut se trouver (destinations du tunnel IPsec, SSRF)
 * et ports LDAPS permis (636 et 3269, catalogue global, par défaut), délais de connexion et de réponse, liaisons simultanées et attente d'un permis. Jamais de secret dans {@code toString()}.
 */
@ConfigurationProperties("vinafood.annuaire")
public record ProprietesAnnuaire(String comptesService, List<String> reseauxPermis, List<Integer> portsPermis, Duration delaiConnexion,
                                 Duration delaiReponse, Integer liaisonsSimultanees, Duration attenteLiaison) {

    static final List<Integer> PORTS_LDAPS = List.of(636, 3269);

    public ProprietesAnnuaire {
        comptesService = Objects.requireNonNullElse(comptesService, "");
        reseauxPermis = Objects.requireNonNullElse(reseauxPermis, List.<String>of()).stream().filter(reseau -> !reseau.isBlank()).toList();
        portsPermis = portsPermis == null || portsPermis.isEmpty() ? PORTS_LDAPS : List.copyOf(portsPermis);
        delaiConnexion = Objects.requireNonNullElse(delaiConnexion, Duration.ofSeconds(3));
        delaiReponse = Objects.requireNonNullElse(delaiReponse, Duration.ofSeconds(5));
        liaisonsSimultanees = Objects.requireNonNullElse(liaisonsSimultanees, 8);
        attenteLiaison = Objects.requireNonNullElse(attenteLiaison, Duration.ofMillis(200));
    }

    @Override
    public String toString() {
        return "ProprietesAnnuaire[comptesService=***, reseauxPermis=" + reseauxPermis + ", portsPermis=" + portsPermis + "]";
    }
}
