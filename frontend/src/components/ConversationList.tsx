import { useEffect, useState } from 'react'
import { listUsers } from '../api'
import type { User } from '../types'

interface Props {
  token: string
  selectedUserId: number | null
  onSelectUser: (userId: number) => void
}

function ConversationList({ token, selectedUserId, onSelectUser }: Props) {
  const [search, setSearch] = useState('')
  const [users, setUsers] = useState<User[]>([])

  useEffect(() => {
    let cancelled = false

    async function refresh() {
      const result = await listUsers(token, search)
      if (!cancelled) setUsers(result)
    }

    refresh()
    // online status isn't pushed anywhere -- poll for it instead, cheap enough at
    // this scale, a known simplification rather than building a presence-push feature
    const interval = setInterval(refresh, 4000)
    return () => {
      cancelled = true
      clearInterval(interval)
    }
  }, [token, search])

  return (
    <aside className="contacts">
      <input
        className="contacts__search"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        placeholder="Search people..."
      />
      <ul className="contacts__list">
        {users.map((user) => (
          <li key={user.id}>
            <button
              className={`contact${user.id === selectedUserId ? ' contact--selected' : ''}`}
              onClick={() => onSelectUser(user.id)}
            >
              <span className={`contact__dot${user.online ? ' contact__dot--online' : ''}`} />
              {user.username}
            </button>
          </li>
        ))}
      </ul>
    </aside>
  )
}

export default ConversationList
