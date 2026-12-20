package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stratégie comptable d'essai (VF-27) : lignes programmées, échec programmable, écritures et « depuis » reçus consignés. */
public class PasserelleComptableEssai implements PasserelleComptable {

    private final CodeProtocole protocole;
    private final boolean reseau;
    private final List<EcritureSortanteVue> ecritures = new ArrayList<>();
    private final List<Optional<Instant>> depuis = new ArrayList<>();
    private List<BudgetExterneVue> budgets = List.of();
    private List<FactureExterneVue> factures = List.of();
    private List<PaiementExterneVue> paiements = List.of();
    private Optional<EchangeEchoue> echec = Optional.empty();
    private int appels;

    public PasserelleComptableEssai(String protocole, boolean reseau) {
        this.protocole = new CodeProtocole(protocole);
        this.reseau = reseau;
    }

    public void programmer(List<BudgetExterneVue> budgetsLus, List<FactureExterneVue> facturesLues, List<PaiementExterneVue> paiementsLus) {
        budgets = List.copyOf(budgetsLus);
        factures = List.copyOf(facturesLues);
        paiements = List.copyOf(paiementsLus);
    }

    public void echouer(String code) {
        echouer(new EchangeEchoue(code));
    }

    /** Échec programmé tel quel, par exemple des collections absentes nommées (VF-47). */
    public void echouer(EchangeEchoue echecProgramme) {
        echec = Optional.of(echecProgramme);
    }

    public List<EcritureSortanteVue> ecritures() {
        return List.copyOf(ecritures);
    }

    public List<Optional<Instant>> depuis() {
        return List.copyOf(depuis);
    }

    public int appels() {
        return appels;
    }

    @Override
    public CodeProtocole protocole() {
        return protocole;
    }

    @Override
    public boolean exigeAdresse() {
        return reseau;
    }

    @Override
    public List<BudgetExterneVue> budgets(ConnecteurComptable connecteur, Optional<Instant> instant) {
        appeler(instant);
        return budgets;
    }

    @Override
    public List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> instant) {
        appeler(instant);
        return factures;
    }

    @Override
    public List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> instant) {
        appeler(instant);
        return paiements;
    }

    @Override
    public void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture) {
        appeler(Optional.empty());
        ecritures.add(ecriture);
    }

    @Override
    public void tester(ConnecteurComptable connecteur) {
        appeler(Optional.empty());
    }

    private void appeler(Optional<Instant> instant) {
        appels++;
        depuis.add(instant);
        echec.ifPresent(programme -> {
            throw programme;
        });
    }
}
