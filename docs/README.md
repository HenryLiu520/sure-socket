# Documentation

English · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md)

Everything written about this build lives in this folder. The repository README sells the idea;
these pages are the how and the why.

## Documents

| Document | Other languages | What it covers |
|---|---|---|
| [highlights.md](highlights.md) | [简体](highlights.zh-CN.md) · [繁體](highlights.zh-TW.md) | The ninety-second tour: the problem, the unit, and the three moments the product is built around |
| [loop.md](loop.md) | [简体](loop.zh-CN.md) · [繁體](loop.zh-TW.md) | The loop step by step, the five states and what moves a socket between them, and the three ways it breaks |
| [trust.md](trust.md) | [简体](trust.zh-CN.md) · [繁體](trust.zh-TW.md) | The evidence rule in numbers, the two rate limits, how a score moves, and the known limits |
| [features.md](features.md) | [简体](features.zh-CN.md) · [繁體](features.zh-TW.md) | Every capability, one row each: what it does, which role, where to see it |
| [architecture.md](architecture.md) | [简体](architecture.zh-CN.md) · [繁體](architecture.zh-TW.md) | Three processes, the eight tables, the path a report takes, and what campus scale would require |
| [technical.md](technical.md) | [简体](technical.zh-CN.md) · [繁體](technical.zh-TW.md) | How the build is put together: layers, data model, the four rules, endpoints, and what this iteration deliberately leaves out |
| [deployment.md](deployment.md) | [简体](deployment.zh-CN.md) · [繁體](deployment.zh-TW.md) | Running it somewhere other than the machine it was written on: services, ports, environment variables, and the checks that prove it came up |
| [screens.md](screens.md) | [简体](screens.zh-CN.md) · [繁體](screens.zh-TW.md) | A gallery of every screen, desktop and phone, with one sentence on what you are looking at and how to restore the data behind it |
| [diagrams/](diagrams/) | — | Rendered diagrams: `loop-en.png`, `loop-zh-CN.png`, `loop-zh-TW.png` for the three languages, and the `loop-demo-*.png` frames used in the pitch video |

## Keeping the translations in step

Each document exists three times, once per language, and the three versions of a page carry the
same headings in the same order so a reader can switch language without losing their place. When a
page changes, change all three in the same commit; `scripts/check-readmes.sh` is what notices when
that has not happened.

The root [README](../README.md) is the front door and is not part of this index.
