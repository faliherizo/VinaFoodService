package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.List;
import java.util.UUID;

/** Lieux de stockage du site d'une commande, offerts au constat (VF-91). */
public record LieuxReceptionReponse(List<Lieu> lieux) {

    /** Lieu : identifiant, code et nom. */
    public record Lieu(UUID id, String code, String nom) {
    }

    public LieuxReceptionReponse {
        lieux = List.copyOf(lieux);
    }
}
