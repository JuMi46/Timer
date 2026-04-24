# Intent Automation Setup

Use this when another app/automation tool on the same phone forwards webhook payloads to this app via Intent.

Payload keys are the same as documented in `INTENT_WEBHOOK_MAPPING.md`.

## Prerequisites

- App installed and opened at least once
- In app settings, enable **Allow Intent communication**
- If signature verification is enabled, your sender must include valid `signature`, `timestamp`, `nonce`

## Automation flow

### 1) Trigger

Choose your trigger in your automation tool:
- HTTP webhook trigger
- Scheduled trigger
- Any custom trigger

### 2) Action

Add an action that sends a **Broadcast Intent**.

Set:
- **Action**: `com.jumi46.timer.ACTION_WEBHOOK`
- **Package**: `com.jumi46.timer`
- **Class** (optional but recommended): `com.jumi46.timer.webhook.IntentReceiver`
- **Broadcast**: Yes

### 3) Extras mapping

Map incoming values into Intent extras:

| Extra key | Value source |
|---|---|
| `action` | webhook field `action` |
| `timerId` | webhook field `timerId` |
| `length` | webhook field `length` |
| `completeTime` | webhook field `completeTime` |
| `completeTimeInMs` | webhook field `completeTimeInMs` |
| `message` | webhook field `message` |
| `link` | webhook field `link` |
| `linkText` | webhook field `linkText` |
| `signature` | webhook field `signature` |
| `timestamp` | webhook field `timestamp` |
| `nonce` | webhook field `nonce` |

Tip: string extras are fine; the app parses numeric fields from string too.

## Example payloads

### Create

```json
{
  "action": "create",
  "timerId": "stew-001",
  "completeTimeInMs": 1893456000000,
  "message": "Stew",
  "link": "https://example.com/stew",
  "linkText": "Open recipe",
  "timestamp": 1893455700000,
  "nonce": "f9d6e87f-13d0-4f7b-bd8f-3e36f4c8f8c1",
  "signature": "<hmac-hex>"
}
```

### Delete

```json
{
  "action": "delete",
  "timerId": "stew-001",
  "timestamp": 1893455700000,
  "nonce": "cdf5c18c-63eb-438a-bbbf-27f8e30f113f",
  "signature": "<hmac-hex>"
}
```

## Common issues

- **Nothing happens**: Intent channel toggle is off in app settings.
- **Ignored payloads**: signature verification is on but missing/invalid `signature`, `timestamp`, or `nonce`.
- **Delete not working**: `timerId` missing (delete without `timerId` is intentionally ignored).


