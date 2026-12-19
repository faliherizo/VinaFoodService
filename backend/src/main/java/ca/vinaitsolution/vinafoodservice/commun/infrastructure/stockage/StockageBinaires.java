package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage;

import java.util.Optional;

/**
 * Binaires désignés par une clé faite des seuls identifiants (VF-41, ADR 0117, 0169) : fichiers sous une racine (poste, essais) ou
 * objets d'un seau S3 (exploitation). Abstraction d'infrastructure réutilisée par les adaptateurs de stockage des modules ; le
 * domaine n'en sait rien.
 */
public interface StockageBinaires {

    void deposer(String cle, byte[] octets, String typeMedia);

    /** Octets sous la clé ; vide si aucun binaire n'y est déposé. */
    Optional<byte[]> lire(String cle);

    /** Retire tous les binaires dont la clé commence par ce préfixe (terminé par une barre oblique). */
    void retirerPrefixe(String prefixe);
}
