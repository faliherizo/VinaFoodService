# ADR 0017 — Destruction d'un tenant : fonction de plateforme, double validation, attestation

- **Statut :** Accepté · **Date :** 2026-11-12

## Contexte
Le Contrat exige une destruction irréversible des renseignements d'un tenant, à sa demande ou au terme du contrat, avec
reddition de comptes. Le rôle applicatif n'a aucun `DELETE` sur la plupart des tables (ADR 0004, 0013, 0015) ; la portée plateforme ne
voit que le registre des tenants (ADR 0011). Les données de santé non identifiantes sont en clair dans la base et ses sauvegardes :
l'effacement cryptographique des sauvegardes reste en question.

## Options
1. **`DELETE` accordé au rôle applicatif** sur toutes les tables. Annule les garanties « ajout seul » pour tous les tenants.
2. **Script d'exploitation** (`psql`) hors application. Ni double validation, ni attestation produite par la plateforme, ni test.
3. **Fonction `SECURITY DEFINER` de plateforme** appelée après une double validation applicative, attestation consignée.

## Décision
Option 3. `locataire.detruire_tenant(p_locataire)` :
- exige la portée plateforme de la transaction et un tenant **suspendu** ;
- parcourt le catalogue (toute table portant `locataire_id` hors schéma `locataire`), détruit par passes successives (une table
  bloquée par une clé étrangère est reprise à la passe suivante), échoue si une passe n'avance plus ;
- rend le décompte par table (JSON) et marque le tenant « détruit » dans le registre.
Le module `locataire` exige une demande motivée confirmée par le code du tenant, puis l'approbation d'une autre personne ;
l'attestation (décompte, empreinte SHA-256 du contenu canonique, expiration déclarée des sauvegardes) est conservée dans la colonne
`destruction` du registre des tenants (`locataire.locataire`) : la portée plateforme reste réservée à cette seule table, invariant
vérifié par `InspectionCatalogueTest` (une table dédiée l'aurait étendue).

## Conséquences
- **Positives :** irréversible et complet par construction (catalogue) ; aucun pouvoir de destruction donné au rôle applicatif ;
  preuve opposable.
- **Négatives :** la destruction d'un gros tenant est une transaction longue (à planifier hors heures) ; les sauvegardes ne sont pas
  effacées par le logiciel : l'attestation déclare leur date d'expiration (rotation bornée), en attendant la politique de l'organisme.
