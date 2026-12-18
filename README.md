# KwekCoinflip

Themed coinflip betting for **KwekNation** (`play.kweknation.xyz`) - orange/gold/green, small caps, ₱ money.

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

## Put it on GitHub and get the .jar (no coding tools needed)
1. Create a free account at https://github.com and click **New repository** (name it `KwekCoinflip`, Public or Private).
2. On the new repo page click **uploading an existing file**, drag in **everything inside** the `KwekCoinflip` folder
   (`pom.xml`, `README.md`, `.gitignore`, the `src` folder and the `.github` folder), then **Commit changes**.
   Tip: if the hidden `.github` folder won't drag in, use **Add file → Create new file**, type
   `.github/workflows/build.yml` as the name and paste the contents of that file.
3. Open the **Actions** tab. The *Build KwekCoinflip* workflow starts automatically (1-2 minutes). Wait for the green check.
4. Click the finished run → scroll to **Artifacts** → download **KwekCoinflip** → unzip → you get `KwekCoinflip-1.0.0.jar`.
5. Drop the jar in your server's `plugins/` folder (needs **Vault** + your economy plugin), restart, edit `plugins/KwekCoinflip/config.yml`.

Optional release: on GitHub go to **Releases → Draft a new release**, create tag `v1.0.0` and publish - the jar gets attached automatically.

Using git instead: `git init && git add . && git commit -m "KwekCoinflip" && git branch -M main && git remote add origin <your repo url> && git push -u origin main`

If the Actions build shows a red X, open the failed step, copy the error text and send it over - it's a quick fix.

## Customising
Everything (colours, messages, tax, limits, coin items, animation speed) is in `config.yml`; messages use MiniMessage.
