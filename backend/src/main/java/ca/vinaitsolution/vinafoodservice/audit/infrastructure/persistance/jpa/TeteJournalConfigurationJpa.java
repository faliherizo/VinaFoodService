package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Tête de chaîne du journal de configuration d'un tenant (MT-05) : verrouillée le temps d'une écriture. */
@Entity
@Table(schema = "audit", name = "tete_journal_configuration")
public class TeteJournalConfigurationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private long rang;

    @Column(nullable = false)
    private String empreinte;

    protected TeteJournalConfigurationJpa() {
    }

    public long rang() {
        return rang;
    }

    public String empreinte() {
        return empreinte;
    }

    /** Avance la tête sur la dernière entrée écrite. */
    public void avancer(long nouveauRang, String nouvelleEmpreinte) {
        rang = nouveauRang;
        empreinte = nouvelleEmpreinte;
    }
}
