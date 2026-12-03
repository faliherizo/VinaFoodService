package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Fournisseur d'identité accepté en développement local en plus des jetons de démonstration (ST-14, ADR 0026) : émetteurs du royaume
 * (une origine chacun), adresse des clés publiques, revendication portant le sujet. Sans émetteur, seuls les jetons de démonstration
 * sont acceptés.
 */
@ConfigurationProperties("vinafood.securite.jeton.oidc")
public record ProprietesFournisseurOidc(List<String> emetteurs, String clesPubliques, String revendicationSujet) {

    public ProprietesFournisseurOidc {
        emetteurs = emetteurs == null ? List.of() : emetteurs.stream().filter(emetteur -> !emetteur.isBlank()).toList();
        revendicationSujet = Objects.requireNonNullElse(revendicationSujet, "sub");
    }

    public boolean estConfigure() {
        return !emetteurs.isEmpty() && clesPubliques != null && !clesPubliques.isBlank();
    }

    public Set<String> ensembleEmetteurs() {
        return Set.copyOf(emetteurs);
    }
}
