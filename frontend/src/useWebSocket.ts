import { useEffect, useRef, useState } from 'react'
import type { Message, WsFrame } from './types'

// The socket instance goes in a ref, not state -- putting it in state would trigger a
// re-render on every reconnect and risks stale-closure bugs where an old render's
// version of the socket gets captured. Only messages (data the UI needs to react to)
// live in state.
export function useWebSocket(token: string | null, currentUserId: number | null) {
  const socketRef = useRef<WebSocket | null>(null)
  const [messages, setMessages] = useState<Message[]>([])
  const [connected, setConnected] = useState(false)

  useEffect(() => {
    if (!token) return

    const socket = new WebSocket('ws://localhost:8067/ws', [token])
    socketRef.current = socket

    socket.onopen = () => setConnected(true)
    socket.onclose = () => setConnected(false)

    socket.onmessage = (event) => {
      const payload = JSON.parse(event.data)

      // a real Message has no "type" field -- this is how a DELIVERED status push
      // (sent back to the ORIGINAL SENDER once the receiver ACKs) is told apart from
      // an actual incoming chat message
      if (payload.type === 'DELIVERED') {
        setMessages((prev) =>
          prev.map((m) =>
            m.clientMessageUUID === payload.clientMessageUuid ? { ...m, status: 'DELIVERED' } : m
          )
        )
        return
      }

      const incoming: Message = payload

      // functional update form -- NOT setMessages([...messages, incoming]), which
      // would close over a stale copy of `messages` from whenever this onmessage
      // handler was created and silently drop messages under rapid delivery
      setMessages((prev) => [...prev, incoming])

      // ack immediately on receipt -- confirms OUR client actually got it, not just
      // that the server pushed to a socket (DESIGN.md: "delivered" = client-acked)
      if (incoming.senderId !== currentUserId) {
        sendAck(incoming.conversationId, incoming.clientMessageUUID)
      }
    }

    // cleanup function -- this is what actually closes the socket on unmount, easy to
    // forget entirely and leak a connection every time this effect re-runs
    return () => {
      socket.close()
    }
  }, [token, currentUserId])

  // the backend only pushes a MESSAGE frame to the RECEIVER, never echoes it back to
  // the sender -- so the sender's own copy is added here, optimistically, before any
  // server confirmation. sequenceNo -1 marks it as not-yet-server-assigned.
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

  // catch-up needs to ACK too, not just live receipt via onmessage above -- otherwise
  // a message that arrived while this client wasn't connected stays SENT forever, even
  // once the receiver has genuinely loaded and seen it via history
  function loadHistory(history: Message[]) {
    setMessages(history)
    history
      .filter((m) => m.senderId !== currentUserId && m.status === 'SENT')
      .forEach((m) => sendAck(m.conversationId, m.clientMessageUUID))
  }

  return { messages, connected, sendMessage, loadHistory }
}
