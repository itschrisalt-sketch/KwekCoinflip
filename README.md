# KwekBounty

Player bounties with a themed GUI board for **Paper 1.21.11+ / 26.x** (KwekNation pink & gold style).

## Commands
| Command | Description | Permission |
|---|---|---|
| `/bounty <player> <amount> [anon]` | Put money on a head (`5000`, `250k`, `1.5m`). `anon` hides your name (fee in config) | `kwekbounty.use` / `kwekbounty.anonymous` |
| `/bounty list` (or `/bounties`) | Open the bounty board GUI | `kwekbounty.use` |
| `/bounty check <player>` | See a player's bounty | `kwekbounty.use` |
| `/bounty top` | Best bounty hunters | `kwekbounty.use` |
| `/bounty stats [player]` | Claims, earnings and more | `kwekbounty.use` |
| `/bounty server <player> <amount>` | Free server bounty (great for events) | `kwekbounty.admin` |
| `/bounty remove <player>` | Remove a bounty and refund everyone | `kwekbounty.admin` |
| `/bounty reload` | Reload config.yml | `kwekbounty.admin` |

Extra permissions: `kwekbounty.bypass` (skip cooldown), `kwekbounty.immune` (cannot be targeted).

## Board GUI
- Left-click a head: add to that bounty. Right/shift-click: see who contributed.
- Sort button: highest / newest / online first. Your stats, bounty pool and top hunters in the bottom bar.

## Theme
Every colour lives in `theme:` in `config.yml` (`primary`, `secondary`, `cmd`, `text`, `muted`, `money`, `success`, `error`).
Use `<primary>`, `<cmd>` ... and `<sc:"small caps text">` in any message.

## Upgrading
An old config.yml is backed up as `config-old-v1.yml` and replaced by the new themed one (your amounts/limits are copied over).
`bounties.yml` is fully compatible.

## Requirements
- Paper 1.21.11+ (works on 26.x), Java 21+
- [Vault](https://www.spigotmc.org/resources/vault.34315/) + any economy plugin (EssentialsX, CMI, ...)

## Building
`mvn package` -> `target/KwekBounty.jar` (GitHub Actions does this automatically).
