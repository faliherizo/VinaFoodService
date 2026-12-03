package ca.vinaitsolution.vinafoodservice.identite.infrastructure.annuaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SecretsAnnuaire;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Secrets des comptes de service des annuaires, fournis par le coffre ({@code VINAFOOD_ANNUAIRE_COMPTES_SERVICE}, ADR 0045), indexés
 * par tenant : un tenant ne peut désigner que le sien. Jamais en base, jamais rendus par l'API, jamais dans un {@code toString()}.
 */
public class SecretsAnnuaireAdaptateur implements SecretsAnnuaire {

    private final Map<UUID, String> secrets;

    public SecretsAnnuaireAdaptateur(Map<UUID, String> secrets) {
        this.secrets = Map.copyOf(secrets);
    }

    @Override
    public boolean estConfigure(LocataireId locataire) {
        return secret(locataire).isPresent();
    }

    /** Secret du compte de service de ce tenant ; à ne remettre qu'à la liaison LDAPS. */
    public Optional<String> secret(LocataireId locataire) {
        return Optional.ofNullable(secrets.get(locataire.valeur())).filter(secret -> !secret.isEmpty());
    }

    @Override
    public String toString() {
        return "SecretsAnnuaireAdaptateur[" + secrets.size() + " secret(s)]";
    }
}
