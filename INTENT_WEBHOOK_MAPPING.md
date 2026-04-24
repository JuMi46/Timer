# Intent Webhook Mapping

This document describes how to send webhook payloads to the app via Android Intent.

## Receiver endpoint

- **Action**: `com.jumi46.timer.ACTION_WEBHOOK`
- **Receiver class**: `com.jumi46.timer.webhook.IntentReceiver`
- **Package**: `com.jumi46.timer`
- **Method**: Broadcast Intent with extras

## Channel toggle requirement

In app settings:
- Enable **Allow Intent communication**

If disabled, payloads sent to this receiver are ignored.

## Extra key mapping

Use these extras (same names as FCM data payloads):

| Extra key | Type | Required | Notes |
|---|---|---:|---|
| `action` | string | yes | `create`, `update`, `delete` |
| `timerId` | string | no | Used for update/delete targeting |
| `length` | number/string | no | Seconds; fallback time source |
| `completeTime` | string | no | ISO-8601 datetime |
| `completeTimeInMs` | number/string | no | Epoch ms; highest priority |
| `message` | string | no | Timer label |
| `link` | string | no | URL opened from ringing notification |
| `linkText` | string | no | Link action text; default `link` |
| `signature` | string | depends | Required only when signature verification is enabled |
| `timestamp` | number/string | depends | Required when signature verification is enabled |
| `nonce` | string | depends | Required when signature verification is enabled |

## Time resolution priority

The app resolves completion time in this order:

1. `completeTimeInMs`
2. `completeTime`
3. `now + length * 1000`

## CRUD behavior

- `create` / `update`
  - `timerId` present -> upsert by `timerId`
  - `timerId` missing -> create new timer
- `delete`
  - `timerId` present -> delete matching timer
  - `timerId` missing -> ignored silently

## Signature and replay behavior

When **Verify webhook signature** is enabled in app settings:

- Signature must match HMAC-SHA256 over:
  - `"{timestamp}.{nonce}.{action}.{timerId}.{completeTimeInMs}.{length}.{message}.{link}"`
- `timestamp` must be within replay window
- `nonce` must be unique within replay window

## ADB test example

```bash
adb shell am broadcast \
  -a com.jumi46.timer.ACTION_WEBHOOK \
  -n com.jumi46.timer/.webhook.IntentReceiver \
  --es action create \
  --es timerId demo-1 \
  --el completeTimeInMs 1893456000000 \
  --es message "Stew" \
  --es link "https://example.com/recipe" \
  --es linkText "Recipe"
```

## Troubleshooting

- Verify settings toggle: **Allow Intent communication** is ON.
- If signature verification is ON, ensure `signature`, `timestamp`, and `nonce` are sent.
- Prefer explicit package/class targeting to avoid delivery ambiguity.

