import { useState } from 'react'
import './App.css'
import Login from './components/Login'
import ConversationList from './components/ConversationList'
import ChatWindow from './components/ChatWindow'
import { getMessages, listUsers, login, startConversation } from './api'
import { useWebSocket } from './useWebSocket'
import type { Conversation } from './types'

function App() {
  const [token, setToken] = useState<string | null>(null)
  const [currentUserId, setCurrentUserId] = useState<number | null>(null)
  const [selectedConversation, setSelectedConversation] = useState<Conversation | null>(null)
  const [selectedUsername, setSelectedUsername] = useState<string>('')

  // one connection per logged-in session -- NOT created per conversation, switching
  // conversations just changes which messages are shown, the socket stays open
  const { messages, connected, sendMessage, loadHistory } = useWebSocket(token, currentUserId)

  async function handleLogin(username: string) {
    const result = await login(username)
    setCurrentUserId(result.userId)
    setToken(result.token)
  }

  async function handleSelectUser(otherUserId: number) {
    if (!token) return
    const [conversation, users] = await Promise.all([
      startConversation(token, otherUserId),
      listUsers(token),
    ])
    setSelectedConversation(conversation)
    setSelectedUsername(users.find((u) => u.id === otherUserId)?.username ?? '')
    const history = await getMessages(token, conversation.id)
    loadHistory(history)
  }

  if (!token || currentUserId === null) {
    return <Login onLogin={handleLogin} />
  }

  return (
    <div id="app">
      <ConversationList
        token={token}
        selectedUserId={selectedConversation ? (selectedConversation.userAId === currentUserId ? selectedConversation.userBId : selectedConversation.userAId) : null}
        onSelectUser={handleSelectUser}
      />
      {selectedConversation ? (
        <ChatWindow
          partnerName={selectedUsername}
          messages={messages.filter((m) => m.conversationId === selectedConversation.id)}
          currentUserId={currentUserId}
          connected={connected}
          onSend={(content) => sendMessage(selectedConversation.id, currentUserId, content)}
        />
      ) : (
        <main className="chat chat--empty">Pick someone to chat with</main>
      )}
    </div>
  )
}

export default App
