#!/usr/bin/env python3
"""
Génère les modèles BPMN 2.0 des processus P1 à P7 de VinaFoodService, avec leur diagramme (BPMN DI) : chaque fichier s'ouvre dans
Camunda Modeler ou bpmn.io, couloirs et formes placés.

    python3 scripts/generer_bpmn.py

Sortie : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/bpmn/P<n>_<nom>.bpmn

Un processus se décrit par ses couloirs, ses nœuds (dans l'ordre de lecture) et ses flux. La mise en page est calculée :
colonne = rang du nœud, rangée = couloir. Modifier la description ici, puis régénérer — jamais le XML à la main.
"""
from pathlib import Path
from xml.sax.saxutils import escape

SORTIE = Path(__file__).resolve().parent.parent / "docs" / "AM011681_Dossier_Analyse" / "03_architecture" / "bpmn"
NS = ('xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL" xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" '
      'xmlns:dc="http://www.omg.org/spec/DD/20100524/DC" xmlns:di="http://www.omg.org/spec/DD/20100524/DI" '
      'xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"')
TAILLE = {"startEvent": (36, 36), "endEvent": (36, 36), "intermediateCatchEvent": (36, 36), "exclusiveGateway": (50, 50),
          "parallelGateway": (50, 50), "userTask": (120, 80), "serviceTask": (120, 80), "sendTask": (120, 80),
          "receiveTask": (120, 80), "task": (120, 80)}
COLONNE, HAUTEUR_COULOIR, MARGE_X, ENTETE = 170, 160, 90, 30

