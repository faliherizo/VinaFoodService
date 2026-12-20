import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useLots } from "../../application/cas-utilisation/useInventaire";
import type { FiltreLots, Lot, Reference } from "../../domaine/modele/Inventaire";
import { ErreurLecture } from "./ErreurLecture";
import { EtiquetteEcheance } from "./EtiquetteEcheance";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly siteId: string;
  readonly unites: readonly Reference[];
}

function Ligne({ lot, unites }: { readonly lot: Lot; readonly unites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const jour = (valeur: string | null) => (valeur === null ? "—" : formaterDateCivile(valeur, i18n.language));
  return (
    <tr>
      <th scope="row">{lot.nom === "" ? t("inventaire.denreeInconnue") : lot.nom}</th>
      <td data-libelle={t("inventaire.lots.numero")}>{lot.numero ?? t("inventaire.lots.sansNumero")}</td>
      <td data-libelle={t("inventaire.lots.peremption")}>{jour(lot.peremption)}</td>
      <td className="nombre" data-libelle={t("inventaire.lots.restant")}>{quantite(lot.quantiteRestante, lot.uniteId)}</td>
      <td data-libelle={t("inventaire.lots.lieu")}>{lot.lieu?.nom ?? "—"}</td>
      <td data-libelle={t("inventaire.lots.congeleLe")}>{jour(lot.congeleLe)}</td>
      <td data-libelle={t("inventaire.lots.echeance")}>
        {lot.echeance === null ? t("inventaire.lots.aucuneEcheance") : <EtiquetteEcheance echeance={lot.echeance} cle="lots" />}
      </td>
    </tr>
  );
}

function TableauLots({ lots, unites }: { readonly lots: readonly Lot[]; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.lots.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.lots.denree")}</th>
          <th scope="col">{t("inventaire.lots.numero")}</th>
          <th scope="col">{t("inventaire.lots.peremption")}</th>
          <th scope="col" className="nombre">{t("inventaire.lots.restant")}</th>
          <th scope="col">{t("inventaire.lots.lieu")}</th>
          <th scope="col">{t("inventaire.lots.congeleLe")}</th>
          <th scope="col">{t("inventaire.lots.echeance")}</th>
        </tr>
      </thead>
      <tbody>{lots.map((lot) => <Ligne key={lot.id} lot={lot} unites={unites} />)}</tbody>
    </table>
  );
}

/** Recherche d'un numéro de lot du fournisseur (rappel de produits, VF-55) : envoyée par « Chercher », retirée par « Effacer ». */
function RechercheNumero({ numero, erreur, onChercher }: { readonly numero: string; readonly erreur: unknown;
  readonly onChercher: (numero: string) => void }) {
  const { t } = useTranslation();
  const chercher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onChercher(valeurDuChamp(new FormData(evenement.currentTarget), "numero").trim());
  };
  return (
    <form role="search" className="recherche-lot" onSubmit={chercher} noValidate>
      <ChampFormulaire key={numero} libelle={t("inventaire.lots.rechercheNumero")} nom="numero" erreur={erreur}
        aide={t("inventaire.lots.aideRechercheNumero")} valeurInitiale={numero} />
      <div className="actions">
        <button type="submit">{t("inventaire.lots.chercher")}</button>
        {numero !== "" && <button type="button" onClick={() => onChercher("")}>{t("inventaire.lots.effacer")}</button>}
      </div>
    </form>
  );
}

function MessageAucun({ filtre }: { readonly filtre: FiltreLots }) {
  const { t } = useTranslation();
  if (filtre.numero !== "") return <p>{t("inventaire.lots.aucunNumero", { numero: filtre.numero })}</p>;
  return <p>{t(filtre.aEcheance ? "inventaire.lots.aucunAEcheance" : "inventaire.lots.aucun")}</p>;
}

/**
 * Onglet « Lots et péremption » (VF-12, EF-34) : lots restants du premier périmé ; filtre de ceux qui approchent de l'échéance ;
 * recherche par numéro de lot du fournisseur (rappel de produits, VF-55).
 */
export function PanneauLots({ siteId, unites }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [filtre, setFiltre] = useState<FiltreLots>({ aEcheance: false, numero: "" });
  const [page, setPage] = useState(1);
  const lots = useLots(siteId, filtre, page);
  const aEcheance = filtre.aEcheance;
  return (
    <>
      <p>{t("inventaire.lots.explication")}</p>
      <RechercheNumero numero={filtre.numero} erreur={lots.error}
        onChercher={(numero) => { setFiltre({ ...filtre, numero }); setPage(1); }} />
      <div className="case">
        <input id={id} type="checkbox" checked={aEcheance} onChange={(evenement) => { setFiltre({ ...filtre, aEcheance: evenement.currentTarget.checked }); setPage(1); }} />
        <label htmlFor={id}>{t("inventaire.lots.seulementAEcheance")}</label>
      </div>
      {lots.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lots.isError && <ErreurLecture erreur={lots.error} />}
      {lots.data?.elements.length === 0 && <MessageAucun filtre={filtre} />}
      {lots.data !== undefined && lots.data.elements.length > 0 && (
        <>
          <TableauLots lots={lots.data.elements} unites={unites} />
          <Pagination page={lots.data.page} totalPages={lots.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}
