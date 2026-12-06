const KEY_PREFIX = 'idem:'

/** Generate a fresh UUID (crypto.randomUUID, fallback for old browsers). */
export function newKey(): string {
  if (crypto.randomUUID) return crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

/** Get the key for a form (creates one if none exists). Persisted per-tab. */
export function getOrCreateKey(formId: string): string {
  const storageKey = KEY_PREFIX + formId
  let key = sessionStorage.getItem(storageKey)
  if (!key) {
    key = newKey()
    sessionStorage.setItem(storageKey, key)
  }
  return key
}

/** Clear the key (call after a successful submit so the next transfer gets a new key). */
export function clearKey(formId: string) {
  sessionStorage.removeItem(KEY_PREFIX + formId)
}