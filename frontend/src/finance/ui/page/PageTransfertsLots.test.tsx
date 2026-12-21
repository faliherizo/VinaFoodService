import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuFinance, permissionsFinance } from "../../../test/donneesFinance";
import { type DonneesFinance, FinanceMemoire } from "../../../test/FinanceMemoire";
import { rendreRoute } from "../../../test/rendu";

const TOUT = ["finance.lire", "finance.transferer", "finance.approuver", "finance.parametrer"];
const LOTS_FARINE = [{ lotId: "lot-a", numero: "F-1042", peremption: "2027-01-15", congeleLe: null, quantite: 10 },
  { lotId: "lot-b", numero: null, peremption: null, congeleLe: null, quantite: 3 }];

type Utilisateur = ReturnType<typeof userEvent.setup>;

function donnees(autres: Partial<DonneesFinance> = {}): DonneesFinance {
  return { ...contenuFinance(), lots: { farine: LOTS_FARINE }, ...autres };
}

function rendre(finance: FinanceMemoire, permissions: readonly string[] = TOUT, site = "camp") {
  return rendreRoute(`/site/transferts?site=${site}`, { finance, configuration: permissionsFinance(...permissions) });
}

/** Ouvre « Nouveau transfert » et y ajoute la denrée nommée. */
async function ajouterDenree(utilisateur: Utilisateur, recherche: string, nom: string): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau transfert" }));
  const modale = await screen.findByRole("dialog", { name: "Nouveau transfert" });
  await utilisateur.type(within(modale).getByLabelText("Rechercher une denrée"), recherche);
  await within(modale).findByRole("option", { name: nom });
  await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), nom);
  await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la ligne" }));
  return modale;
}

/** Refus d'envoi porté sur un lot et sur l'ensemble des lots de la première ligne. */
class LotsRefuses extends FinanceMemoire {
  override envoyer(): Promise<never> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [
      { champ: "lignes[0].lots[0].quantite", code: "finance.transfert.lot-insuffisant" },
      { champ: "lignes[0].lots", code: "finance.transfert.lots-excedent" }]));
  }
}

