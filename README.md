# VinaFoodService

SaaS **multi-tenant** de gestion des services alimentaires (Vina IT Solution inc.) : recettes standardisées et coût de revient,
cycles et menus, prévision des présences et des quantités, catalogue et prix fournisseurs, commandes et réceptions sur tablette
hors ligne, inventaire, congélation, surplus et pertes, information financière, rapports.

- Besoin et appel visé (AM011681, Hydro-Québec) : [docs/AM011681_Dossier_Analyse/](docs/AM011681_Dossier_Analyse/README.md)
- Reprendre le travail : [docs/REPRISE-SESSION.md](docs/REPRISE-SESSION.md) · règles du dépôt : [CLAUDE.md](CLAUDE.md)
- Décisions : [docs/adr/](docs/adr/README.md) · stories : [docs/stories/](docs/stories/README.md)

```bash
docker compose up -d postgres && cd backend && ./mvnw verify
cd frontend && npm ci && npm run verifier
```
