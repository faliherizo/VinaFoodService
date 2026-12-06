package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.ArrayList;
import java.util.List;

/**
 * Compteurs d'un chargement comptable (VF-27) : lignes lues, importées, déjà présentes (rejeu idempotent) et lignes en quarantaine avec
 * leur motif. Invariant : lues = importées + déjà présentes + rejetées.
 */
public record BilanChargement(int lues, int importees, int dejaPresentes, List<LigneRejetee> rejetees) {

    public static final BilanChargement VIDE = new BilanChargement(0, 0, 0, List.of());

    public BilanChargement {
        rejetees = List.copyOf(rejetees);
        if (importees < 0 || dejaPresentes < 0 || lues != importees + dejaPresentes + rejetees.size()) {
            throw new IllegalArgumentException("Bilan de chargement incohérent");
        }
    }

    public BilanChargement importee() {
        return new BilanChargement(lues + 1, importees + 1, dejaPresentes, rejetees);
    }

    public BilanChargement dejaPresente() {
        return new BilanChargement(lues + 1, importees, dejaPresentes + 1, rejetees);
    }

    public BilanChargement rejetee(LigneRejetee ligne) {
        List<LigneRejetee> toutes = new ArrayList<>(rejetees);
        toutes.add(ligne);
        return new BilanChargement(lues + 1, importees, dejaPresentes, toutes);
    }
}
