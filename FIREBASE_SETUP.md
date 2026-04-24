# Webhook Setup

The app supports two webhook channels:
- **FCM** (remote push)
- **Intent** (local app-to-app on the same phone)

Enable/disable each channel in **Settings → Webhook Channels**.

## Firebase setup (for FCM channel)

## Steps

1. Go to [Firebase Console](https://console.firebase.google.com) and create a project.
2. In your Firebase project, click **Add app → Android**.
3. Enter the package name: `com.jumi46.timer`
4. Download the generated `google-services.json`.
5. Replace `app/google-services.json` in this repository with the downloaded file.
6. Rebuild the app.

## Sending a webhook payload

Open the app's **Settings** screen to find:
- **FCM Device Token** and **FCM Send URL** (for FCM channel)
- **Intent Action** (`com.jumi46.timer.ACTION_WEBHOOK`) for local Intent channel

For local automation details, see `INTENT_AUTOMATION_SETUP.md`.

### Required payload fields

Use the same fields for either channel:
- FCM: send as data message fields
- Intent: send as Intent extras under action `com.jumi46.timer.ACTION_WEBHOOK`

| Field             | Type     | Description                                          |
|-------------------|----------|------------------------------------------------------|
| `action`          | string   | `"create"`, `"update"`, or `"delete"`                |
| `timerId`         | string   | Unique ID; used to update/delete a specific timer    |
| `length`          | number   | Duration in seconds (fallback if no completeTime)    |
| `completeTime`    | string   | ISO-8601 datetime when timer should ring             |
| `completeTimeInMs`| number   | Epoch ms when timer should ring (highest priority)   |
| `message`         | string   | Timer label                                          |
| `link`            | string   | URL to open when the timer rings                     |
| `linkText`        | string   | Text of the link button in the notification          |
| `signature`       | string   | HMAC-SHA256 hex of canonical payload + secret        |
| `timestamp`       | number   | Epoch ms when the request was created (replay guard) |
| `nonce`           | string   | UUID unique per request (replay guard)               |

### Completion time priority

`completeTimeInMs` → `completeTime` → `now + length * 1000`

### Delete behaviour

- `timerId` present → delete that timer
- `timerId` missing → ignored silently

### Signature

Compute as:
```
HMAC-SHA256(
  secret,
  "{timestamp}.{nonce}.{action}.{timerId}.{completeTimeInMs}.{length}.{message}.{link}"
)
```

Toggle signature verification off in Settings during initial setup.

