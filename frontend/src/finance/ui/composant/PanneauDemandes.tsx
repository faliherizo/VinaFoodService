import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDemandes } from "../../application/cas-utilisation/useControlePrix";
import { ETATS_DEMANDE, type Demande, type EtatDemande } from "../../domaine/modele/ControlePrix";
import { useFormatDevise } from "./useFormatsControle";

/** Demandes de la page ; à 390 px, une carte par demande. */
function TableauDemandes({ demandes, onOuvrir }: { readonly demandes: readonly Demande[]; readonly onOuvrir: (demande: Demande) => void }) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const colonnes = { numero: t("controlePrix.demandes.colonne.numero"), nature: t("controlePrix.demandes.colonne.nature"),
    fournisseur: t("controlePrix.demandes.colonne.fournisseur"), facture: t("controlePrix.demandes.colonne.facture"),
    montant: t("controlePrix.demandes.colonne.montant"), etat: t("controlePrix.demandes.colonne.etat"),
    actions: t("controlePrix.demandes.colonne.actions") };
  return (
    <table className="tableau-controle">
      <thead>
        <tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {demandes.map((demande) => (
          <tr key={demande.id}>
            <th scope="row" data-libelle={colonnes.numero}>{demande.numero}</th>
            <td data-libelle={colonnes.nature}>{t(`controlePrix.nature.${demande.nature}`)}</td>
            <td data-libelle={colonnes.fournisseur}>{demande.fournisseurNom}</td>
            <td data-libelle={colonnes.facture}>{demande.factureNumero}</td>
            <td data-libelle={colonnes.montant} className="montant">{devise(demande.montant, demande.devise)}</td>
            <td data-libelle={colonnes.etat}>{t(`controlePrix.etat.${demande.etat}`)}</td>
            <td data-libelle={colonnes.actions}>
              <button type="button" onClick={() => onOuvrir(demande)}>{t("controlePrix.demandes.ouvrir", { numero: demande.numero })}</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Demandes de crédit et de charge du tenant (ou du fournisseur), filtrées par état, par page. */
export function PanneauDemandes({ onOuvrir }: { readonly onOuvrir: (demande: Demande) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const [etat, setEtat] = useState<EtatDemande | "">("");
  const [page, setPage] = useState(1);
  const demandes = useDemandes(etat, page);
  const choisir = (valeur: string) => {
    setEtat(valeur as EtatDemande | "");
    setPage(1);
  };
  return (
    <>
      <div className="champ">
        <label htmlFor={id}>{t("controlePrix.demandes.filtreEtat")}</label>
        <select id={id} value={etat} onChange={(evenement) => choisir(evenement.currentTarget.value)}>
          <option value="">{t("controlePrix.demandes.tousEtats")}</option>
          {ETATS_DEMANDE.map((valeur) => <option key={valeur} value={valeur}>{t(`controlePrix.etat.${valeur}`)}</option>)}
        </select>
      </div>
      {demandes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {demandes.isError && <AlerteErreur erreur={demandes.error} />}
      {demandes.data?.elements.length === 0 && <p>{t("controlePrix.demandes.vide")}</p>}
      {demandes.data !== undefined && demandes.data.elements.length > 0 && (
        <>
          <TableauDemandes demandes={demandes.data.elements} onOuvrir={onOuvrir} />
          <Pagination page={page} totalPages={demandes.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}
