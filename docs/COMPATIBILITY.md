# Compatibility

All integrations are optional. Target: NeoForge 26.3.

| Mod | What Arc Farming adds |
|---|---|
| Barely Enough Items | Bio-Reactor process category, one info page per item |
| JEI | Bio-Reactor process category with the reactor as crafting station, item info |
| REI | Bio-Reactor process category with the reactor as workstation, item info |
| Show Me What This Is | FE, tank, field size and running state on machines; FE, spans and running state on fence posts |
| Jade | The same lines as Show Me What This Is |
| ModJS | The `ArcFarming` global in startup and server scripts |
| KubeJS | `global.ArcFarming`, through a startup script written when KubeJS is present |

Recipes and block drops are datapack JSON, so datapacks and scripts can add, change and remove them.

## Not available on 26.3

- EMI has no NeoForge 26.3 file on CurseForge (checked 2026-12-16), so there is no EMI plugin.
- KubeJS has no NeoForge 26.3 file on CurseForge (checked 2026-12-16), so the bridge has not run against it.

## Scripting

```js
ArcFarming.on('harvested', e => console.log(e.subject() + ' x' + e.count()))
ArcFarming.machineAt('minecraft:overworld', 0, 64, 0)
```

Events: `planted`, `harvested`, `ranched`, `bred`, `separated`. Each has `dimension()`, `x()`, `y()`, `z()`, `subject()`, `count()`.

Reads: `machines()`, `fieldSize(machine, rangeTier)`, `machineAt(dimension, x, y, z)`, `fenceAt(dimension, x, y, z)`.
