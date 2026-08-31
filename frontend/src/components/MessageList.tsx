import { useEffect, useRef } from 'react'
import type { Message } from '../types'

interface Props {
  messages: Message[]
  currentUserId: number
  readUpTo: number
}

function MessageList({ messages, currentUserId, readUpTo }: Props) {
  const bottomRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages.length])

  return (
    <ul className="messages">
      {messages.map((message) => {
        const mine = message.senderId === currentUserId
        return (
          // key is the client UUID, never array index, or reordering breaks visually
          <li key={message.clientMessageUUID} className={`message${mine ? ' message--mine' : ''}`}>
            <span className="message__bubble">{message.content}</span>
          

            {mine && (
  <span className="message__status">
    {message.sequenceNo > 0 && message.sequenceNo <= readUpTo
      ? 'Read'
      : message.status === 'DELIVERED' ? '✓✓' : '✓'}
  </span>
)}

          </li>
        )
      })}
      <div ref={bottomRef} />
    </ul>
  )
}

export default MessageList
