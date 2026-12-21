package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire;

/**
 * Portée de la console plateforme (ADR 0011) : rend visible tout le registre des tenants, et lui seul (les règles d'isolation des
 * autres tables l'ignorent), pour la seule transaction en cours. Réservée au module {@code locataire} (règle ArchUnit) ; mécanisme
 * propre à chaque SGBD (ADR 0189).
 */
public interface PorteePlateforme {

    /** @throws IllegalStateException hors transaction */
    void appliquer();
}
