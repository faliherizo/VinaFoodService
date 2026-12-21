package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code identite.code_secours} (ADR 0045) : empreinte seule. Jamais chargée : un code se consomme par suppression. */
@Entity
@Table(schema = "identite", name = "code_secours")
@IdClass(CodeSecoursJpa.Cle.class)
public class CodeSecoursJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "empreinte")
    private String empreinte;

    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;

    protected CodeSecoursJpa() {
    }

    /** Clé de {@code identite.code_secours}. */
    public record Cle(UUID locataireId, String empreinte) implements Serializable {
    }
}
