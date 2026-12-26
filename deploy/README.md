# The online demo

| Part | Address | On the server |
|---|---|---|
| Frontend | https://deskpilot.riskhan.me | files in `/var/www/deskpilot`, served by Nginx |
| Backend | https://deskpilotbk.riskhan.me | `/opt/deskpilot/deskpilot.war`, service `deskpilot` on port 8084, behind Nginx |

## Updating

Push to `development`. `.github/workflows/deploy.yml` in each repo then tests, builds and deploys it.

- **Backend:** the server keeps the old WAR as `deskpilot.war.old`, restarts only `deskpilot` and checks that it answers. If it doesn't, the old WAR comes back and the run on GitHub fails. Database migrations are not undone.
- **Frontend:** the new files are copied over the old ones.

Both repos need the secrets `EC2_HOST`, `EC2_SSH_KEY` and `EC2_KNOWN_HOSTS`. The key belongs to the user `deskpilotdeploy` and can only run `deskpilot-deploy`: it can't open a terminal or change other apps.

## Two settings connect the parts

- `VITE_API_BASE_URL` is built into the frontend. It is set in its `deploy.yml`, and in `.env.production` for builds on your own computer.
- `APP_CORS_ALLOWED_ORIGIN` in `/etc/deskpilot.env`. If it is wrong, browsers can't log in.

## Files in this folder

GitHub does not update these on the server. After changing one, copy it there by hand and keep the owner `root`.

| File | On the server |
|---|---|
| `deskpilot.service` | `/etc/systemd/system/deskpilot.service` |
| `deskpilot.env.example` | `/etc/deskpilot.env`, filled in, mode 600 |
| `deskpilot-deploy` | `/usr/local/sbin/deskpilot-deploy`, mode 755 |
| `nginx.conf` | `/etc/nginx/sites-available/deskpilot` and `deskpilotbk` |

PostgreSQL 16 on the server is used only by DeskPilot (database `desk_pilot`).

## If something is wrong

```bash
systemctl status deskpilot --no-pager
sudo journalctl -u deskpilot -n 80 --no-pager
```

## Public demo

The demo password is public, so every visitor can change everything in the demo company. Store only sample data there. With `CLAUDE_API_KEY` set, visitors also use your Claude credit.
