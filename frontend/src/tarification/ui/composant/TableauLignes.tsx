import { useTranslation } from "react-i18next";
import type { LignePrix } from "../../domaine/modele/Tarification";
import { formaterMontant, formaterVariation } from "../../domaine/regle/formatage";

interface Proprietes {
  readonly lignes: readonly LignePrix[];
  /** Absents : l'utilisateur n'a pas `tarification.ecrire`, l'examen n'est pas proposé. */
  readonly onAccepter?: ((ligne: LignePrix) => void) | undefined;
  readonly onRejeter?: ((ligne: LignePrix) => void) | undefined;
  readonly enCours: boolean;
}

function Montant({ valeur }: { readonly valeur: number | null }) {
  const { t, i18n } = useTranslation();
  return valeur === null ? <>{t("tarification.lignes.aucun")}</>
    : <>{t("tarification.montant", { montant: formaterMontant(valeur, i18n.language) })}</>;
}

/** Erreurs de la ligne, chacune avec sa colonne (rapport par ligne et par colonne, CA-4) ; ou le motif d'un rejet. */
function Remarques({ ligne }: { readonly ligne: LignePrix }) {
  const { t } = useTranslation();
  if (ligne.motif !== null) return <p>{t("tarification.lignes.motif", { motif: ligne.motif })}</p>;
  if (ligne.erreurs.length === 0) return null;
  return (
    <ul className="erreurs-ligne">
      {ligne.erreurs.map((erreur) => (
        <li key={`${erreur.colonne ?? "ligne"}-${erreur.code}`}>
          {erreur.colonne === null ? t(`commun.erreur.${erreur.code}`)
            : t("tarification.lignes.erreurColonne", { colonne: erreur.colonne, message: t(`commun.erreur.${erreur.code}`) })}
        </li>
      ))}
    </ul>
  );
}

type Colonnes = Readonly<Record<"numero" | "article" | "ancien" | "nouveau" | "variation" | "statut" | "actions", string>>;

interface ProprietesRangee extends Omit<Proprietes, "lignes"> {
  readonly ligne: LignePrix;
  readonly colonnes: Colonnes;
}

/** Une ligne, chaque cellule portant son libellé de colonne (lecture empilée sur téléphone). */
function Rangee({ ligne, colonnes, onAccepter, onRejeter, enCours }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <td data-libelle={colonnes.numero}>{ligne.numero}</td>
      <td data-libelle={colonnes.article}>
        {ligne.codeProduit}
        {ligne.designation !== null && <span className="detail-ligne">{ligne.designation}</span>}
        {ligne.format !== null && <span className="detail-ligne">{ligne.format}</span>}
      </td>
      <td data-libelle={colonnes.ancien}><Montant valeur={ligne.ancienPrix} /></td>
      <td data-libelle={colonnes.nouveau}>
        {ligne.prix === null ? t("tarification.lignes.saisi", { valeur: ligne.prixSaisi }) : <Montant valeur={ligne.prix} />}
      </td>
      <td data-libelle={colonnes.variation}>
        {ligne.variation === null ? t("tarification.lignes.aucun") : formaterVariation(ligne.variation, i18n.language)}
      </td>
      <td data-libelle={colonnes.statut}>
        {t(`tarification.statut.${ligne.statut}`)}
        <Remarques ligne={ligne} />
      </td>
      <td data-libelle={colonnes.actions}>
        {ligne.statut === "EN_QUARANTAINE" && onAccepter !== undefined && onRejeter !== undefined && (
          <div className="actions">
            <button type="button" disabled={enCours} onClick={() => onAccepter(ligne)}
              aria-label={t("tarification.lignes.accepterLigne", { numero: ligne.numero })}>{t("tarification.lignes.accepter")}</button>
            <button type="button" className="destructeur" disabled={enCours} onClick={() => onRejeter(ligne)}
              aria-label={t("tarification.lignes.rejeterLigne", { numero: ligne.numero })}>{t("tarification.lignes.rejeter")}</button>
          </div>
        )}
      </td>
    </tr>
  );
}

/** Lignes d'une liste : ancien et nouveau prix, variation signée (jamais la seule couleur), statut et remarques ; examen proposé. */
export function TableauLignes({ lignes, onAccepter, onRejeter, enCours }: Proprietes) {
  const { t } = useTranslation();
  const colonnes: Colonnes = {
    numero: t("tarification.lignes.colonne.numero"), article: t("tarification.lignes.colonne.article"),
    ancien: t("tarification.lignes.colonne.ancien"), nouveau: t("tarification.lignes.colonne.nouveau"),
    variation: t("tarification.lignes.colonne.variation"), statut: t("tarification.lignes.colonne.statut"),
    actions: t("tarification.lignes.colonne.actions"),
  };
  return (
    <table className="tableau-empile tableau-lignes">
      <thead>
        <tr>
          {Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => (
          <Rangee key={ligne.numero} ligne={ligne} colonnes={colonnes} enCours={enCours} onAccepter={onAccepter} onRejeter={onRejeter} />
        ))}
      </tbody>
    </table>
  );
}
