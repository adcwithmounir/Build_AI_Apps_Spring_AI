import { useEffect, useState } from 'react'

const API = 'http://localhost:8080/api/courses'

export default function TeacherPage() {
  const [title, setTitle] = useState('')
  const [text, setText] = useState('')
  const [courses, setCourses] = useState([])
  const [level, setLevel] = useState('STARTING')
  const [explanation, setExplanation] = useState(null)

  useEffect(() => {
    fetch(API).then(response => response.json()).then(setCourses)
  }, [])

  async function save() {
    const response = await fetch(API, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title, text }),
    })
    const course = await response.json()
    setCourses([...courses, course])
    setTitle('')
    setText('')
  }

  async function explain(id) {
    setExplanation({ text: 'Bobby is thinking...' })
    const response = await fetch(`${API}/${id}/explain?level=${level}`, { method: 'POST' })
    setExplanation(await response.json())
  }

  return (
    <main>
      <h1>Study with Bobby</h1>

      <h2>Add a course</h2>
      <input value={title} onChange={e => setTitle(e.target.value)} placeholder="Title" />
      <textarea value={text} onChange={e => setText(e.target.value)} placeholder="Paste your course here" rows={8} />
      <button onClick={save}>Save</button>

      <h2>My courses</h2>
      <select value={level} onChange={e => setLevel(e.target.value)}>
        <option value="STARTING">Just starting</option>
        <option value="PRACTISING">Practising</option>
        <option value="CONFIDENT">Confident</option>
      </select>
      {courses.map(course => (
        <div key={course.id} className="course">
          {course.title}
          <button onClick={() => explain(course.id)}>Explain</button>
        </div>
      ))}

      {explanation && <p className="bobby">{explanation.text}</p>}
      {explanation?.totalTokens && (
        <p className="tokens">
          {explanation.promptTokens} in · {explanation.completionTokens} out · {explanation.totalTokens} tokens · {explanation.model}
        </p>
      )}
    </main>
  )
}
