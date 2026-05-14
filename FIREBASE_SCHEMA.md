# Firebase Realtime Database Schema

```json
users: {
  "{uid}": {
    "profile": {
      "name": "Sohan",
      "languageTag": "kn",
      "primaryCrop": "paddy",
      "updatedAt": "ServerValue.TIMESTAMP"
    },
    "field_data": {
      "moisture": 27.0,
      "sowingIndex": 90,
      "nitrogen": 55,
      "phosphorus": 42,
      "potassium": 61,
      "weatherSignal": "Rain",
      "updatedAt": "ServerValue.TIMESTAMP"
    },
    "chats": {
      "{messageKey}": {
        "text": "Can I sow today?",
        "sender": "farmer",
        "senderId": "local-farmer",
        "timestamp": "ServerValue.TIMESTAMP",
        "alertTitle": "Low Phosphorus Alert",
        "alertSummary": "Place a root-zone dose before the next irrigation."
      }
    },
    "history": {
      "{historyKey}": {
        "seasonLabel": "Kharif 2026",
        "cropKey": "paddy",
        "yieldSummary": "22 bags",
        "notes": "Better germination after delayed sowing",
        "timestamp": "ServerValue.TIMESTAMP"
      }
    }
  }
}
```

Notes:

- `users/{uid}/profile` stores the farmer profile.
- `users/{uid}/field_data` stores the latest moisture, N-P-K, and sowing index snapshot.
- `users/{uid}/chats` stores farmer and bot messages with server timestamps.
- `users/{uid}/history` stores seasonal crop history for later yield comparison.
- The sync repository uses `keepSynced(true)` on `profile`, `field_data`, `chats`, and `history` for offline field usage.
