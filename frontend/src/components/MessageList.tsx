import { useEffect, useRef } from 'react'
import type { Message } from '../types'

interface Props {
  messages: Message[]
  currentUserId: number
}

function MessageList({ messages, currentUserId }: Props) {
  const bottomRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages.length])

  return (
    <ul className="messages">
      {messages.map((message) => {
        const mine = message.senderId === currentUserId
        return (
          // key is the client-generated UUID, never array index -- an index-based key
          // breaks visually the moment ordering/dedup reorders or drops an item
          <li key={message.clientMessageUUID} className={`message${mine ? ' message--mine' : ''}`}>
            <span className="message__bubble">{message.content}</span>
            {mine && (
              <span className="message__status">{message.status === 'DELIVERED' ? '✓✓' : '✓'}</span>
            )}
          </li>
        )
      })}
      <div ref={bottomRef} />
    </ul>
  )
}

export default MessageList
