package ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Serveur comptable simulé des tirs de mesure (VF-41, ADR 0169 ; profil {@code perf} seulement) : lignes rendues par lecture
 * (budgets, factures, paiements ; au plus 5 000 chacune, le plafond du port), centres de coûts distincts parmi les budgets, et
 * latence simulée de chaque appel. Défauts : 200 budgets sur 20 centres, 200 factures, 200 paiements, 50 ms.
 */
@ConfigurationProperties("vinafood.integration.comptable.simulation")
public record ProprietesSimulationComptable(int budgets, int centres, int factures, int paiements, Duration latence) {

    private static final int LIGNES_PAR_DEFAUT = 200;
    private static final int CENTRES_PAR_DEFAUT = 20;
    private static final int LIGNES_MAXIMUM = 5_000;

    public ProprietesSimulationComptable {
        budgets = borner(budgets, LIGNES_PAR_DEFAUT);
        centres = borner(centres, CENTRES_PAR_DEFAUT);
        factures = borner(factures, LIGNES_PAR_DEFAUT);
        paiements = borner(paiements, LIGNES_PAR_DEFAUT);
        latence = latence == null || latence.isNegative() ? Duration.ofMillis(50) : latence;
    }

    private static int borner(int valeur, int parDefaut) {
        return valeur <= 0 ? parDefaut : Math.min(valeur, LIGNES_MAXIMUM);
    }
}
