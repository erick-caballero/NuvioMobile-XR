# Bring your Nuvio account to Nuvio XR

Nuvio doesn't let forks use its servers, so this app can't sign in to your Nuvio account. Your account
can still move over as a file: this tool saves it, and the app imports it. The app itself never contacts
Nuvio's servers.

## Export

**In a browser** (any computer, or Chrome on the headset): download [`index.html`](index.html), open it,
sign in and save the file.

**Without a browser**, or if the page says it can't reach the server:

```sh
python3 nuvio_export.py          # add --keys to include your debrid and TMDB keys
```

Both sign in with the email and password of your Nuvio account.

## Import

1. Get the file onto the headset, for example through Google Drive.
2. In the app, choose **Import a Nuvio backup** on the sign-in screen. If you already use the app without
   an account, it is under **Settings → Account**.
3. Check what was found and choose **Import**.
4. Delete the file. Add-on addresses often contain your debrid key.

## What comes over

| | From this tool | From [Nuvio Account Manager](https://github.com/techuhak/Nuvio-Account-Manager) |
| --- | --- | --- |
| Profiles | All, with names and avatars | One per file |
| Add-ons, plugins, collections | Yes | Yes |
| Library, continue watching, watched | Yes, with their dates | Yes (library: the first 500) |
| Home layout | Yes | No |
| Settings of the phone app | Yes | No |
| Settings of the web and TV apps | The ones this app also has | No |
| Debrid, TMDB, MDBList, IntroDB, AnimeSkip keys | If you tick the box | No |
| Profile PINs; Trakt, Simkl and MDBList sign-ins | No. Set them up again | No |

If a profile has settings from both the phone app and the web app, those of the phone app are used.

It is a copy, not a sync: what you watch here doesn't show up in your Nuvio account. Import again to catch
up. Titles you already have are kept, and whatever was watched last wins.

## If you want sync between devices

Run [Nuvio's own server](https://github.com/NuvioMedia/self-host) at home. It is made for personal use, and
`./nuvio import-account` copies your account to it. Follow its guide for HTTPS with a domain, because its
local mode can't be reached from a headset. In a full build of this app, open the menu in the corner of the
sign-in screen and choose **Connect to custom server**. Your other devices have to use that server as well.

## Privacy

- Your password goes to `api.nuvio.tv` over HTTPS and nowhere else. It isn't stored.
- The tool signs in, reads your account and signs out again. It changes nothing.
- The server address, its public key and the export call are the ones
  [Nuvio's self-host importer](https://github.com/NuvioMedia/self-host/blob/main/scripts/import-account.sh) uses.

## Test

`node nuvio-export/test.mjs` runs the page and the script against a stand-in server. It needs Playwright.
The app's importer is tested with the same account in `NuvioBackupImportTest`.
