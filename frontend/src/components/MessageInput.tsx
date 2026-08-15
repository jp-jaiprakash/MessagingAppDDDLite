import { useState } from 'react'

interface Props {
  onSend: (content: string) => void
}

function MessageInput({ onSend }: Props) {
  const [content, setContent] = useState('')

  return (
    <form
      className="message-input"
      onSubmit={(e) => {
        e.preventDefault()
        if (content.trim()) {
          onSend(content.trim())
          setContent('')
        }
      }}
    >
      <input value={content} onChange={(e) => setContent(e.target.value)} placeholder="Type a message..." />
      <button type="submit">Send</button>
    </form>
  )
}

export default MessageInput
