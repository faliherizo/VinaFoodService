import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Commande } from "../../domaine/modele/Commande";
import { useFormatMontant } from "./useFormatMontant";

const JOUR_MS = 86_400_000;

/** Jours de menus couverts, bornes comprises ; dates civiles lues en UTC. */
function joursCouverts(du: string, au: string): number {
  return Math.round((Date.parse(`${au}T00:00:00Z`) - Date.parse(`${du}T00:00:00Z`)) / JOUR_MS) + 1;
}

/** Montant estimé, lignes, jours de menus couverts et auteur de la préparation (maquette 12). */
export function IndicateursCommande({ commande }: { readonly commande: Commande }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const indicateurs = [
    ["montant", montant(commande.montant)],
    ["lignes", formaterNombre(commande.lignesCommandees.filter((ligne) => ligne.quantite > 0).length, i18n.language)],
    ["jours", formaterNombre(joursCouverts(commande.du, commande.au), i18n.language)],
    ["auteur", commande.preparation.par],
  ] as const;
  return (
    <ul className="indicateurs" aria-label={t("approvisionnement.indicateur.legende")}>
      {indicateurs.map(([cle, valeur]) => (
        <li key={cle} className="indicateur">
          <span className="indicateur-libelle">{t(`approvisionnement.indicateur.${cle}`)}</span>
          <span className="indicateur-valeur">{valeur}</span>
        </li>))}
    </ul>
  );
}
