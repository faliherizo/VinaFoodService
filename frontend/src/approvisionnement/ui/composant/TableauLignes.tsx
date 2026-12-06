import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { LigneCommande, Unite } from "../../domaine/modele/Commande";
import { estAjustee, quantiteSaisie } from "../../domaine/regle/commandes";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly lignes: readonly LigneCommande[];
  readonly unites: readonly Unite[];
  /** Saisie de la quantité commandée ; absente, les quantités sont en lecture seule. */
  readonly onCommander: ((ligne: LigneCommande, quantite: number) => void) | undefined;
  readonly enCours: boolean;
}

/** Quantité en unité principale de la denrée, avec le code de l'unité s'il est connu. */
function useQuantitePrincipale(unites: readonly Unite[]): (valeur: number, uniteId: string) => string {
  const { i18n } = useTranslation();
  return (valeur, uniteId) => {
    const unite = unites.find((candidate) => candidate.id === uniteId);
    const nombre = formaterNombre(valeur, i18n.language);
    return unite === undefined ? nombre : `${nombre} ${unite.libelles[i18n.language] ?? unite.code}`;
  };
}

interface ProprietesSaisie {
  readonly ligne: LigneCommande;
  readonly onCommander: (ligne: LigneCommande, quantite: number) => void;
  readonly enCours: boolean;
}

/** Champ « Commandé » au nom complet (denrée et format) ; une saisie hors règles est refusée avant l'envoi, avec son motif. */
function SaisieQuantite({ ligne, onCommander, enCours }: ProprietesSaisie) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const [texte, setTexte] = useState(formaterNombre(ligne.quantite, i18n.language));
  const [estInvalide, setEstInvalide] = useState(false);
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const quantite = quantiteSaisie(texte);
    setEstInvalide(quantite === null);
    if (quantite !== null) onCommander(ligne, quantite);
  };
  return (
    <form className="saisie-quantite" onSubmit={envoyer} noValidate>
      <label htmlFor={id} className="visuellement-masque">
        {t("approvisionnement.ligne.quantite", { denree: ligne.denree, format: ligne.format })}</label>
      <input id={id} inputMode="decimal" value={texte} onChange={(evenement) => setTexte(evenement.currentTarget.value)}
        aria-invalid={estInvalide} aria-describedby={estInvalide ? `${id}-erreur` : undefined} />
      <button type="submit" disabled={enCours}>{t("approvisionnement.ligne.enregistrer", { denree: ligne.denree })}</button>
      {estInvalide && <p id={`${id}-erreur`} className="erreur-champ">{t("commun.erreur.approvisionnement.commande.quantite-invalide")}</p>}
    </form>
  );
}

function LigneTableau({ ligne, unites, onCommander, enCours }: Omit<Proprietes, "lignes"> & { readonly ligne: LigneCommande }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const principale = useQuantitePrincipale(unites);
  return (
    <tr>
      <th scope="row">{ligne.denree || t("approvisionnement.inconnu")}<br /><small>{`${ligne.codeProduit} · ${ligne.format}`}</small></th>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.besoin")}>{principale(ligne.besoinMenus, ligne.uniteId)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.stock")}>{principale(ligne.stock, ligne.uniteId)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.enAttente")}>{principale(ligne.enAttente, ligne.uniteId)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.net")}>{principale(ligne.net, ligne.uniteId)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.commande")}>
        {onCommander === undefined ? formaterNombre(ligne.quantite, i18n.language)
          : <SaisieQuantite key={ligne.quantite} ligne={ligne} onCommander={onCommander} enCours={enCours} />}
        {estAjustee(ligne) && <p>{t("approvisionnement.ligne.proposee", { quantite: formaterNombre(ligne.proposee, i18n.language) })}</p>}
      </td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.prix")}>{montant(ligne.prix)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.ligne.montant")}>{montant(ligne.montant)}</td>
    </tr>
  );
}

/** Colonnes chiffrées, dans l'ordre de la maquette 12 (clés de traduction sous `approvisionnement.ligne`). */
const COLONNES = ["besoin", "stock", "enAttente", "net", "commande", "prix", "montant"] as const;

/**
 * Lignes de la commande (maquette 12) : besoin, inventaire et en attente en unité principale, commandé en unités de commande du
 * fournisseur. Sous 36 rem, chaque ligne devient une carte libellée (1.4.10).
 */
export function TableauLignes({ lignes, unites, onCommander, enCours }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-commandes">
      <caption>{t("approvisionnement.ligne.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("approvisionnement.ligne.denree")}</th>
          {COLONNES.map((colonne) => (
            <th key={colonne} scope="col" className="nombre">{t(`approvisionnement.ligne.${colonne}`)}</th>))}
        </tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => <LigneTableau key={ligne.denreeId} ligne={ligne} unites={unites} onCommander={onCommander} enCours={enCours} />)}
      </tbody>
    </table>
  );
}
