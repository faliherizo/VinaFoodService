import { useTranslation } from "react-i18next";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { dessertDesSites, type Partenaire } from "../../domaine/modele/Partenaire";

interface Proprietes {
  readonly partenaires: readonly Partenaire[];
  /** Prestataire dont les affectations sont affichées, s'il y en a un. */
  readonly choisi: string | null;
  readonly onAffectations: (partenaire: Partenaire) => void;
}

interface ProprietesLigne extends Omit<Proprietes, "partenaires"> {
  readonly partenaire: Partenaire;
}

/** Une organisation : code et nom, numéro externe s'il existe, nature ; un prestataire ouvre ses affectations. */
function LignePartenaire({ partenaire, choisi, onAffectations }: ProprietesLigne) {
  const { t } = useTranslation();
  return (
    <tr>
      <td>
        {`${partenaire.code} — ${partenaire.nom}`}
        {partenaire.numeroExterne !== null && <><br />{t("organisation.partenaires.numero", { numero: partenaire.numeroExterne })}</>}
      </td>
      <td>{t(`organisation.partenaires.nature.${partenaire.nature}`)}</td>
      <td>
        {dessertDesSites(partenaire)
          ? (
            <button type="button" aria-pressed={choisi === partenaire.id} onClick={() => onAffectations(partenaire)}>
              {t("organisation.partenaires.action.affectations", { code: partenaire.code })}
            </button>
          )
          : t("organisation.partenaires.sansSite")}
      </td>
    </tr>
  );
}

/** Organisations partenaires d'une nature ; chaque action nomme l'organisation visée (noms accessibles distincts). */
export function TableauPartenaires({ partenaires, ...actions }: Proprietes) {
  const { t } = useTranslation();
  const liste = useListePaginee(partenaires, (partenaire) => `${partenaire.code} ${partenaire.nom} ${partenaire.numeroExterne ?? ""}`);
  return (
    <NavigationListe liste={liste} total={partenaires.length}>
      <table>
        <thead>
          <tr>
            <th scope="col">{t("organisation.partenaires.colonne.organisation")}</th>
            <th scope="col">{t("organisation.partenaires.colonne.nature")}</th>
            <th scope="col">{t("organisation.partenaires.colonne.sites")}</th>
          </tr>
        </thead>
        <tbody>
          {liste.visibles.map((partenaire) => <LignePartenaire key={partenaire.id} partenaire={partenaire} {...actions} />)}
        </tbody>
      </table>
    </NavigationListe>
  );
}
