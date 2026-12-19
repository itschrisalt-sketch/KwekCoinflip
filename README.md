# KwekCoinflip

* Paper **1.21.x → 26.x** (compiled against 1.21.11 API, Java 21)
* Economy through **Vault** → works with **CMI**, **EssentialsX** or any Vault economy
* Money is escrowed on create, result is paid the instant someone joins (crash/disconnect safe)
* Open games are saved to `games.yml` and refunded automatically after a crash/restart

## Commands
| Command | What it does |
|---|---|
| `/cf` | Open the coinflip browser |
| `/cf create <amount> [heads\|tails]` | Start a coinflip (`5k`, `2.5m`, `1b` work; side random if omitted) |
| `/cf 5k heads` | Shortcut for create |
| `/cf cancel` | Cancel your games and get refunded |
| `/cf stats [player]` / `/cf top` | Stats and profit leaderboard |
| `/cf toggle` | Mute/unmute coinflip broadcasts |
| `/cf reload` | Reload config (`kwekcf.admin`) |

Permissions: `kwekcf.use` (default true), `kwekcf.admin` (op), `kwekcf.bypass.limit` (op).

Optional release: on GitHub go to **Releases → Draft a new release**, create tag `v1.0.0` and publish - the jar gets attached automatically.

Using git instead: `git init && git add . && git commit -m "KwekCoinflip" && git branch -M main && git remote add origin <your repo url> && git push -u origin main`

If the Actions build shows a red X, open the failed step, copy the error text and send it over - it's a quick fix.

## Customising
Everything (colours, messages, tax, limits, coin items, animation speed) is in `config.yml`; messages use MiniMessage.
