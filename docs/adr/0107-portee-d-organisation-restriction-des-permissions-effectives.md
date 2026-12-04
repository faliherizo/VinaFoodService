# ADR 0107 — Portée d'organisation : restriction des permissions effectives

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-01c · **Exigences :** EF-52, ENF-11, ENF-24
- **Amende :** [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (mise en œuvre de la portée)

## Contexte
L'ADR 0101 retient une portée d'organisation résolue côté serveur à chaque requête. Il prévoyait que `PorteeUtilisateur`
expose les sites et le fournisseur, que chaque port de lecture reçoive la portée, et qu'une RLS `app.sites` protège les
tables à `site_id`.

Au moment de VF-01c :
- aucune table métier ne porte encore de `site_id` ;
- les gestionnaires de l'organisation filtrent déjà par `PorteeUtilisateur.autorise(permission, site)`, la portée de rôle
  par installation de MT-07.

La revue de VF-01c a aussi relevé une escalade. Un utilisateur d'un prestataire qui détiendrait `identite.administrer`
pourrait se détacher lui-même de son organisation, et retrouver ainsi tout le tenant.

## Options
1. Une portée d'organisation distincte des permissions (`PorteeUtilisateur` étendu), passée à chaque port de lecture.
2. **Restreindre les permissions effectives elles-mêmes**. Pour un utilisateur rattaché, chaque permission ne vaut plus que
   sur les sites desservis au jour (`PermissionsEffectivesVue.restreintesA`). La portée par installation déjà en place
   applique alors la restriction partout où elle est consultée.
3. Pour l'escalade :
   - (a) refuser à un acteur rattaché de modifier sa propre appartenance ;
   - (b) **retirer l'administration des accès (`identite.*`) à tout utilisateur rattaché**.

## Décision
**Option 2 et option 3 (b).**
- `ResoudrePermissionsGestionnaire` lit l'appartenance de l'utilisateur à chaque requête :
  - il retire alors `identite.*` ;
  - il restreint toute autre permission aux sites desservis au jour (aucun pour un fournisseur ou une organisation disparue :
    échec fermé).
- L'administrateur initial du tenant (MT-01) garde l'administration des accès : il appartient au donneur d'ordre par
  construction.
- L'option 3 (a) est écartée. Elle laisserait un gérant du prestataire administrer les accès des autres utilisateurs, y
  compris ceux du donneur d'ordre. L'administration des accès des partenaires viendra, le cas échéant, avec VF-26
  (fédération, groupes).

## Conséquences
- (+) Une seule règle, dans `commun`, appliquée par tous les gestionnaires qui consultent déjà `PorteeUtilisateur`. Une action
  hors des sites rend 404, comme un autre tenant.
- (−) Les routes sans site (référentiels, par exemple) restent ouvertes selon les rôles. Chaque nouveau module devra filtrer
  ses lectures et ses commandes par site. Reportés :
  - la RLS `app.sites`, à la première table portant `site_id` (VF-07) ;
  - le test d'architecture « tout port de lecture d'un module à sites reçoit la portée » ;
  - la vérification par population de la suite d'intrusion (donneur d'ordre, prestataire, fournisseur).
- (−) La portée propre au fournisseur (ses articles, prix, commandes) n'est pas encore exposée : VF-03 et VF-09.
- (−) Une requête supplémentaire par requête authentifiée (appartenance, clé primaire), et deux pour un utilisateur rattaché.
  Elles sont à mesurer sur le jeu « volume ».
