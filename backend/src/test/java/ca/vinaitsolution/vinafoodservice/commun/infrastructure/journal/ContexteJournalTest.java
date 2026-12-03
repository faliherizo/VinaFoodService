package ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Portées du contexte du journal (MT-02 bis, règle 1) : la fermeture rétablit la valeur précédente ou retire la clé (CA-4). */
class ContexteJournalTest {

    @Test
    void doitRetablirLaValeurPrecedenteALaFermetureDUnePorteeImbriquee() {
        // Arrange
        ContexteJournal.Portee externe = ContexteJournal.passage("notification.expedition");
        ContexteJournal.Portee interne = ContexteJournal.passage("ExpedierNotificationsGestionnaire");

        // Act
        interne.close();

        // Assert
        assertThat(ContexteJournal.valeur(ContexteJournal.OPERATION)).contains("notification.expedition");
        externe.close();
        assertThat(ContexteJournal.valeur(ContexteJournal.OPERATION)).isEmpty();
    }

    @Test
    void doitPoserChaqueCleDuContexte() {
        // Arrange
        ContexteJournal.Portee correlation = ContexteJournal.correlation("requete-1234");
        ContexteJournal.Portee locataire = ContexteJournal.locataire("tenant-1");

        // Act
        ContexteJournal.Portee utilisateur = ContexteJournal.utilisateur("sujet-1");

        // Assert
        assertThat(ContexteJournal.valeur(ContexteJournal.CORRELATION)).contains("requete-1234");
        assertThat(ContexteJournal.valeur(ContexteJournal.LOCATAIRE)).contains("tenant-1");
        assertThat(ContexteJournal.valeur(ContexteJournal.UTILISATEUR)).contains("sujet-1");
        utilisateur.close();
        locataire.close();
        correlation.close();
        assertThat(ContexteJournal.valeur(ContexteJournal.CORRELATION)).isEqualTo(Optional.empty());
    }

    @Test
    void doitRefuserUneValeurAbsente() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> ContexteJournal.locataire(null));
    }
}
