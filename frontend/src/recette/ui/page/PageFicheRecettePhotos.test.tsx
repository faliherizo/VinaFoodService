import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { RecetteMemoire } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Photo } from "../../domaine/modele/Photo";

const POULET = "/planification/recettes/r-poulet";

function photo(rang: number, texte: string): Photo {
  return { id: `p${String(rang)}`, rang, texteRemplacement: texte, typeMedia: "image/jpeg", largeur: 800, hauteur: 600, octets: 1000,
    version: 0 };
}

const ALBUM = [photo(1, "Assiette dressée, vue de dessus"), photo(2, "Portion servie à la louche")];

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

function conseiller(): ConfigurationMemoire {
  return permissions("recette.ecrire");
}

function carte(): HTMLElement {
  return screen.getByRole("region", { name: "Photos" });
}

function image(octets: number, type: string): File {
  return new File([new Uint8Array(octets)], "assiette.jpg", { type });
}

async function ouvrirAjout(utilisateur: ReturnType<typeof userEvent.setup>): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une photo" }));
  return screen.getByRole("dialog");
}

afterEach(() => {
  vi.restoreAllMocks();
});

describe("PageFicheRecette — photos (EF-07)", () => {
  it("présente la première photo avec son texte de remplacement et navigue par boutons", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(POULET, { configuration: permissions(), recette: new RecetteMemoire({ photos: { "r-poulet": ALBUM } }) });
    expect(await screen.findByRole("img", { name: "Assiette dressée, vue de dessus" })).toHaveAttribute("src", "blob:fichier-exporte");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Photo suivante" }));

    // Assert
    expect(await screen.findByRole("img", { name: "Portion servie à la louche" })).toBeInTheDocument();
    expect(within(carte()).getByText("Photo 2 sur 2")).toBeInTheDocument();
    expect(within(carte()).getByRole("button", { name: "Photo suivante" })).toHaveAttribute("aria-disabled", "true");
    expect(within(carte()).getByRole("button", { name: "Photo suivante" })).toHaveFocus();
    expect(within(carte()).getByRole("button", { name: "Photo précédente" })).toHaveAttribute("aria-disabled", "false");
    expect(within(carte()).queryByRole("button", { name: "Ajouter une photo" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("garde la dernière photo quand on active « Photo suivante » inactif, sans perdre le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POULET, { configuration: permissions(), recette: new RecetteMemoire({ photos: { "r-poulet": ALBUM } }) });
    const suivante = await within(await screen.findByRole("region", { name: "Photos" })).findByRole("button", { name: "Photo suivante" });
    await utilisateur.click(suivante);

    // Act
    await utilisateur.keyboard("{Enter}");

    // Assert
    expect(within(carte()).getByText("Photo 2 sur 2")).toBeInTheDocument();
    expect(suivante).toHaveFocus();
  });

  it("revient à la photo précédente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POULET, { configuration: permissions(), recette: new RecetteMemoire({ photos: { "r-poulet": ALBUM } }) });
    await utilisateur.click(await within(await screen.findByRole("region", { name: "Photos" })).findByRole("button", { name: "Photo suivante" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Photo précédente" }));

    // Assert
    expect(within(carte()).getByText("Photo 1 sur 2")).toBeInTheDocument();
  });

  it("annonce l'absence de photo et propose d'en ajouter une au conseiller", async () => {
    // Act
    const { container } = rendreRoute(POULET, { configuration: conseiller() });

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Photos" })).findByText("Aucune photo")).toBeInTheDocument();
    expect(within(carte()).getAllByRole("button").map((bouton) => bouton.textContent)).toEqual(["Ajouter une photo"]);
    expect(await violations(container)).toEqual([]);
  });

  it("ajoute une photo avec son texte de remplacement et l'affiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ photos: { "r-poulet": ALBUM } });
    rendreRoute(POULET, { configuration: conseiller(), recette: memoire });
    const modale = await ouvrirAjout(utilisateur);
    expect(await violations(modale)).toEqual([]);
    await utilisateur.upload(within(modale).getByLabelText("Photo (JPEG ou PNG)"), image(2048, "image/png"));
    await utilisateur.type(within(modale).getByLabelText("Texte de remplacement"), "  Pâté chinois en portion  ");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la photo" }));

    // Assert
    expect(await screen.findByRole("img", { name: "Pâté chinois en portion" })).toBeInTheDocument();
    expect(within(carte()).getByText("Photo 3 sur 3")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(memoire.depots).toEqual([{ typeMedia: "image/png", texteRemplacement: "Pâté chinois en portion" }]);
  });

  it("refuse sans l'envoyer un dépôt sans fichier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(POULET, { configuration: conseiller(), recette: memoire });
    const modale = await ouvrirAjout(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la photo" }));

    // Assert
    expect(within(modale).getByLabelText("Photo (JPEG ou PNG)")).toHaveAccessibleDescription(/Choisissez une photo JPEG ou PNG\./);
    expect(memoire.depots).toEqual([]);
    expect(await violations(modale)).toEqual([]);
  });

  it("refuse sans l'envoyer une photo de plus de 5 Mo", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(POULET, { configuration: conseiller(), recette: memoire });
    const modale = await ouvrirAjout(utilisateur);
    await utilisateur.upload(within(modale).getByLabelText("Photo (JPEG ou PNG)"), image(5 * 1024 * 1024 + 1, "image/jpeg"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la photo" }));

    // Assert
    expect(within(modale).getByLabelText("Photo (JPEG ou PNG)")).toHaveAccessibleDescription(/dépasse 5 Mo/);
    expect(memoire.depots).toEqual([]);
  });

  it("nomme sous chaque champ les refus du serveur : texte absent et format", async () => {
    // Arrange
    const utilisateur = userEvent.setup({ applyAccept: false });
    rendreRoute(POULET, { configuration: conseiller() });
    const modale = await ouvrirAjout(utilisateur);
    await utilisateur.upload(within(modale).getByLabelText("Photo (JPEG ou PNG)"), image(10, "image/gif"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la photo" }));

    // Assert
    expect(await within(modale).findByText(/Ce fichier n'est ni un JPEG ni un PNG/)).toBeInTheDocument();
    expect(within(modale).getByLabelText("Texte de remplacement")).toHaveAccessibleDescription(/de 1 à 250 caractères/);
    expect(within(modale).getByLabelText("Photo (JPEG ou PNG)")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(modale)).toEqual([]);
  });

  it("retire la commande d'ajout au plafond de 10 photos et dit pourquoi", async () => {
    // Act
    rendreRoute(POULET, { configuration: conseiller(), recette: new RecetteMemoire({ photos: { "r-poulet":
      Array.from({ length: 10 }, (_, rang) => photo(rang + 1, `Photo ${String(rang + 1)}`)) } }) });

    // Assert
    expect(await screen.findByText(/compte 10 photos, le maximum/)).toBeInTheDocument();
    expect(within(carte()).queryByRole("button", { name: "Ajouter une photo" })).not.toBeInTheDocument();
  });

  it("modifie le texte de remplacement sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POULET, { configuration: conseiller(), recette: new RecetteMemoire({ photos: { "r-poulet": ALBUM } }) });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le texte de remplacement" }));
    const modale = screen.getByRole("dialog", { name: "Texte de remplacement de la photo 1" });
    const champ = within(modale).getByLabelText("Texte de remplacement");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "Assiette creuse, persil haché");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le texte" }));

    // Assert
    expect(await screen.findByRole("img", { name: "Assiette creuse, persil haché" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce une modification concurrente du texte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ photos: { "r-poulet": ALBUM } });
    memoire.conflit = true;
    rendreRoute(POULET, { configuration: conseiller(), recette: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le texte de remplacement" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le texte" }));

    // Assert
    expect(await within(modale).findByText(/Julie Gagnon/)).toBeInTheDocument();
  });

  it("retire la photo après confirmation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POULET, { configuration: conseiller(), recette: new RecetteMemoire({ photos: { "r-poulet": ALBUM.slice(0, 1) } }) });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer la photo" }));
    const modale = screen.getByRole("dialog", { name: "Retirer la photo" });
    expect(within(modale).getByText(/« Assiette dressée, vue de dessus » sera retirée définitivement/)).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Retirer définitivement" }));

    // Assert
    expect(await within(carte()).findByText("Aucune photo")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(within(carte()).getByRole("heading", { name: "Photos" })).toHaveFocus();
  });

  it("annonce le refus d'un retrait, et se ferme sans retirer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ photos: { "r-poulet": ALBUM } });
    vi.spyOn(memoire, "retirerPhoto").mockRejectedValue(new ErreurApi(404, "recette.photo.introuvable"));
    rendreRoute(POULET, { configuration: conseiller(), recette: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer la photo" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Retirer définitivement" }));
    expect(await within(modale).findByText(/Cette photo n'existe plus/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(within(carte()).getByText("Photo 1 sur 2")).toBeInTheDocument();
  });

  it("annonce un album ou une image illisibles", async () => {
    // Arrange
    const memoire = new RecetteMemoire({ photos: { "r-poulet": ALBUM } });
    vi.spyOn(memoire, "lirePhoto").mockRejectedValue(new ErreurApi(404, "recette.photo.introuvable"));

    // Act
    rendreRoute(POULET, { configuration: permissions(), recette: memoire });

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Photos" })).findByText(/Cette photo n'existe plus/))
      .toBeInTheDocument();
  });

  it("annonce un album illisible", async () => {
    // Arrange
    const memoire = new RecetteMemoire();
    vi.spyOn(memoire, "listerPhotos").mockRejectedValue(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    rendreRoute(POULET, { configuration: permissions(), recette: memoire });

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Photos" })).findByText(/erreur inattendue/)).toBeInTheDocument();
  });

  it("imprime la fiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const impression = vi.spyOn(window, "print").mockImplementation(() => undefined);
    rendreRoute(POULET, { configuration: permissions() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Imprimer" }));

    // Assert
    await waitFor(() => { expect(impression).toHaveBeenCalledOnce(); });
  });
});
