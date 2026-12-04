package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

/** Ligne de {@code recette.ustensile_version} : l'ustensile de service et leur nombre par portion ; son rang est l'index de la liste. */
@Embeddable
public class UstensileVersionJpa {

    @Column(name = "ustensile_id", nullable = false)
    private UUID ustensileId;

    @Column(nullable = false)
    private int nombre;

    protected UstensileVersionJpa() {
    }

    public UstensileVersionJpa(UUID ustensileId, int nombre) {
        this.ustensileId = ustensileId;
        this.nombre = nombre;
    }

    public UUID ustensileId() {
        return ustensileId;
    }

    public int nombre() {
        return nombre;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof UstensileVersionJpa ligne && Objects.equals(ustensileId, ligne.ustensileId) && nombre == ligne.nombre;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ustensileId, nombre);
    }
}