# (id, type, nom, couloir) ; flux : (source, cible, nom ou "")
PROCESSUS = [
    ("P1_bottin_cout_revient", "P1 — Tenir le bottin de recettes et le coût de revient", ["Fournisseur", "VinaFoodService", "Conseiller services alimentaires"], [
        ("debut_prix", "startEvent", "Nouvelle liste de prix", 0),
        ("publier", "sendTask", "Publier la liste (fichier, API)", 0),
        ("charger", "serviceTask", "Charger, rapprocher les articles", 1),
        ("connus", "exclusiveGateway", "Articles reconnus ?", 1),
        ("quarantaine", "serviceTask", "Mettre en quarantaine", 1),
        ("apparier", "userTask", "Apparier article ↔ denrée", 2),
        ("historiser", "serviceTask", "Historiser les prix (ajout seul)", 1),
        ("recalculer", "serviceTask", "Recalculer coûts et intervalles", 1),
        ("rediger", "userTask", "Rédiger ou réviser la recette (mets unique)", 2),
        ("valider", "userTask", "Valider la version", 2),
        ("fin", "endEvent", "Coût de revient à jour", 1),
    ], [("debut_prix", "publier", ""), ("publier", "charger", ""), ("charger", "connus", ""), ("connus", "quarantaine", "non"),
        ("quarantaine", "apparier", ""), ("apparier", "charger", "rejeu"), ("connus", "historiser", "oui"), ("historiser", "recalculer", ""),
        ("rediger", "valider", ""), ("valider", "recalculer", "nouvelle version"), ("recalculer", "fin", "")]),
    ("P2_cycle_menus", "P2 — Planifier un cycle de menus pour un site", ["Conseiller / Chef Alimentation", "VinaFoodService", "Gestion de contrats", "Chef cuisinier"], [
        ("debut", "startEvent", "Nouvelle cédule de contingents", 0),
        ("creer", "userTask", "Créer le cycle (durée calée sur les cédules)", 0),
        ("proposer", "serviceTask", "Proposer les menus (popularité, surplus, ingrédients communs)", 1),
        ("composer", "userTask", "Composer et ajuster les choix", 0),
        ("regles", "serviceTask", "Évaluer les règles (non-redondance, harmonie, coût)", 1),
        ("conforme", "exclusiveGateway", "Règles bloquantes respectées ?", 1),
        ("verifier", "userTask", "Vérifier le respect du devis et des conditions de vie", 2),
        ("approuve", "exclusiveGateway", "Approuvé ?", 2),
        ("publier", "serviceTask", "Publier le cycle au site", 1),
        ("consulter", "userTask", "Consulter les menus et fiches", 3),
        ("fin", "endEvent", "Cycle en vigueur", 3),
    ], [("debut", "creer", ""), ("creer", "proposer", ""), ("proposer", "composer", ""), ("composer", "regles", ""), ("regles", "conforme", ""),
        ("conforme", "composer", "non"), ("conforme", "verifier", "oui"), ("verifier", "approuve", ""), ("approuve", "composer", "non"),
        ("approuve", "publier", "oui"), ("publier", "consulter", ""), ("consulter", "fin", "")]),
    ("P3_prevision_production", "P3 — Prévoir les présences et la production", ["VinaFoodService", "Conseiller services alimentaires", "Chef cuisinier"], [
        ("debut", "startEvent", "Chaque jour, ou événement (feu, chantier)", 0),
        ("presences", "serviceTask", "Projeter les présences (contingents, cédules)", 0),
        ("corriger", "serviceTask", "Corriger par l'historique, la saison, les travaux, la météo", 0),
        ("evenement", "exclusiveGateway", "Événement hors norme ?", 0),
        ("ajuster_pres", "userTask", "Saisir l'effectif supplémentaire", 1),
        ("quantites", "serviceTask", "Recommander les portions par mets (popularité, facteurs)", 0),
        ("ajuster", "userTask", "Ajuster la production", 2),
        ("produire", "userTask", "Produire, servir, consigner", 2),
        ("fin", "endEvent", "Écarts historisés", 0),
    ], [("debut", "presences", ""), ("presences", "corriger", ""), ("corriger", "evenement", ""), ("evenement", "ajuster_pres", "oui"),
        ("ajuster_pres", "quantites", ""), ("evenement", "quantites", "non"), ("quantites", "ajuster", ""), ("ajuster", "produire", ""),
        ("produire", "fin", "réel vs prévu")]),
    ("P4_commande_reception", "P4 — Commander, réceptionner, mettre en inventaire", ["Chef cuisinier (tablette)", "VinaFoodService", "Fournisseur", "Conseiller services alimentaires"], [
        ("debut", "startEvent", "Fenêtre de commande", 0),
        ("besoins", "serviceTask", "Calculer les besoins (menus × prévisions − stock − en attente)", 1),
        ("preparer", "userTask", "Préparer la commande", 0),
        ("valider", "userTask", "Valider les quantités", 3),
        ("envoyer", "sendTask", "Envoyer le bon de commande", 1),
        ("livrer", "task", "Livrer", 2),
        ("recevoir", "userTask", "Réceptionner (hors ligne) : qualité, écarts, substitutions, péremption", 0),
        ("ecart", "exclusiveGateway", "Écarts ou refus ?", 0),
        ("retour", "userTask", "Retour, attestation, demande de remboursement", 0),
        ("synchroniser", "serviceTask", "Synchroniser (idempotent)", 1),
        ("stocker", "serviceTask", "Mettre en inventaire (lots, mouvements)", 1),
        ("fin", "endEvent", "Stock à jour", 1),
    ], [("debut", "besoins", ""), ("besoins", "preparer", ""), ("preparer", "valider", ""), ("valider", "envoyer", ""), ("envoyer", "livrer", ""),
        ("livrer", "recevoir", ""), ("recevoir", "ecart", ""), ("ecart", "retour", "oui"), ("retour", "synchroniser", ""),
        ("ecart", "synchroniser", "non"), ("synchroniser", "stocker", ""), ("stocker", "fin", "")]),
    ("P5_quotidien_pertes", "P5 — Gérer le quotidien : congélation, surplus, pertes, inventaires", ["Chef cuisinier", "VinaFoodService"], [
        ("debut", "startEvent", "Fin de service", 0),
        ("consigner", "userTask", "Consigner portions servies, surplus, pertes et causes", 0),
        ("surplus", "exclusiveGateway", "Surplus réemployable ?", 1),
        ("congeler", "userTask", "Congeler (registre, date limite)", 0),
        ("suggerer", "serviceTask", "Proposer le réemploi dans les menus suivants", 1),
        ("perte", "serviceTask", "Valoriser la perte, sortie d'inventaire", 1),
        ("alertes", "serviceTask", "Alertes : péremption, seuils, écarts", 1),
        ("compter", "userTask", "Prise d'inventaire périodique", 0),
        ("ajuster", "serviceTask", "Écart théorique ↔ compté, ajustement motivé", 1),
        ("fin", "endEvent", "Inventaire fiable", 1),
    ], [("debut", "consigner", ""), ("consigner", "surplus", ""), ("surplus", "congeler", "oui, congelé"), ("surplus", "perte", "non"),
        ("congeler", "suggerer", ""), ("suggerer", "alertes", ""), ("perte", "alertes", ""), ("alertes", "compter", "périodique"),
        ("compter", "ajuster", ""), ("ajuster", "fin", "")]),
    ("P6_controle_finance", "P6 — Contrôler les prix et l'information financière", ["Compte Fournisseur / SAP BTP", "VinaFoodService", "Conseiller services alimentaires", "Prestataire"], [
        ("debut", "startEvent", "Chaque semaine", 0),
        ("factures", "sendTask", "Transmettre les factures", 0),
        ("rapprocher", "serviceTask", "Rapprocher facture, réception, prix convenu", 1),
        ("ecart", "exclusiveGateway", "Écart de prix ?", 1),
        ("credit", "userTask", "Demander un crédit ou une charge", 2),
        ("intersites", "serviceTask", "Imputer les charges intersites", 1),
        ("budget", "serviceTask", "Mettre à jour budgets, engagements, débours", 1),
        ("consulter", "userTask", "Consulter son budget et son prévisionnel", 3),
        ("fin", "endEvent", "Période contrôlée", 1),
    ], [("debut", "factures", ""), ("factures", "rapprocher", ""), ("rapprocher", "ecart", ""), ("ecart", "credit", "oui"),
        ("credit", "intersites", ""), ("ecart", "intersites", "non"), ("intersites", "budget", ""), ("budget", "consulter", ""),
        ("budget", "fin", "")]),
    ("P7_traiteur", "P7 — Demande de service de traiteur", ["Résident", "VinaFoodService", "Chef cuisinier"], [
        ("debut", "startEvent", "Besoin d'un service", 0),
        ("demander", "userTask", "Demander (type, date, nombre)", 0),
        ("examiner", "userTask", "Examiner la demande", 2),
        ("acceptee", "exclusiveGateway", "Acceptée ?", 2),
        ("refus", "sendTask", "Aviser du refus motivé", 1),
        ("planifier", "serviceTask", "Planifier la production, réserver les denrées", 1),
        ("servir", "userTask", "Préparer et servir", 2),
        ("sortie", "serviceTask", "Sortie d'inventaire valorisée, imputation", 1),
        ("fin", "endEvent", "Demande servie", 0),
        ("fin_refus", "endEvent", "Demande refusée", 0),
    ], [("debut", "demander", ""), ("demander", "examiner", ""), ("examiner", "acceptee", ""), ("acceptee", "refus", "non"),
        ("refus", "fin_refus", ""), ("acceptee", "planifier", "oui"), ("planifier", "servir", ""), ("servir", "sortie", ""), ("sortie", "fin", "")]),
]

