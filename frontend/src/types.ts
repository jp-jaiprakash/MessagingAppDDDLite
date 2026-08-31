export interface User {
  id: number
  username: string
  online: boolean
}

export interface Conversation {
  id: number
  userAId: number
  userBId: number
}

export type MessageStatus = 'SENT' | 'DELIVERED'

export interface Message {
  id: number
  conversationId: number
  senderId: number
  content: string
  sequenceNo: number
  status: MessageStatus
  clientMessageUUID: string
  createdAt: string
}

// outbound WS frame shape -- mirrors backend's WsFrame record exactly
export interface WsFrame {
  type: 'MESSAGE' | 'ACK' | 'DELIVERED' | 'READ'
  conversationId: number
  content: string | null
  clientMessageUuid: string
  uptoSequenceNo?: number
}
