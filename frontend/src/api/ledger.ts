import { api } from './client'

export type LedgerEntry = {
  id: string
  transferId: string
  direction: 'DEBIT' | 'CREDIT'
  amountMinor: number
  createdAt: string
}

export async function listLedgerForAccount(accountId: string): Promise<LedgerEntry[]> {
  const r = await api.get<LedgerEntry[]>(`/api/ledger/${accountId}`)
  return r.data
}