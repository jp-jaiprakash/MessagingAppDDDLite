import type { Conversation, Message, User } from './types'

const BASE_URL = 'http://localhost:8067'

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
  const res = await fetch(`${BASE_URL}/users?search=${encodeURIComponent(search)}`, {
    headers: { Authorization: `Bearer ${token}` },
  })
  if (!res.ok) throw new Error('loading users failed')
  return res.json()
}

export async function startConversation(token: string, otherUserId: number): Promise<Conversation> {
  const res = await fetch(`${BASE_URL}/conversations?otherUserId=${otherUserId}`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}` },
  })
  if (!res.ok) throw new Error('starting conversation failed')
  return res.json()
}

export async function getMessages(token: string, conversationId: number, since = 0): Promise<Message[]> {
  const res = await fetch(`${BASE_URL}/messages?conversationId=${conversationId}&since=${since}`, {
    headers: { Authorization: `Bearer ${token}` },
  })
  if (!res.ok) throw new Error('loading messages failed')
  return res.json()
}
