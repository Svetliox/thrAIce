/**
 * Minimal, dependency-free JWT decoder for the read-only inspection panel.
 * Never used for verification — display only.
 */
export type DecodedJwt = {
  header: Record<string, unknown>
  payload: Record<string, unknown>
  signaturePresent: boolean
}

function base64UrlDecode(input: string): string {
  const pad = input.length % 4 === 0 ? '' : '='.repeat(4 - (input.length % 4))
  const base64 = (input + pad).replace(/-/g, '+').replace(/_/g, '/')
  if (typeof atob === 'function') {
    const binary = atob(base64)
    try {
      // Handle UTF-8 payloads.
      return decodeURIComponent(
        Array.prototype.map
          .call(binary, (c: string) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join(''),
      )
    } catch {
      return binary
    }
  }
  return ''
}

export function looksLikeJwt(token: string | null | undefined): boolean {
  if (!token) return false
  const parts = token.trim().split('.')
  return parts.length === 3 && parts.every((p) => p.length > 0)
}

export function decodeJwt(token: string): DecodedJwt | null {
  const parts = token.trim().split('.')
  if (parts.length < 2) return null
  try {
    const header = JSON.parse(base64UrlDecode(parts[0])) as Record<string, unknown>
    const payload = JSON.parse(base64UrlDecode(parts[1])) as Record<string, unknown>
    return { header, payload, signaturePresent: parts.length === 3 && parts[2].length > 0 }
  } catch {
    return null
  }
}

/** Format a unix-seconds claim (exp/iat/nbf) into a readable absolute + relative string. */
export function formatClaimTimestamp(value: unknown): string | null {
  if (typeof value !== 'number') return null
  const date = new Date(value * 1000)
  if (Number.isNaN(date.getTime())) return null
  return date.toISOString()
}

