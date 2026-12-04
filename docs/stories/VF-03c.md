# VF-03c — Chargements simultanés d'un même fournisseur : contrôle et ajout sérialisés

| | |
|---|---|
| Exigences | EF-09 (contrôle des variations de prix au chargement : aucune variation n'échappe à la quarantaine), ENF-05 (édition concurrente) |
| Modules | `tarification` (serveur seulement) |
| Dépend de | VF-03 (listes de prix), VF-03b (périmètre du chargement) |
| Décisions | [ADR 0112](../adr/0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md) (verrou consultatif `(tenant, fournisseur)` prévu) ; aucun ADR nouveau |

## Récit

En tant que **conseillère** (ou **fournisseur**), quand deux listes du même fournisseur sont chargées en même temps, je veux que
la seconde soit contrôlée contre les prix que la première vient d'appliquer : une variation au-delà du seuil ne doit jamais
échapper à la quarantaine parce que les deux chargements ont lu le même ancien prix.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | La **lecture des prix en vigueur**, le **seuil**, le **contrôle des lignes** et l'**ajout de la liste** (lignes et prix appliqués) se font dans **une seule transaction**, sous un **verrou consultatif de transaction** propre au couple `(tenant, fournisseur)`. |
| CA-2 | Deux chargements **du même fournisseur** se succèdent : le second compare ses lignes aux prix appliqués par le premier (variation calculée contre le nouveau prix, quarantaine si elle dépasse le seuil). |
| CA-3 | Deux chargements de **fournisseurs différents**, ou de tenants différents, ne s'attendent pas. |
| CA-4 | La **lecture et le contrôle du fichier** (taille, encodage, lignes) et les refus de validation (fournisseur, date) se font **avant** le verrou : un fichier refusé ne fait jamais attendre un autre chargement. |
| CA-5 | Un chargement qui attend le verrou plus de **15 secondes** est refusé : 409 `tarification.liste.chargement-en-cours` (« Un autre chargement de ce fournisseur est en cours ; rechargez dans un instant. »), rien n'est conservé. |
| CA-6 | Le verrou est libéré à la fin de la transaction, qu'elle soit validée ou annulée ; aucun verrou de session n'est pris (pas de fuite par le pool de connexions). |

## Conception

### Séquence — deux chargements simultanés du même fournisseur

```mermaid
sequenceDiagram
  participant A as Chargement A
  participant B as Chargement B
  participant G as ChargerListePrixGestionnaire
  participant S as SerialisationChargements (PostgreSQL)
  A->>G: traiter (fichier lu et validé hors verrou)
  B->>G: traiter (fichier lu et validé hors verrou)
  G->>S: sousVerrou(tenant, f) — A obtient pg_advisory_xact_lock
  G->>S: sousVerrou(tenant, f) — B attend (≤ 15 s)
  Note over A: prix en vigueur lus, lignes contrôlées, liste ajoutée, COMMIT (verrou libéré)
  Note over B: prix en vigueur relus (ceux de A), lignes contrôlées, liste ajoutée, COMMIT
```

### Application et infrastructure

- `tarification.application.port.SerialisationChargements` : `<T> T sousVerrou(LocataireId, FournisseurId, Supplier<T>)` — exécute
  le traitement dans une transaction, sous le verrou du couple ; lève `ChargementEnCours` (409) au-delà du délai.
- `ChargerListePrixGestionnaire` : la validation (périmètre, fournisseur, date, fichier) reste hors verrou ; `controler` et
  `ajouter` passent dans `sousVerrou`. Les adaptateurs appelés (`PrixEnVigueur`, `ParametresTarificationRepository`,
  `ListePrixRepository`) rejoignent la transaction ouverte.
- `SerialisationChargementsAdaptateur` (PostgreSQL) : `TransactionTemplate`, portée du tenant, `SET LOCAL lock_timeout = '15s'`, puis
  `pg_advisory_xact_lock(hashtextextended(tenant || ':' || fournisseur, 0))` ; `CannotAcquireLockException` (SQLSTATE 55P03)
  traduite en `ChargementEnCours`. Une collision de hachage ne fait que sérialiser deux couples sans risque.
- `tarification.domaine.exception.ChargementEnCours` (`ConflitMetier`, code `tarification.liste.chargement-en-cours`).

### Données, contrat

Aucune table, aucune route. Code d'erreur nouveau : `tarification.liste.chargement-en-cours` (409), ajouté à l'OpenAPI du chargement
et aux messages du client (fr-CA, en-CA).

### Grille OWASP

| Risque | Traitement |
|---|---|
| A04 (conception) | Contrôle et ajout atomiques : aucune variation ne se calcule contre un prix déjà remplacé. |
| API4 (ressources) | Fichier lu et refusé hors verrou ; attente bornée à 15 s ; verrou de transaction seulement. |
| A01 | Périmètre exigé avant le verrou (VF-03b) : un utilisateur hors périmètre ne peut pas faire attendre les autres. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire (application) | `ChargerListePrixGestionnaireTest` : contrôle et ajout dans `sousVerrou` du bon couple ; fichier refusé sans verrou ; `ChargementEnCours` propagé sans ajout. |
| Contrat | `SerialisationChargementsContrat` : résultat rendu, exception propagée et verrou libéré, même fournisseur sérialisé, autre fournisseur sans attente, attente bornée (`ChargementEnCours`) — contre PostgreSQL et la doublure. |
| Intégration (PostgreSQL) | `SerialisationChargementsAdaptateurTest` : deux fils du même couple sérialisés et le second voit l'écriture validée du premier ; écritures annulées sur exception ; `lock_timeout` rétabli après la prise du verrou. Pas d'essai par l'API : l'ordre d'arrivée de deux requêtes simultanées n'est pas maîtrisable, l'issue ne serait pas déterministe. |
| BDD | Inchangé (la concurrence ne s'exprime pas en scénario séquentiel). |

## Résultats

- Serveur : 142 essais ciblés (chargement, verrou contre la doublure et PostgreSQL, contrôleurs de la tarification, ArchUnit,
  conventions, OpenAPI) verts ; Checkstyle à 0. OpenAPI régénéré (résumé du chargement).
- Client : message `tarification.liste.chargement-en-cours` en fr-CA et en-CA (parité verte) ; aucun écran modifié.
- Aucune route, aucune table : plan JMeter et SLO inchangés (l'attente sous verrou n'apparaît qu'entre deux chargements du même
  fournisseur, déjà mesurés par le second groupe du plan `vf03-prix-contrats`).