describe("PageTransferts — lots et annulation (VF-58)", () => {
  it("envoie la quantité choisie dans un lot ; les lots laissés vides ne sont pas désignés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(donnees());
    rendre(finance);
    const modale = await ajouterDenree(utilisateur, "far", "Farine tout usage");
    await utilisateur.selectOptions(within(modale).getByLabelText("Site destinataire"), "CAF — Cafétéria");
    await utilisateur.selectOptions(within(modale).getByLabelText("Type de charge interne"), "Transfert de denrées");
    await utilisateur.type(within(modale).getByLabelText("Quantité — Farine tout usage"), "5");
    const lots = within(modale).getByRole("group", { name: "Lots — Farine tout usage" });
    expect(lots).toHaveAccessibleDescription("Sans lot choisi, les lots qui périment le plus tôt sortent en premier.");
    expect(within(lots).getByLabelText("Quantité du lot sans numéro")).toHaveAccessibleDescription("3 disponibles, péremption non précisée");
    await utilisateur.type(within(lots).getByLabelText("Quantité du lot F-1042"), "4");
    await utilisateur.type(within(lots).getByLabelText("Quantité du lot sans numéro"), "1");
    await utilisateur.clear(within(lots).getByLabelText("Quantité du lot sans numéro"));
    expect(within(lots).getByLabelText("Quantité du lot F-1042")).toHaveAccessibleDescription("10 disponibles, péremption 2027-01-15");
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    expect(await screen.findByText("Transfert T-2026-0001 envoyé : il est en transit.")).toBeInTheDocument();
    expect(finance.envois[0]?.lignes).toEqual([{ objetId: "farine", quantite: "5", lots: [{ lotId: "lot-a", quantite: "4" }] }]);
  });

  it("dit qu'une denrée n'a aucun lot et ne propose pas de lots pour un mets", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(donnees()));

    // Act
    const modale = await ajouterDenree(utilisateur, "lai", "Lait 2 %");

    // Assert
    expect(await within(modale).findByText("Aucun lot en stock pour cette denrée.")).toBeInTheDocument();
    await utilisateur.selectOptions(within(modale).getByLabelText("Nature"), "Production centralisée");
    expect(within(modale).queryByRole("group", { name: /^Lots/ })).not.toBeInTheDocument();
  });

  it("relie au lot et à l'ensemble des lots les refus du serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new LotsRefuses(donnees()));
    const modale = await ajouterDenree(utilisateur, "far", "Farine tout usage");
    await utilisateur.type(within(modale).getByLabelText("Quantité — Farine tout usage"), "5");
    await utilisateur.type(await within(modale).findByLabelText("Quantité du lot F-1042"), "12");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    const lot = within(modale).getByLabelText("Quantité du lot F-1042");
    expect(await within(modale).findByText("Le lot n’a plus assez de quantité disponible.")).toBeInTheDocument();
    expect(lot).toHaveAttribute("aria-invalid", "true");
    expect(lot).toHaveAccessibleDescription("Le lot n’a plus assez de quantité disponible.");
    expect(within(modale).getByText("Les quantités des lots dépassent la quantité de la ligne.")).toBeInTheDocument();
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);
  });

  it("annonce une lecture des lots en panne sans bloquer la saisie de la ligne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(donnees({ panneLots: new ErreurApi(404, "finance.site.introuvable") })));

    // Act
    const modale = await ajouterDenree(utilisateur, "far", "Farine tout usage");

    // Assert
    const lots = within(modale).getByRole("group", { name: "Lots — Farine tout usage" });
    expect(await within(lots).findByRole("alert")).toHaveTextContent("Site introuvable ou hors de votre portée");
    expect(within(modale).getByLabelText("Quantité — Farine tout usage")).toBeEnabled();
  });

  it("dit qu'un transfert à annuler a disparu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(donnees({ details: [] })));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler T-2026-0001" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toHaveTextContent("Transfert introuvable");
  });

  it("annule un transfert en transit depuis le site émetteur, motif exigé, et annonce le retour des quantités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(donnees());
    const { container } = rendre(finance);
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler T-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Annuler le transfert T-2026-0001" });
    expect(await within(modale).findByText(/aucune charge interne n'est passée/)).toBeInTheDocument();
    expect(within(modale).getByRole("list", { name: "Lots" })).toHaveTextContent("Lot F-1042 : 5 kg, péremption 2027-01-15");
    expect(await violations(modale)).toEqual([]);
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler le transfert" }));
    expect(await within(modale).findByLabelText("Motif de l'annulation")).toHaveAccessibleDescription(
      "Saisissez un motif de 1 à 500 caractères");
    expect(await violations(modale)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Camion en panne");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler le transfert" }));

    // Assert
    expect(await screen.findByText("Le transfert T-2026-0001 est annulé ; les quantités sont revenues au site émetteur.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(finance.annulations).toEqual([{ id: "t1", motif: "Camion en panne", version: 0 }]);
    expect(await screen.findByRole("table")).toHaveTextContent("Annulé");
    expect(await violations(container)).toEqual([]);
  });

  it("offre au site bénéficiaire de recevoir ou de refuser à l'arrivée, et annonce un refus devenu concurrent", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(donnees({ refusAnnulation: new ErreurApi(409, "finance.transfert.transition-invalide") })), TOUT, "caf");
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));
    expect(await screen.findByRole("button", { name: "Recevoir T-2026-0001" })).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Annuler T-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Annuler le transfert T-2026-0001" });
    await utilisateur.type(await within(modale).findByLabelText("Motif de l'annulation"), "Mauvais site");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler le transfert" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Ce transfert n'est plus dans un état qui permet cette action");
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer sans annuler" }));
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("n'offre l'annulation que sur un transfert en transit", async () => {
    // Arrange
    rendre(new FinanceMemoire(donnees()));

    // Act
    const tableau = await screen.findByRole("table");

    // Assert
    expect(within(tableau).getByRole("button", { name: "Annuler T-2026-0001" })).toBeInTheDocument();
    expect(within(tableau).queryByRole("button", { name: "Annuler T-2026-0002" })).not.toBeInTheDocument();
  });

  it("n'offre pas l'annulation sans la permission d'envoyer", async () => {
    // Arrange
    rendre(new FinanceMemoire(donnees()), ["finance.lire", "finance.approuver"]);

    // Act
    const tableau = await screen.findByRole("table");

    // Assert
    expect(within(tableau).queryByRole("button", { name: /^Annuler/ })).not.toBeInTheDocument();
  });
});
