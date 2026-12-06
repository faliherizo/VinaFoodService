package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ConnecteurFournisseurContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur.ConnecteurFictifAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Doublure de démonstration (VF-28) : soumise au contrat du port, sans réseau ; liste fictive en vigueur dans sept jours. */
class ConnecteurFictifAdaptateurTest implements ConnecteurFournisseurContrat {

    private final ConnecteurFictifAdaptateur fictif = new ConnecteurFictifAdaptateur(JsonMapper.builder().build(),
            new HorlogeReglable(EchangesFabrique.LE));

    @Override
    public ConnecteurFournisseur strategie() {
        return fictif;
    }

    @Override
    public Connecteur connecteur() {
        return EchangesFabrique.connecteur("demonstration", Capacite.PRIX, Capacite.BONS);
    }

    @Test
    void doitRendreLaListeFictiveEnVigueurDansSeptJours() {
        // Act
        ListePrixTireeVue liste = fictif.tirerPrix(connecteur());

        // Assert
        assertThat(liste.enVigueurLe()).isEqualTo(LocalDate.of(2026, 12, 8));
    }

    @Test
    void doitNePasExigerDAdresse() {
        // Act
        boolean exige = fictif.exigeAdresse();

        // Assert
        assertThat(exige).isFalse();
    }
}
