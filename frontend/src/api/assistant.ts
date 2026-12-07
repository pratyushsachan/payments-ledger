import { api } from './client'

export type ReconciliationIssue = {
  id: string
  transferId: string | null
  pspRef: string | null
  kind: string
  detail: string
  createdAt: string
}

export async function listReconciliationIssues(): Promise<ReconciliationIssue[]> {
  const r = await api.get<ReconciliationIssue[]>('/api/reconciliation/issues')
  return r.data
}

export async function explainIssue(issueId: string): Promise<string> {
  const r = await api.post<{ explanation: string }>('/api/assistant/explain', { issueId })
  return r.data.explanation
}