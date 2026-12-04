import { useEffect, useState } from 'react'

const API = 'http://localhost:8080/api'

export default function StudentChat() {
  const [courses, setCourses] = useState([])
  const [courseId, setCourseId] = useState('')
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState('')
  const [guide, setGuide] = useState(false)

  useEffect(() => {
    fetch(`${API}/courses`).then(response => response.json()).then(setCourses)
  }, [])

  function send(path) {
    return fetch(`${API}/tutor/${courseId}/${path}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ text: question, guide }),
    })
  }

  async function ask() {
    setAnswer('Bobby is thinking...')
    const response = await send('ask')
    setAnswer(await response.text())
  }

  async function askLive() {
    setAnswer('')
    const response = await send('stream')
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      setAnswer(previous => previous + decoder.decode(value, { stream: true }))
    }
  }

  return (
    <main>
      <h1>Study with Bobby</h1>

      <h2>Ask Bobby</h2>
      <select value={courseId} onChange={e => setCourseId(e.target.value)}>
        <option value="">Choose a course</option>
        {courses.map(course => (
          <option key={course.id} value={course.id}>{course.title}</option>
        ))}
      </select>
      <textarea value={question} onChange={e => setQuestion(e.target.value)} placeholder="Your question" rows={3} />
      <label className="guide">
        <input type="checkbox" checked={guide} onChange={e => setGuide(e.target.checked)} />
        Guide me step by step (no final answer)
      </label>
      <div className="actions">
        <button onClick={ask}>Ask</button>
        <button onClick={askLive}>Ask live</button>
      </div>

      {answer && <p className="bobby">{answer}</p>}
    </main>
  )
}
