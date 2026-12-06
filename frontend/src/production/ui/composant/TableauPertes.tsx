import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { usePertes } from "../../application/cas-utilisation/useProduction";
import type { Perte, ReferencesProduction } from "../../domaine/modele/Production";
import { heureLocale, libelleReference, montant } from "../../domaine/regle/production";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
  readonly references: ReferencesProduction;
  readonly peutEnregistrer: boolean;
  readonly onCorriger: (perte: Perte, commande: HTMLElement) => void;
}

function quantiteEcrite(perte: Perte, references: ReferencesProduction, t: ReturnType<typeof useTranslation>["t"], langue: string): string {
  const quantite = formaterNombre(perte.quantite, langue);
  return perte.uniteId === null ? t("production.portions", { quantite })
    : `${quantite} ${libelleReference(references.unites, perte.uniteId, langue)}`;
}

function valeurEcrite(perte: Perte, t: ReturnType<typeof useTranslation>["t"], langue: string): string {
  if (perte.valeur === null) return "—";
  return perte.valeurPartielle ? t("production.perte.valeurPartielle", { valeur: montant(perte.valeur, langue) })
    : montant(perte.valeur, langue);
}

function LignePerte({ perte, references, peutEnregistrer, onCorriger }: { readonly perte: Perte; readonly references: ReferencesProduction;
  readonly peutEnregistrer: boolean; readonly onCorriger: (perte: Perte, commande: HTMLElement) => void }) {
  const { t, i18n } = useTranslation();
  const langue = i18n.language;
  return (
    <tr>
      <td data-libelle={t("production.perte.heure")}>{heureLocale(perte.saisieLe, langue)}</td>
      <th scope="row">
        {perte.objet.nom}
        {perte.correction !== null && <span className="precision">{t("production.perte.corrigee", { motif: perte.correction.motif })}</span>}
      </th>
      <td data-libelle={t("production.perte.quantiteCourte")}>{quantiteEcrite(perte, references, t, langue)}</td>
      <td data-libelle={t("production.perte.categorie")}>{libelleReference(references.categoriesPerte, perte.categorieId, langue)}</td>
      <td data-libelle={t("production.perte.cause")}>{libelleReference(references.causesPerte, perte.causeId, langue)}</td>
      <td data-libelle={t("production.perte.valeur")}>{valeurEcrite(perte, t, langue)}</td>
      <td data-libelle={t("production.perte.actions")}>
        {peutEnregistrer ? (
          <button type="button" onClick={(evenement) => onCorriger(perte, evenement.currentTarget)}>{t("production.perte.corriger", { objet: perte.objet.nom })}</button>
        ) : "—"}
      </td>
    </tr>
  );
}

/** Pertes en vigueur du site ce jour-là (EF-46, EF-50) : une perte corrigée est remplacée par sa correction motivée. */
export function TableauPertes({ siteId, jour, references, peutEnregistrer, onCorriger }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const pertes = usePertes(siteId, jour, page);
  if (pertes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (pertes.isError) return <AlerteErreur erreur={pertes.error} />;
  if (pertes.data.elements.length === 0) return <p>{t("production.perte.aucune")}</p>;
  return (
    <>
      <table className="tableau-registre">
        <caption>{t("production.perte.duJour")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("production.perte.heure")}</th>
            <th scope="col">{t("production.perte.objet")}</th>
            <th scope="col">{t("production.perte.quantiteCourte")}</th>
            <th scope="col">{t("production.perte.categorie")}</th>
            <th scope="col">{t("production.perte.cause")}</th>
            <th scope="col">{t("production.perte.valeur")}</th>
            <th scope="col">{t("production.perte.actions")}</th>
          </tr>
        </thead>
        <tbody>
          {pertes.data.elements.map((perte) => (
            <LignePerte key={perte.id} perte={perte} references={references} peutEnregistrer={peutEnregistrer} onCorriger={onCorriger} />
          ))}
        </tbody>
      </table>
      <Pagination page={pertes.data.page} totalPages={pertes.data.totalPages} onChanger={setPage} />
    </>
  );
}