def generer(code, titre, couloirs, noeuds, flux):
    rang = {n[0]: i for i, n in enumerate(noeuds)}
    pos = {}
    for nid, typ, _nom, c in noeuds:
        w, h = TAILLE[typ]
        cx = MARGE_X + ENTETE + rang[nid] * COLONNE + 60
        cy = 20 + c * HAUTEUR_COULOIR + HAUTEUR_COULOIR // 2
        pos[nid] = (cx - w // 2, cy - h // 2, w, h)
    largeur = MARGE_X + ENTETE + len(noeuds) * COLONNE + 60
    p, x = f"Process_{code}", []
    x.append(f'<?xml version="1.0" encoding="UTF-8"?>\n<bpmn:definitions {NS} id="Def_{code}" '
             f'targetNamespace="https://vinaitsolution.ca/vinafoodservice/bpmn" exporter="scripts/generer_bpmn.py" exporterVersion="1">')
    x.append(f'  <bpmn:collaboration id="Collab_{code}">\n    <bpmn:participant id="Part_{code}" name="{escape(titre)}" processRef="{p}" />\n  </bpmn:collaboration>')
    x.append(f'  <bpmn:process id="{p}" name="{escape(titre)}" isExecutable="false">\n    <bpmn:laneSet id="LaneSet_{code}">')
    for i, nom in enumerate(couloirs):
        refs = "".join(f"\n        <bpmn:flowNodeRef>{n[0]}</bpmn:flowNodeRef>" for n in noeuds if n[3] == i)
        x.append(f'      <bpmn:lane id="Lane_{code}_{i}" name="{escape(nom)}">{refs}\n      </bpmn:lane>')
    x.append("    </bpmn:laneSet>")
    entrants = {n[0]: [f"F_{i}" for i, f in enumerate(flux) if f[1] == n[0]] for n in noeuds}
    sortants = {n[0]: [f"F_{i}" for i, f in enumerate(flux) if f[0] == n[0]] for n in noeuds}
    for nid, typ, nom, _c in noeuds:
        io = "".join(f"\n      <bpmn:incoming>{f}</bpmn:incoming>" for f in entrants[nid]) + \
             "".join(f"\n      <bpmn:outgoing>{f}</bpmn:outgoing>" for f in sortants[nid])
        x.append(f'    <bpmn:{typ} id="{nid}" name="{escape(nom)}">{io}\n    </bpmn:{typ}>')
    for i, (s, t, nom) in enumerate(flux):
        n = f' name="{escape(nom)}"' if nom else ""
        x.append(f'    <bpmn:sequenceFlow id="F_{i}"{n} sourceRef="{s}" targetRef="{t}" />')
    x.append("  </bpmn:process>")
    x.append(f'  <bpmndi:BPMNDiagram id="Diagram_{code}">\n    <bpmndi:BPMNPlane id="Plane_{code}" bpmnElement="Collab_{code}">')
    hauteur = len(couloirs) * HAUTEUR_COULOIR
    x.append(f'      <bpmndi:BPMNShape id="Part_{code}_di" bpmnElement="Part_{code}" isHorizontal="true">'
             f'<dc:Bounds x="{MARGE_X - 30}" y="20" width="{largeur}" height="{hauteur}" /></bpmndi:BPMNShape>')
    for i, _ in enumerate(couloirs):
        x.append(f'      <bpmndi:BPMNShape id="Lane_{code}_{i}_di" bpmnElement="Lane_{code}_{i}" isHorizontal="true">'
                 f'<dc:Bounds x="{MARGE_X}" y="{20 + i * HAUTEUR_COULOIR}" width="{largeur - 30}" height="{HAUTEUR_COULOIR}" /></bpmndi:BPMNShape>')
    for nid, typ, _nom, _c in noeuds:
        bx, by, w, h = pos[nid]
        marq = ' isMarkerVisible="true"' if typ == "exclusiveGateway" else ""
        x.append(f'      <bpmndi:BPMNShape id="{nid}_di" bpmnElement="{nid}"{marq}><dc:Bounds x="{bx}" y="{by}" width="{w}" height="{h}" /></bpmndi:BPMNShape>')
    for i, (s, t, _nom) in enumerate(flux):
        sx, sy, sw, sh = pos[s]
        tx, ty, tw, th = pos[t]
        a = (sx + sw, sy + sh // 2) if tx >= sx else (sx, sy + sh // 2)
        b = (tx, ty + th // 2) if tx >= sx else (tx + tw, ty + th // 2)
        points = [a, ((a[0] + b[0]) // 2, a[1]), ((a[0] + b[0]) // 2, b[1]), b]
        wp = "".join(f'<di:waypoint x="{px}" y="{py}" />' for px, py in points)
        x.append(f'      <bpmndi:BPMNEdge id="F_{i}_di" bpmnElement="F_{i}">{wp}</bpmndi:BPMNEdge>')
    x.append("    </bpmndi:BPMNPlane>\n  </bpmndi:BPMNDiagram>\n</bpmn:definitions>\n")
    (SORTIE / f"{code}.bpmn").write_text("\n".join(x), encoding="utf-8")


def main():
    SORTIE.mkdir(parents=True, exist_ok=True)
    for code, titre, couloirs, noeuds, flux in PROCESSUS:
        ids = {n[0] for n in noeuds}
        inconnus = [f for f in flux if f[0] not in ids or f[1] not in ids]
        if inconnus:
            raise SystemExit(f"{code} : flux vers des nœuds inconnus {inconnus}")
        generer(code, titre, couloirs, noeuds, flux)
        print(f"{code}.bpmn : {len(noeuds)} nœuds, {len(flux)} flux, {len(couloirs)} couloirs")


if __name__ == "__main__":
    main()
