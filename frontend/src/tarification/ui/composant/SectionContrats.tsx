import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useContrats } from "../../application/cas-utilisation/useTarification";
import type { Contrat, References } from "../../domaine/modele/Tarification";
import { nomFournisseur, nomSite } from "../../domaine/regle/formatage";

interface ProprietesTableau {
  readonly contrats: readonly Contrat[];
  readonly references: References;
}

/** Contrats de la page : le numéro mène à la fiche ; les sites desservis et l'état sont écrits en texte. */
function TableauContrats({ contrats, references }: ProprietesTableau) {
  const { t } = useTranslation();
  const colonnes = {
    numero: t("tarification.contrats.colonne.numero"), fournisseur: t("tarification.contrats.colonne.fournisseur"),
    periode: t("tarification.contrats.colonne.periode"), sites: t("tarification.contrats.colonne.sites"),
    prix: t("tarification.contrats.colonne.prixConvenus"), etat: t("tarification.contrats.colonne.etat"),
  };
  return (
    <table className="tableau-empile">
      <thead>
        <tr>
          {Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {contrats.map((contrat) => (
          <tr key={contrat.id}>
            <td data-libelle={colonnes.numero}>
              <Link to={`/approvisionnement/prix/contrats/${encodeURIComponent(contrat.id)}`}>{contrat.numero}</Link>
            </td>
            <td data-libelle={colonnes.fournisseur}>{nomFournisseur(references, contrat.fournisseurId)}</td>
            <td data-libelle={colonnes.periode}>{t("tarification.listes.periode", { debut: contrat.debut, fin: contrat.fin })}</td>
            <td data-libelle={colonnes.sites}>{contrat.siteIds.map((site) => nomSite(references, site)).join(", ")}</td>
            <td data-libelle={colonnes.prix}>{contrat.nombrePrixConvenus}</td>
            <td data-libelle={colonnes.etat}>{t(`tarification.etatContrat.${contrat.etat}`)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

interface Proprietes {
  readonly references: References;
}

/** Contrats d'approvisionnement du tenant (VF-03, EF-43), paginés ; le nombre de contrats est annoncé. */
export function SectionContrats({ references }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const contrats = useContrats("", page);
  const annonce = contrats.isSuccess ? t("tarification.contrats.resultats", { count: contrats.data.total }) : t("commun.chargement");
  return (
    <>
      <p role="status" aria-live="polite">{contrats.isError ? "" : annonce}</p>
      {contrats.isError && <AlerteErreur erreur={contrats.error} />}
      {contrats.isSuccess && contrats.data.elements.length === 0 && <p>{t("tarification.contrats.aucun")}</p>}
      {contrats.isSuccess && contrats.data.elements.length > 0 && (
        <>
          <TableauContrats contrats={contrats.data.elements} references={references} />
          <Pagination page={contrats.data.page} totalPages={contrats.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}
