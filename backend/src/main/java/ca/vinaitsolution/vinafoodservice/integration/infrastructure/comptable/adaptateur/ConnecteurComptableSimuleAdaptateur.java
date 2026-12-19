package ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesSimulationComptable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Serveur comptable simulé (protocole {@value #CODE}, VF-41, ADR 0169), assemblé sous le profil {@code perf} seulement : aucun appel
 * réseau, des volumes FICTIFS déterministes et une latence par appel, pour mesurer l'import, la quarantaine et la boîte d'envoi sans
 * système externe. Une lecture « depuis » un instant rend la moitié des lignes (modifications partielles) ; une lecture complète rend
 * tout. Les budgets portent les centres {@code CC-SIM-0001} et suivants ; les factures visent des commandes inconnues (quarantaine).
 */
public class ConnecteurComptableSimuleAdaptateur implements PasserelleComptable {

    public static final String CODE = "simulation";
    static final String FOURNISSEUR = "FRN-SIM-01";
    private static final int MOIS = 12;
    private static final BigDecimal MENSUEL = new BigDecimal("1800.00");
    private static final BigDecimal MONTANT = new BigDecimal("125.40");
    private static final String DEVISE = "CAD";

    private final Horloge horloge;
    private final ProprietesSimulationComptable proprietes;

    public ConnecteurComptableSimuleAdaptateur(Horloge horloge, ProprietesSimulationComptable proprietes) {
        this.horloge = horloge;
        this.proprietes = proprietes;
    }

    @Override
    public CodeProtocole protocole() {
        return new CodeProtocole(CODE);
    }

    @Override
    public boolean exigeAdresse() {
        return false;
    }

    @Override
    public List<BudgetExterneVue> budgets(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        attendre();
        int exercice = horloge.aujourdhui().getYear();
        List<BigDecimal> montants = Collections.nCopies(MOIS, MENSUEL);
        return rangs(proprietes.budgets(), depuis).mapToObj(rang -> new BudgetExterneVue("BUD-SIM-%05d".formatted(rang),
                "CC-SIM-%04d".formatted(rang % proprietes.centres() + 1), exercice, montants, DEVISE)).toList();
    }

    @Override
    public List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        attendre();
        LocalDate date = horloge.aujourdhui().minusDays(1);
        return rangs(proprietes.factures(), depuis).mapToObj(rang -> new FactureExterneVue("FAC-SIM-%05d".formatted(rang), FOURNISSEUR,
                new FactureExterneVue.PieceFactureExterne("F-SIM-%05d".formatted(rang), date, "C-SIM-%05d".formatted(rang), DEVISE),
                List.of(new FactureExterneVue.ArticleFactureExterne("MAT-SIM-01", BigDecimal.ONE, MONTANT)))).toList();
    }

    @Override
    public List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        attendre();
        LocalDate date = horloge.aujourdhui();
        return rangs(proprietes.paiements(), depuis).mapToObj(rang -> new PaiementExterneVue("PAI-SIM-%05d".formatted(rang), FOURNISSEUR,
                "F-SIM-%05d".formatted(rang), date, MONTANT)).toList();
    }

    @Override
    public void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture) {
        attendre();
    }

    @Override
    public void tester(ConnecteurComptable connecteur) {
        attendre();
    }

    /** Toutes les lignes, ou la moitié paire quand la lecture part d'un instant. */
    private static IntStream rangs(int lignes, Optional<Instant> depuis) {
        IntStream tous = IntStream.rangeClosed(1, lignes);
        return depuis.isPresent() ? tous.filter(rang -> rang % 2 == 0) : tous;
    }

    /** Latence simulée du système comptable ; une interruption est un échange échoué, comme une coupure réseau. */
    private void attendre() {
        try {
            Thread.sleep(proprietes.latence());
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            throw new EchangeEchoue(EchangeEchoue.RESEAU);
        }
    }
}
