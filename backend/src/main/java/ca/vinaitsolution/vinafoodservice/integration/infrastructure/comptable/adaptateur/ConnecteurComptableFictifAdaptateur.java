package ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Doublure de démonstration du système comptable (protocole {@value #CODE}, ADR 0161) : aucun appel réseau. Un premier chargement rend
 * des données FICTIVES de l'exercice courant (un budget du centre {@value #CENTRE_DEMO}, un budget d'un centre sans correspondance et
 * une facture d'une commande inconnue, pour montrer la quarantaine) ; un chargement « depuis » un instant ne rend rien. Les envois et
 * l'essai réussissent toujours. Elle sert de second sujet aux suites de contrat du port.
 */
public class ConnecteurComptableFictifAdaptateur implements PasserelleComptable {

    public static final String CODE = "demonstration";
    static final String CENTRE_DEMO = "CC-DEMO-01";
    static final String FOURNISSEUR_DEMO = "FRN-DEMO-01";
    private static final int MOIS = 12;
    private static final BigDecimal MENSUEL = new BigDecimal("2500.00");

    private final Horloge horloge;

    public ConnecteurComptableFictifAdaptateur(Horloge horloge) {
        this.horloge = horloge;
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
        if (depuis.isPresent()) {
            return List.of();
        }
        int exercice = horloge.aujourdhui().getYear();
        List<BigDecimal> montants = Collections.nCopies(MOIS, MENSUEL);
        return List.of(new BudgetExterneVue("BUD-DEMO-" + exercice, CENTRE_DEMO, exercice, montants, "CAD"),
                new BudgetExterneVue("BUD-DEMO-X" + exercice, "CC-DEMO-99", exercice, montants, "CAD"));
    }

    @Override
    public List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        if (depuis.isPresent()) {
            return List.of();
        }
        LocalDate date = horloge.aujourdhui().minusDays(7);
        return List.of(new FactureExterneVue("FAC-DEMO-01", FOURNISSEUR_DEMO, new FactureExterneVue.PieceFactureExterne("F-DEMO-01", date,
                "C-0000-0000", "CAD"), List.of(new FactureExterneVue.ArticleFactureExterne("MAT-DEMO-01", BigDecimal.ONE, MENSUEL))));
    }

    @Override
    public List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        return List.of();
    }

    @Override
    public void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture) {
        // La doublure accuse réception de toute écriture : rien ne sort de la plateforme.
    }

    @Override
    public void tester(ConnecteurComptable connecteur) {
        // La doublure est toujours joignable.
    }
}
