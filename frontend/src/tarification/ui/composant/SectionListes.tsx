import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useListes } from "../../application/cas-utilisation/useTarification";
import type { References } from "../../domaine/modele/Tarification";
import { libelleFournisseur } from "../../domaine/regle/formatage";
import { TableauListes } from "./TableauListes";

interface Proprietes {
  readonly references: References;
  /** Vrai : seules les listes en examen ou rejetées (onglet « Quarantaine »). */
  readonly quarantaine: boolean;
}

interface ProprietesPage {
  readonly references: References;
  readonly quarantaine: boolean;
  readonly fournisseurId: string;
}

/** États d'une page de listes : chargement, erreur, aucune liste, tableau paginé ; le nombre de listes est annoncé. */
function PageDeListes({ references, quarantaine, fournisseurId }: ProprietesPage) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const listes = useListes({ fournisseurId, quarantaine }, page);
  const prefixe = quarantaine ? "tarification.quarantaine" : "tarification.listes";
  const annonce = listes.isSuccess ? t(`${prefixe}.resultats`, { count: listes.data.total }) : t("commun.chargement");
  return (
    <>
      <p role="status" aria-live="polite">{listes.isError ? "" : annonce}</p>
      {listes.isError && <AlerteErreur erreur={listes.error} />}
      {listes.isSuccess && listes.data.elements.length === 0 && <p>{t(`${prefixe}.aucune`)}</p>}
      {listes.isSuccess && listes.data.elements.length > 0 && (
        <>
          <TableauListes listes={listes.data.elements} references={references} />
          <Pagination page={listes.data.page} totalPages={listes.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

/** Listes de prix du tenant, filtrables par fournisseur ; la page revient à la première quand le filtre change. */
export function SectionListes({ references, quarantaine }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [fournisseurId, setFournisseurId] = useState("");
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t(quarantaine ? "tarification.quarantaine.titre" : "tarification.listes.titre")}</h2>
      <div className="champ filtre-fournisseur">
        <label htmlFor={`${id}-fournisseur`}>{t("tarification.listes.filtreFournisseur")}</label>
        <select id={`${id}-fournisseur`} value={fournisseurId} onChange={(evenement) => setFournisseurId(evenement.target.value)}>
          <option value="">{t("tarification.listes.tousFournisseurs")}</option>
          {references.fournisseurs.map((fournisseur) => (
            <option key={fournisseur.id} value={fournisseur.id}>{libelleFournisseur(fournisseur)}</option>
          ))}
        </select>
      </div>
      <PageDeListes key={fournisseurId} references={references} quarantaine={quarantaine} fournisseurId={fournisseurId} />
    </section>
  );
}
