## Synthèse du tir

- Durée : 176 s ; échantillons : 333 ; débit moyen : 1.9 requêtes/s.
- Erreurs : 0 (0.00%)

### Cibles globales d'ENF-12

| Cible ENF-12 | Échantillons | p50 | p95 | p99 | Cible p95 | Statut |
|---|---:|---:|---:|---:|---:|---|
| Lectures (GET) | 267 | 649 ms | 1613 ms | 1978 ms | < 300 ms | **Non tenu** |
| Écritures | 66 | 645 ms | 690 ms | 695 ms | < 800 ms | Tenu |

### Par opération (de la plus lente à la plus rapide au p95)

| Opération | Échantillons | Débit (/s) | p50 | p95 | p99 | Max | Erreurs |
|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/v1/pilotage/alertes` | 5 | 0.03 | 1978 ms | 2748 ms | 2748 ms | 2748 ms | 0 |
| `GET /api/v1/pilotage/rapports/couts` | 5 | 0.03 | 1665 ms | 1877 ms | 1877 ms | 1877 ms | 0 |
| `GET /api/v1/pilotage/anomalies` | 5 | 0.03 | 1507 ms | 1748 ms | 1748 ms | 1748 ms | 0 |
| `GET /api/v1/pilotage/tableau-de-bord` | 5 | 0.03 | 1613 ms | 1681 ms | 1681 ms | 1681 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/controles` | 6 | 0.03 | 823 ms | 925 ms | 925 ms | 925 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | 6 | 0.03 | 810 ms | 867 ms | 867 ms | 867 ms | 0 |
| `GET /api/v1/couts/recettes` | 6 | 0.03 | 836 ms | 844 ms | 844 ms | 844 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | 9 | 0.05 | 770 ms | 795 ms | 795 ms | 795 ms | 0 |
| `GET /api/v1/finance/budgets/previsionnel` | 5 | 0.03 | 706 ms | 736 ms | 736 ms | 736 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}` | 16 | 0.09 | 657 ms | 706 ms | 706 ms | 706 ms | 0 |
| `GET /api/v1/production/pertes` | 9 | 0.05 | 666 ms | 699 ms | 699 ms | 699 ms | 0 |
| `GET /api/v1/production/references` | 9 | 0.05 | 647 ms | 697 ms | 697 ms | 697 ms | 0 |
| `GET /api/v1/finance/budgets/consommation` | 5 | 0.03 | 680 ms | 697 ms | 697 ms | 697 ms | 0 |
| `POST /api/v1/tarification/listes-prix` | 7 | 0.04 | 690 ms | 695 ms | 695 ms | 695 ms | 0 |
| `GET /api/v1/tarification/quarantaine` | 7 | 0.04 | 623 ms | 686 ms | 686 ms | 686 ms | 0 |
| `GET /api/v1/prevision/previsions` | 6 | 0.03 | 669 ms | 686 ms | 686 ms | 686 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | 8 | 0.05 | 672 ms | 684 ms | 684 ms | 684 ms | 0 |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | 16 | 0.09 | 661 ms | 682 ms | 682 ms | 682 ms | 0 |
| `GET /api/v1/audit/saisies` | 5 | 0.03 | 677 ms | 681 ms | 681 ms | 681 ms | 0 |
| `POST /api/v1/production/pertes` | 9 | 0.05 | 665 ms | 681 ms | 681 ms | 681 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/calendrier` | 6 | 0.03 | 667 ms | 673 ms | 673 ms | 673 ms | 0 |
| `GET /api/v1/recette/recettes` | 7 | 0.04 | 661 ms | 672 ms | 672 ms | 672 ms | 0 |
| `GET /api/v1/tarification/contrats` | 11 | 0.06 | 636 ms | 670 ms | 670 ms | 670 ms | 0 |
| `GET /api/v1/tarification/references` | 18 | 0.10 | 628 ms | 668 ms | 668 ms | 668 ms | 0 |
| `GET /api/v1/traiteur/mes-demandes` | 8 | 0.05 | 655 ms | 662 ms | 662 ms | 662 ms | 0 |
| `GET /api/v1/acces/utilisateurs` | 5 | 0.03 | 657 ms | 661 ms | 661 ms | 661 ms | 0 |
| `GET /api/v1/traiteur/references` | 8 | 0.05 | 637 ms | 657 ms | 657 ms | 657 ms | 0 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | 6 | 0.03 | 649 ms | 653 ms | 653 ms | 653 ms | 0 |
| `GET /api/v1/tarification/listes-prix` | 19 | 0.11 | 642 ms | 650 ms | 650 ms | 650 ms | 0 |
| `GET /api/v1/acces/roles` | 5 | 0.03 | 643 ms | 650 ms | 650 ms | 650 ms | 0 |
| `GET /api/v1/production/journee` | 10 | 0.06 | 643 ms | 649 ms | 649 ms | 649 ms | 0 |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | 7 | 0.04 | 635 ms | 648 ms | 648 ms | 648 ms | 0 |
| `PUT /api/v1/production/productions` | 9 | 0.05 | 632 ms | 646 ms | 646 ms | 646 ms | 0 |
| `GET /api/v1/synchronisation/sites` | 3 | 0.02 | 636 ms | 639 ms | 639 ms | 639 ms | 0 |
| `POST /api/v1/traiteur/demandes` | 8 | 0.05 | 629 ms | 639 ms | 639 ms | 639 ms | 0 |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | 5 | 0.03 | 629 ms | 638 ms | 638 ms | 638 ms | 0 |
| `POST /api/v1/menu/cycles` | 5 | 0.03 | 631 ms | 638 ms | 638 ms | 638 ms | 0 |
| `GET /api/v1/recette/recettes/{id}` | 6 | 0.03 | 632 ms | 637 ms | 637 ms | 637 ms | 0 |
| `POST /api/v1/synchronisation/lots` | 7 | 0.04 | 632 ms | 637 ms | 637 ms | 637 ms | 0 |
| `GET /api/v1/menu/cycles` | 6 | 0.03 | 628 ms | 635 ms | 635 ms | 635 ms | 0 |
| `GET /api/v1/traiteur/demandes/{id}` | 7 | 0.04 | 628 ms | 633 ms | 633 ms | 633 ms | 0 |
| `GET /api/v1/pilotage/alertes/parametres` | 5 | 0.03 | 627 ms | 633 ms | 633 ms | 633 ms | 0 |
| `GET /api/v1/approvisionnement/receptions` | 8 | 0.05 | 624 ms | 629 ms | 629 ms | 629 ms | 0 |
| `GET /api/v1/finance/controle-prix` | 5 | 0.03 | 623 ms | 627 ms | 627 ms | 627 ms | 0 |

