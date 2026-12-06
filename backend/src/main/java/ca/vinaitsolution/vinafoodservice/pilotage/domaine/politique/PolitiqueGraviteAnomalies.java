package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;

/**
 * Gravité des saisies incohérentes et des modifications tardives (EF-63) : invariants du domaine. Une saisie incohérente fausse à
 * coup sûr ce qui la lit : critique. Une saisie tardive avertit à trois fois le délai admis, informe en deçà.
 */
public final class PolitiqueGraviteAnomalies {

    private PolitiqueGraviteAnomalies() {
    }

    public static GraviteAlerte incoherence() {
        return GraviteAlerte.CRITIQUE;
    }

    public static GraviteAlerte tardive(long delaiJours, int seuil) {
        return delaiJours >= 3L * seuil ? GraviteAlerte.AVERTISSEMENT : GraviteAlerte.INFORMATION;
    }
}
