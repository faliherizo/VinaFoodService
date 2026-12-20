import type { LigneRapport, RapportCouts, TypeRapport } from "../../domaine/modele/Rapport";
import { colonnesSimples, signe } from "../../domaine/regle/rapports";
import { MontantRapport, MontantSigne } from "./MontantRapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly rapport: RapportCouts;
  readonly formats: FormatsRapport;
}

function Pourcentage({ valeur, formats }: { readonly valeur: number | null; readonly formats: FormatsRapport }) {
  if (valeur === null) return null;
  return (
    <>
      <span aria-hidden="true"> ({formats.pourcentageSigne(valeur)})</span>
      <span className="visuellement-masque">
        , {formats.t(`pilotage.signe.${signe(valeur)}`, { montant: formats.pourcentage(Math.abs(valeur)) })}
      </span>
    </>
  );
}

interface ProprietesComparees {
  readonly ligne: LigneRapport;
  readonly formats: FormatsRapport;
  readonly avecAttribution: boolean;
  /** Noms des périodes, écrits devant chaque montant quand la ligne devient une carte (390 px). */
  readonly periodes: readonly [string, string];
}

function CellulesComparees({ ligne, formats, avecAttribution, periodes }: ProprietesComparees) {
  const { t } = formats;
  return (
    <>
      <td data-libelle={periodes[0]}><MontantRapport valeur={ligne.montantA} formats={formats} estMinimum={ligne.partielA} /></td>
      <td data-libelle={periodes[1]}><MontantRapport valeur={ligne.montantB} formats={formats} estMinimum={ligne.partielB} /></td>
      <td data-libelle={t("pilotage.tableau.ecart")}>
        <MontantSigne valeur={ligne.ecart} formats={formats} /><Pourcentage valeur={ligne.ecartPourcentage} formats={formats} />
      </td>
      {avecAttribution && (
        <>
          <td data-libelle={t("pilotage.tableau.prix")}><MontantSigne valeur={ligne.attribution?.prix ?? null} formats={formats} /></td>
          <td data-libelle={t("pilotage.tableau.recettes")}><MontantSigne valeur={ligne.attribution?.recettes ?? null} formats={formats} /></td>
          <td data-libelle={t("pilotage.tableau.ingredients")}>
            <MontantSigne valeur={ligne.attribution?.ingredients ?? null} formats={formats} />
          </td>
        </>
      )}
    </>
  );
}

function CellulesSimples({ rapport, ligne, formats }: { readonly rapport: TypeRapport; readonly ligne: LigneRapport;
  readonly formats: FormatsRapport }) {
  const { t } = formats;
  const [, quantite, coutUnitaire] = colonnesSimples(rapport);
  return (
    <>
      <td data-libelle={t("pilotage.tableau.montant")}><MontantRapport valeur={ligne.montantA} formats={formats} estMinimum={ligne.partielA} /></td>
      {quantite !== undefined && coutUnitaire !== undefined && (
        <>
          <td data-libelle={t(`pilotage.tableau.${quantite}`)}>{formats.nombre(ligne.quantiteA)}</td>
          <td data-libelle={t(`pilotage.tableau.${coutUnitaire}`)}>
            <MontantRapport valeur={ligne.coutUnitaireA} formats={formats} estMinimum={ligne.partielA} />
          </td>
          <td data-libelle={t("pilotage.tableau.ecartMoyenne")}><MontantSigne valeur={ligne.ecartMoyenne} formats={formats} /></td>
        </>
      )}
    </>
  );
}

function EnTetes({ rapport, formats, periodeA, periodeB }: { readonly rapport: RapportCouts; readonly formats: FormatsRapport;
  readonly periodeA: string; readonly periodeB: string }) {
  const { t } = formats;
  const colonnes = rapport.periodeB === null
    ? colonnesSimples(rapport.rapport).map((cle) => t(`pilotage.tableau.${cle}`))
    : [periodeA, periodeB, t("pilotage.tableau.ecart"),
      ...(rapport.rapport === "SERVI" ? ["prix", "recettes", "ingredients"].map((cle) => t(`pilotage.tableau.${cle}`)) : [])];
  return (
    <thead>
      <tr>
        <th scope="col">{t(`pilotage.axe.${rapport.axe}`)}</th>
        {colonnes.map((colonne) => <th key={colonne} scope="col">{colonne}</th>)}
      </tr>
    </thead>
  );
}

/**
 * Lignes consolidées de la page (EF-14) ; comparées, l'écart et sa décomposition (EF-15, EF-16) : « dû aux prix », « dû aux
 * recettes », « dû aux ingrédients ». Le total de toutes les lignes est en pied de tableau. Sous 48 rem, chaque ligne devient une
 * carte dont chaque cellule écrit son en-tête : aucun défilement horizontal à 390 px.
 */
export function TableauRapport({ rapport, formats }: Proprietes) {
  const { t } = formats;
  const compare = rapport.periodeB !== null;
  const avecAttribution = compare && rapport.rapport === "SERVI";
  const periodeA = formats.periode(rapport.periodicite, rapport.periodeA);
  const periodeB = rapport.periodeB === null ? "" : formats.periode(rapport.periodicite, rapport.periodeB);
  const legende = !compare ? t("pilotage.tableau.resultats", { periode: periodeA })
    : t(avecAttribution ? "pilotage.tableau.attribution" : "pilotage.tableau.comparaison", { a: periodeA, b: periodeB });
  const cellules = (ligne: LigneRapport) => (compare ? <CellulesComparees ligne={ligne} formats={formats} avecAttribution={avecAttribution}
    periodes={[periodeA, periodeB]} />
    : <CellulesSimples rapport={rapport.rapport} ligne={ligne} formats={formats} />);
  return (
    <table className="tableau-pilotage">
      <caption>{legende}</caption>
      <EnTetes rapport={rapport} formats={formats} periodeA={periodeA} periodeB={periodeB} />
      <tbody>
        {rapport.lignes.elements.map((ligne, rang) => (
          <tr key={ligne.cle ?? `ligne-${String(rang)}`}>
            <th scope="row">{formats.libelleLigne(rapport.axe, ligne)}</th>
            {cellules(ligne)}
          </tr>
        ))}
      </tbody>
      <tfoot>
        <tr className="total">
          <th scope="row">{t("pilotage.tableau.total")}</th>
          {cellules(rapport.total)}
        </tr>
      </tfoot>
    </table>
  );
}
