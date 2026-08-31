import { useEffect, useState } from 'react'
import './App.css'
import Login from './components/Login'
import ConversationList from './components/ConversationList'
import ChatWindow from './components/ChatWindow'
import { getMessages, listUsers, login, startConversation, UnauthorizedError } from './api'
import { useWebSocket } from './useWebSocket'
import type { Conversation } from './types'

function App() {
  // sessionStorage, not localStorage -- survives a refresh but clears when the tab
  // closes; same XSS exposure either way (named, not hidden), chosen over pure
  // in-memory since losing the session on every refresh is a bad fit for a chat app
  const [token, setToken] = useState<string | null>(() => sessionStorage.getItem('token'))
  const [currentUserId, setCurrentUserId] = useState<number | null>(() => {
    const stored = sessionStorage.getItem('userId')
    return stored ? Number(stored) : null
  })
  const [selectedConversation, setSelectedConversation] = useState<Conversation | null>(null)
  const [selectedUsername, setSelectedUsername] = useState<string>('')

  // one connection per session, not per conversation -- switching conversations just filters messages
  const { messages, connected, sendMessage, loadHistory, sendRead, readUpTo } = useWebSocket(token, currentUserId)

  async function handleLogin(username: string) {
    const result = await login(username)
    sessionStorage.setItem('token', result.token)
    sessionStorage.setItem('userId', String(result.userId))
    setCurrentUserId(result.userId)
    setToken(result.token)
  }

  // stateless JWT, no server-side session -- logging out is purely a client-side
  // reset. Setting token to null also triggers useWebSocket's effect cleanup, closing
  // the socket, since the effect depends on [token, currentUserId].
  function handleLogout() {
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('userId')
    setToken(null)
    setCurrentUserId(null)
    setSelectedConversation(null)
    setSelectedUsername('')
  }

  useEffect( () => {
    if(!selectedConversation) return

    const theirs = messages.filter( (m) => m.conversationId === selectedConversation.id && m.senderId != currentUserId)
    if(theirs.length === 0) return

    sendRead(selectedConversation.id, Math.max(...theirs.map((m) => m.sequenceNo)))
  },[messages,selectedConversation, currentUserId])

  async function handleSelectUser(otherUserId: number) {
    if (!token) return
    try {
      const [conversation, users] = await Promise.all([
        startConversation(token, otherUserId),
        listUsers(token),
      ])
      setSelectedConversation(conversation)
      setSelectedUsername(users.find((u) => u.id === otherUserId)?.username ?? '')
      const history = await getMessages(token, conversation.id)
      loadHistory(history)
    } catch (e) {
      // expired/invalid token surfaces as a clean 401 now (see backend
      // JwtExceptionHandler) -- treat it the same as logging out rather than
      // showing a broken screen
      if (e instanceof UnauthorizedError) handleLogout()
      else throw e
    }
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
        onLogout={handleLogout}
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
