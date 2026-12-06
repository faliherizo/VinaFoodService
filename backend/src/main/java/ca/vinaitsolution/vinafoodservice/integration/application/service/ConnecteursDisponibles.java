package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registre des stratégies d'échange offertes (ADR 0157) : les implémentations de {@link ConnecteurFournisseur} publiées par
 * l'infrastructure, par code de protocole. Le tenant choisit parmi elles ; aucun fournisseur n'est nommé par le code.
 */
public class ConnecteursDisponibles {

    public static final String PROTOCOLE_INCONNU = "integration.echanges.protocole-inconnu";
    public static final String ADRESSE_REQUISE = "integration.echanges.adresse-requise";

    private final Map<CodeProtocole, ConnecteurFournisseur> parCode;

    public ConnecteursDisponibles(List<ConnecteurFournisseur> strategies) {
        this.parCode = strategies.stream().collect(Collectors.toUnmodifiableMap(ConnecteurFournisseur::protocole, Function.identity()));
    }

    /** Codes offerts, triés. */
    public List<String> codes() {
        return parCode.keySet().stream().map(CodeProtocole::code).sorted().toList();
    }

    public Optional<ConnecteurFournisseur> pour(CodeProtocole protocole) {
        return Optional.ofNullable(parCode.get(protocole));
    }

    /** @throws ValidationEchouee sur le champ {@code protocole} si aucune stratégie n'a ce code */
    public ConnecteurFournisseur exiger(CodeProtocole protocole) {
        return pour(protocole).orElseThrow(() -> ValidationEchouee.surLeChamp("protocole", PROTOCOLE_INCONNU));
    }
}
