# Arc Farming listing kit: CurseForge

| Field | CurseForge |
|---|---|
| Project ID | set when the project is created |
| Name | Arc Farming |
| Slug / URL | `arc-farming` |
| Mod id | `arcfarming` |
| Icon / logo | `icon/icon_512.png` |
| Class | Mods |
| Main category | Technology (also: Farming) |
| Environment | Client and Server |
| Required dependencies | Barely Core (`barely-core`), Arc Driller (`arc-driller`), Arc Effects (`arc-effects`) |
| License | MIT |
| Source / Issues | https://github.com/ItMeCasey/ArcFarming and `/issues` |
| Wiki | https://itmecasey.com/wiki/arcfarming/ |

### One-line description

> Automated farming and ranching machines for the Arc Series: till, plant, harvest, breed and turn the produce into power.

### Gallery

| File | Use |
|---|---|
| `gallery/*.png` | Gallery pictures from Diorama, with titles and descriptions in `gallery/gallery.json` |
| `branding/banners/features.png` | Gallery overview |
| `branding/banners/social.png` | GitHub social preview |
| `branding/banners/banner.png` | Top of the description |
| `branding/banners/h_*.png` | Section headers |

Rebuild: `python branding/source/make_icon.py`, then `python branding/source/render_banners.py`. Gallery: in `Diorama`,
`node render.mjs ArcFarming --gallery`.

The description is in [`curseforge/DESCRIPTION.md`](../curseforge/DESCRIPTION.md); paste it with the type set to **Markdown**.
Its images load from GitHub, so `branding/` has to be pushed first.
