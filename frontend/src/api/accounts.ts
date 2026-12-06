import { api } from './client'

export type Account = {
  id: string
  currency: string
  balanceMinor: number
  version: number
  createdAt: string
}

export async function listAccounts(): Promise<Account[]> {
  const r = await api.get<Account[]>('/api/accounts')
  return r.data
}

export async function createAccount(currency: string): Promise<Account> {
  const r = await api.post<Account>('/api/accounts', { currency })
  return r.data
}