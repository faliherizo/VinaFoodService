package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;

/** Dernière soumission et décision (sujets des personnes), commentaire d'un retour ; nuls s'ils n'ont pas eu lieu. */
public record ValidationReponse(String soumisPar, Instant soumisLe, String decidePar, Instant decideLe, String commentaire) {
}
