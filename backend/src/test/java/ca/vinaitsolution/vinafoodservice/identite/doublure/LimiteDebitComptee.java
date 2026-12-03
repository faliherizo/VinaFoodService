package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure de la limite de débit (suite de contrat) : quota fixe par clé, sans fenêtre ; enregistre les clés présentées. */
public final class LimiteDebitComptee implements LimiteDebit {

    private final int maximum;
    private final Map<CleDebit, Integer> demandes = new HashMap<>();

    public LimiteDebitComptee(int maximum) {
        this.maximum = maximum;
    }

    @Override
    public Optional<Duration> consommer(CleDebit cle) {
        int deja = demandes.getOrDefault(cle, 0);
        if (deja >= maximum) {
            return Optional.of(Duration.ofSeconds(30));
        }
        demandes.put(cle, deja + 1);
        return Optional.empty();
    }

    /** Épuise le quota de cette clé. */
    public void epuiser(CleDebit cle) {
        demandes.put(cle, maximum);
    }

    public boolean aCompte(CleDebit cle) {
        return demandes.containsKey(cle);
    }
}
