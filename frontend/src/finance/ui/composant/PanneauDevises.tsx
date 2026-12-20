import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDevises, useTauxChange } from "../../application/cas-utilisation/useBudgets";
import type { ParametresDevise, TauxChange } from "../../domaine/modele/Budgets";
import { useFormatJour } from "./useFormatsControle";

/** Un code de devise compte trois lettres : la liste n'est filtrée qu'une fois le code complet. */
const LONGUEUR_CODE = 3;

/** Taux écrit selon la langue, sans arrondi visible (dix décimales au plus, comme en base). */
function useFormatTaux(): (taux: number) => string {
  const { i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 10 });
  return (taux: number) => format.format(taux);
}

function TableauTaux({ taux }: { readonly taux: readonly TauxChange[] }) {
  const { t } = useTranslation();
  const jour = useFormatJour();
  const nombre = useFormatTaux();
  const colonnes = { devise: t("budgets.devises.colonne.devise"), dateEffet: t("budgets.devises.colonne.dateEffet"),
    taux: t("budgets.devises.colonne.taux"), source: t("budgets.devises.colonne.source"), ajout: t("budgets.devises.colonne.ajout") };
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.devises.tauxTitre")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {taux.map((ligne) => (
          <tr key={ligne.id}>
            <th scope="row" data-libelle={colonnes.devise}>{ligne.devise}</th>
            <td data-libelle={colonnes.dateEffet}>{jour(ligne.dateEffet)}</td>
            <td data-libelle={colonnes.taux} className="montant">{nombre(ligne.taux)}</td>
            <td data-libelle={colonnes.source}>{t(`budgets.devises.source.${ligne.source}`)}</td>
            <td data-libelle={colonnes.ajout}>{ligne.ajoutePar}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Devise de tenue et commande qui la change ; le serveur la fige dès le premier budget ou la première écriture. */
function DeviseTenue({ onChanger }: { readonly onChanger: (parametres: ParametresDevise) => void }) {
  const { t } = useTranslation();
  const parametres = useDevises();
  const donnees = parametres.data;
  return (
    <section aria-label={t("budgets.devises.titreTenue")}>
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {donnees !== undefined && (
        <>
          <p className="valeur-principale">{t("budgets.devises.tenue", { devise: donnees.deviseTenue })}</p>
          <p>{t("budgets.devises.figee")}</p>
          <button type="button" onClick={() => onChanger(donnees)}>{t("budgets.devises.changer")}</button>
        </>
      )}
    </section>
  );
}

/** Taux de change du tenant, filtrés par devise complète et paginés. */
function ListeTaux({ onAjouter }: { readonly onAjouter: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const [saisie, setSaisie] = useState("");
  const [page, setPage] = useState(1);
  const taux = useTauxChange(saisie.length === LONGUEUR_CODE ? saisie : "", page);
  const elements = taux.data?.elements ?? [];
  const filtrer = (valeur: string) => {
    setSaisie(valeur.trim().toUpperCase());
    setPage(1);
  };
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h3 id={`${id}-titre`}>{t("budgets.devises.tauxTitre")}</h3>
      <div className="barre-controle">
        <div className="champ">
          <label htmlFor={id}>{t("budgets.devises.filtreDevise")}</label>
          <input id={id} value={saisie} maxLength={LONGUEUR_CODE} placeholder={t("budgets.devises.toutes")} autoComplete="off"
            onChange={(evenement) => filtrer(evenement.currentTarget.value)} />
        </div>
        <div className="actions"><button type="button" onClick={onAjouter}>{t("budgets.devises.ajouter")}</button></div>
      </div>
      {taux.isPending && <p role="status">{t("commun.chargement")}</p>}
      {taux.isError && <AlerteErreur erreur={taux.error} />}
      {taux.data !== undefined && elements.length === 0 && <p>{t("budgets.devises.vide")}</p>}
      {taux.data !== undefined && elements.length > 0 && (
        <><TableauTaux taux={elements} /><Pagination page={page} totalPages={taux.data.totalPages} onChanger={setPage} /></>
      )}
    </section>
  );
}

/**
 * Devises (VF-44, EF-51 ; ADR 0172) : devise de tenue des livres et référentiel des taux de change datés, en ajout seul
 * (`finance.parametrer`). Une facture en devise étrangère est convertie au taux en vigueur à sa date.
 */
export function PanneauDevises({ onChangerTenue, onAjouterTaux }: { readonly onChangerTenue: (parametres: ParametresDevise) => void;
  readonly onAjouterTaux: () => void }) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t("budgets.devises.explication")}</p>
      <DeviseTenue onChanger={onChangerTenue} />
      <ListeTaux onAjouter={onAjouterTaux} />
    </>
  );
}
