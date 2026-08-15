import MessageList from './MessageList'
import MessageInput from './MessageInput'
import type { Message } from '../types'

interface Props {
  partnerName: string
  messages: Message[]
  currentUserId: number
  connected: boolean
  onSend: (content: string) => void
}

function ChatWindow({ partnerName, messages, currentUserId, connected, onSend }: Props) {
  return (
    <main className="chat">
      <div className="chat__header">
        <span className="chat__partner">{partnerName}</span>
        <span className={`chat__status${connected ? ' chat__status--connected' : ''}`}>
          {connected ? 'connected' : 'disconnected'}
        </span>
      </div>
      <MessageList messages={messages} currentUserId={currentUserId} />
      <MessageInput onSend={onSend} />
    </main>
  )
}

export default ChatWindow
