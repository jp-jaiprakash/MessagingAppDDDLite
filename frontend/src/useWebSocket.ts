import { useEffect, useRef, useState } from 'react'
import type { Message, WsFrame } from './types'

// socket lives in a ref, not state -- avoids a re-render on every reconnect
export function useWebSocket(token: string | null, currentUserId: number | null) {
  const socketRef = useRef<WebSocket | null>(null)
  const [messages, setMessages] = useState<Message[]>([])
  const [connected, setConnected] = useState(false)
  const [readUpTo, setReadUpTo] = useState<Record<number, number>>({}) // conversationId -> sequenceNo

  useEffect(() => {
    if (!token) return

    const socket = new WebSocket('ws://localhost:8067/ws', [token])
    socketRef.current = socket

    socket.onopen = () => setConnected(true)
    socket.onclose = () => setConnected(false)

    socket.onmessage = (event) => {
      const payload = JSON.parse(event.data)

      // a DELIVERED push has a "type" field, a real Message doesn't
      if (payload.type === 'DELIVERED') {
        setMessages((prev) =>
          prev.map((m) =>
            m.clientMessageUUID === payload.clientMessageUuid ? { ...m, status: 'DELIVERED' } : m
          )
        )
        return
      }
      if (payload.type === 'READ'){
        setReadUpTo((prev) => ({
          ...prev,
          [payload.conversationId]: Math.max(prev[payload.conversationId] ?? 0, payload.uptoSequenceNo ?? 0),
        }))
        return
      }

      const incoming: Message = payload

      // functional update avoids a stale closure dropping messages under rapid delivery
      setMessages((prev) => [...prev, incoming])

      // acks immediately on receipt -- "delivered" means client-acked, not just server-pushed
      if (incoming.senderId !== currentUserId) {
        sendAck(incoming.conversationId, incoming.clientMessageUUID)
      }
    }

    // cleanup closes the socket -- skip this and every reconnect leaks one
    return () => {
      socket.close()
    }
  }, [token, currentUserId])

  // backend never echoes a sent message back to its sender -- added optimistically here
  function sendMessage(conversationId: number, senderId: number, content: string) {
    const clientMessageUuid = crypto.randomUUID()
    const optimistic: Message = {
      id: -Date.now(),
      conversationId,
      senderId,
      content,
      sequenceNo: -1,
      status: 'SENT',
      clientMessageUUID: clientMessageUuid,
      createdAt: new Date().toISOString(),
    }
    setMessages((prev) => [...prev, optimistic])

    const frame: WsFrame = { type: 'MESSAGE', conversationId, content, clientMessageUuid }
    socketRef.current?.send(JSON.stringify(frame))
  }

  function sendAck(conversationId: number, clientMessageUuid: string) {
    const ack: WsFrame = { type: 'ACK', conversationId, content: null, clientMessageUuid }
    socketRef.current?.send(JSON.stringify(ack))
  }

  // catch-up must ACK too, or a message missed live stays SENT forever
  function loadHistory(history: Message[]) {
    setMessages(history)
    history
      .filter((m) => m.senderId !== currentUserId && m.status === 'SENT')
      .forEach((m) => sendAck(m.conversationId, m.clientMessageUUID))
  }

  function sendRead(conversationId: number, uptoSequenceNo: number) {
    const read: WsFrame = { type: 'READ', conversationId, content: null, clientMessageUuid: '', uptoSequenceNo }
    socketRef.current?.send(JSON.stringify(read))
  }
  
  return { messages, connected, sendMessage, loadHistory, sendRead, readUpTo }
}
