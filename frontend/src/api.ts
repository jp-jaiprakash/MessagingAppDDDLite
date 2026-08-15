import type { Conversation, Message, User } from './types'

const BASE_URL = 'http://localhost:8067'

// thrown specifically on 401 -- lets callers (App.tsx) tell "token expired/invalid,
// treat as logged out" apart from any other kind of failure
export class UnauthorizedError extends Error {}

async function authenticatedFetch(url: string, token: string, options: RequestInit = {}): Promise<Response> {
  const res = await fetch(url, {
    ...options,
    headers: { ...options.headers, Authorization: `Bearer ${token}` },
  })
  if (res.status === 401) throw new UnauthorizedError('token expired or invalid')
  return res
}

export async function login(username: string): Promise<{ userId: number; token: string }> {
  const res = await fetch(`${BASE_URL}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username }),
  })
  if (!res.ok) throw new Error('login failed')
  return res.json()
}

export async function listUsers(token: string, search = ''): Promise<User[]> {
  const res = await authenticatedFetch(`${BASE_URL}/users?search=${encodeURIComponent(search)}`, token)
  if (!res.ok) throw new Error('loading users failed')
  return res.json()
}

export async function startConversation(token: string, otherUserId: number): Promise<Conversation> {
  const res = await authenticatedFetch(`${BASE_URL}/conversations?otherUserId=${otherUserId}`, token, {
    method: 'POST',
  })
  if (!res.ok) throw new Error('starting conversation failed')
  return res.json()
}

export async function getMessages(token: string, conversationId: number, since = 0): Promise<Message[]> {
  const res = await authenticatedFetch(`${BASE_URL}/messages?conversationId=${conversationId}&since=${since}`, token)
  if (!res.ok) throw new Error('loading messages failed')
  return res.json()
}
