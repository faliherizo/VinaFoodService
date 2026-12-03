# ADR 0021 — Préfacturation des tenants : calcul relevé, pièce conservée hors des données du tenant

- **Statut :** Accepté · **Date :** 2026-11-18

## Contexte
La préfacturation calcule chaque mois une préfacture par tenant d'après son offre (ADR 0020), ses licences actives et ses modules optionnels
actifs, puis l'exporte vers le logiciel comptable de l'éditeur, qui émet la facture officielle. Aucune exigence du client ne fixe la
période, le mode de relevé de l'utilisation ni les taxes ; la destruction d'un tenant efface toute table portant
`locataire_id`, alors qu'une pièce comptable doit être conservée par l'éditeur.

## Options
1. **Facturation complète dans la plateforme** (numérotation, paiements, relances) : écartée par l'éditeur (17 novembre 2026).
2. **Utilisation mesurée en continu** (compteur quotidien des licences et des modules, prorata) : plus juste, mais exige une tâche
   planifiée par tenant et un historique d'utilisation ; reporté tant que l'éditeur ne demande pas de prorata.
3. **Utilisation relevée au calcul**, préfacture en brouillon recalculable puis validée et figée, exportée en CSV et XLSX.

## Décision
Option 3.
- Période mensuelle `AAAA-MM` ; relevé au moment du calcul ; montants en dollars canadiens, `BigDecimal` arrondi au cent
  (demi supérieur), taxe par taxe sur le sous-total.
- Tarifs portés par l'offre, taxes en table de la plateforme : **aucun prix ni taux dans le code**.
- `plateforme.prefacture` référence le tenant par `locataire_facture` et garde son code et son nom : pas de `locataire_id`, donc hors
  du périmètre de destruction (ADR 0017) et de l'export de portabilité (ADR 0016) ; l'inspection du catalogue l'impose (aucune table du
  schéma `plateforme` ne porte `locataire_id`).
- Une préfacture validée est immuable ; recalculer ne remplace que les brouillons.

## Conséquences
- (+) Aucun montant figé ; calcul pur et déterministe (testé à 100 %) ; pièce conservée après la destruction du tenant.
- (−) Pas de prorata : un changement d'offre ou de licences en cours de mois est facturé tel qu'il est au calcul. L'opératrice calcule
  en fin de période ; l'option 2 reste possible sans changer le format exporté.
- (−) Les taux de taxes doivent être tenus à jour par l'opératrice (aucune valeur par défaut).
