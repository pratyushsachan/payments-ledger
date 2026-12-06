import { api } from './client'

export type Transfer = {
  id: string
  fromAccountId: string
  toAccountId: string
  amountMinor: number
  currency: string
  status: string
  createdAt: string
  updatedAt: string
}

export type CreateTransfer = {
  fromAccountId: string
  toAccountId: string
  amountMinor: number
}

export async function createTransfer(body: CreateTransfer, idempotencyKey: string): Promise<Transfer> {
  const r = await api.post<Transfer>('/api/transfers', body, {
    headers: { 'Idempotency-Key': idempotencyKey },
  })
  return r.data
}

export async function listTransfers(): Promise<Transfer[]> {
  const r = await api.get<Transfer[]>('/api/transfers')
  return r.data
}

export async function getTransfer(id: string): Promise<Transfer> {
  const r = await api.get<Transfer>(`/api/transfers/${id}`)
  return r.data
}